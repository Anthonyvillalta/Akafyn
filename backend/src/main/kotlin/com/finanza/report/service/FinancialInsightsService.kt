package com.finanza.report.service

import com.finanza.account.service.AccountService
import com.finanza.budget.entity.BudgetStatus
import com.finanza.budget.repository.BudgetRepository
import com.finanza.category.repository.CategoryRepository
import com.finanza.common.exception.ResourceNotFoundException
import com.finanza.common.util.MoneyUtils
import com.finanza.credit.entity.CardPurchaseStatus
import com.finanza.credit.entity.CreditCardStatus
import com.finanza.credit.entity.LoanStatus
import com.finanza.credit.repository.CreditCardPurchaseRepository
import com.finanza.credit.repository.CreditCardRepository
import com.finanza.credit.repository.LoanRepository
import com.finanza.currency.service.ExchangeRateService
import com.finanza.personaldebt.entity.PersonalDebtDirection
import com.finanza.personaldebt.entity.PersonalDebtStatus
import com.finanza.personaldebt.repository.PersonalDebtRepository
import com.finanza.recurring.entity.RecurringFrequency
import com.finanza.recurring.repository.RecurringTransactionRepository
import com.finanza.recurring.service.RecurringTransactionService
import com.finanza.report.dto.AntExpenseCategoryDto
import com.finanza.report.dto.CalendarEventDirection
import com.finanza.report.dto.CalendarEventSource
import com.finanza.report.dto.CalendarProjectionEventDto
import com.finanza.report.dto.DailyProjectedBalanceDto
import com.finanza.report.dto.FinancialCalendarProjectionDto
import com.finanza.report.dto.MonthlyInsightsDto
import com.finanza.report.dto.SmartInsightDto
import com.finanza.transaction.entity.TransactionStatus
import com.finanza.transaction.entity.TransactionTypeCode
import com.finanza.transaction.repository.TransactionRepository
import com.finanza.transaction.repository.TransactionTypeRepository
import com.finanza.user.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Motor analítico financiero de Akafyn:
 * 1) Calendario financiero unificado + proyección de saldo + Saldo "Libre para gastar" (Safe-to-Spend).
 * 2) Resumen mensual ejecutivo + Score de Salud Financiera (0-100) + Radar de gastos hormiga.
 */
@Service
class FinancialInsightsService(
    private val userRepository: UserRepository,
    private val accountService: AccountService,
    private val recurringRepository: RecurringTransactionRepository,
    private val recurringService: RecurringTransactionService,
    private val loanRepository: LoanRepository,
    private val creditCardRepository: CreditCardRepository,
    private val creditCardPurchaseRepository: CreditCardPurchaseRepository,
    private val personalDebtRepository: PersonalDebtRepository,
    private val transactionRepository: TransactionRepository,
    private val transactionTypeRepository: TransactionTypeRepository,
    private val categoryRepository: CategoryRepository,
    private val budgetRepository: BudgetRepository,
    private val exchangeRateService: ExchangeRateService
) {

    @Transactional(readOnly = true)
    fun getCalendarProjection(
        userId: Long,
        horizonDays: Int = 30,
        referenceToday: LocalDate? = null
    ): FinancialCalendarProjectionDto {
        val user = userRepository.findById(userId).orElseThrow {
            ResourceNotFoundException("Usuario no encontrado")
        }
        val zone = resolveZone(user.timezone)
        val today = referenceToday ?: LocalDate.now(zone)
        val days = horizonDays.coerceIn(7, 90)
        val endDate = today.plusDays(days.toLong())
        val baseCurrency = user.defaultCurrency

        val accountsSummary = accountService.listAccounts(userId, includeInactive = false)
        val currentLiquidBalance = MoneyUtils.normalizeMoney(accountsSummary.totalBalanceInBaseCurrency)

        val typesById = transactionTypeRepository.findAll().associateBy { it.id }
        val events = mutableListOf<CalendarProjectionEventDto>()

        // 1. Operaciones recurrentes activas dentro del horizonte
        val activeRecurrences = recurringRepository
            .findByUserIdOrderByActiveDescNextExecutionDateAsc(userId)
            .filter { it.active }

        for (rec in activeRecurrences) {
            val isIncome = typesById[rec.transactionTypeId]?.code == TransactionTypeCode.INCOME
            val direction = if (isIncome) CalendarEventDirection.INCOME else CalendarEventDirection.EXPENSE
            var slotDate = rec.nextExecutionDate
            var safety = 0
            while (!slotDate.isAfter(endDate) && safety < 64) {
                safety++
                if (!slotDate.isBefore(today)) {
                    val slotAmt = recurringService.resolveAmountForDate(rec, slotDate)
                    val slotLabel = recurringService.resolveSlotLabel(rec, slotDate)
                    val subtitle = if (slotLabel != null) "Recurrente · $slotLabel" else "Operación programada"
                    events += CalendarProjectionEventDto(
                        source = CalendarEventSource.RECURRING,
                        sourceId = requireNotNull(rec.id),
                        date = slotDate,
                        title = rec.title,
                        subtitle = subtitle,
                        direction = direction,
                        amount = MoneyUtils.normalizeMoney(slotAmt),
                        currency = rec.currency,
                        amountInBaseCurrency = convertSafe(slotAmt, rec.currency, baseCurrency)
                    )
                }
                if (rec.frequency == RecurringFrequency.ONCE) break
                val next = recurringService.calculateNextDate(slotDate, rec)
                if (!next.isAfter(slotDate)) break
                if (rec.endDate != null && next.isAfter(rec.endDate)) break
                slotDate = next
            }
        }

        // 2. Cuotas de préstamos activos
        val activeLoans = loanRepository
            .findByUserIdAndStatusOrderByNextPaymentDateAsc(userId, LoanStatus.ACTIVE)
            .filter { it.remainingBalance > BigDecimal.ZERO }

        for (loan in activeLoans) {
            var payDate = loan.nextPaymentDate
            var remaining = loan.remainingBalance
            var installmentNum = loan.paidInstallments + 1
            var safety = 0
            while (!payDate.isAfter(endDate) && remaining > BigDecimal.ZERO && safety < 6) {
                safety++
                val quota = loan.monthlyInstallment.min(remaining)
                if (!payDate.isBefore(today)) {
                    events += CalendarProjectionEventDto(
                        source = CalendarEventSource.LOAN,
                        sourceId = requireNotNull(loan.id),
                        date = payDate,
                        title = loan.name,
                        subtitle = "Cuota #$installmentNum/${loan.totalInstallments} · ${loan.lenderName}",
                        direction = CalendarEventDirection.EXPENSE,
                        amount = MoneyUtils.normalizeMoney(quota),
                        currency = loan.currency,
                        amountInBaseCurrency = convertSafe(quota, loan.currency, baseCurrency)
                    )
                }
                remaining = remaining.subtract(quota).max(BigDecimal.ZERO)
                installmentNum++
                val nextYm = YearMonth.from(payDate).plusMonths(1)
                payDate = nextYm.atDay(loan.paymentDay.coerceIn(1, nextYm.lengthOfMonth()))
            }
        }

        // 3. Vencimientos de tarjetas de crédito con saldo usado
        val activeCards = creditCardRepository
            .findByUserIdAndStatusOrderByNameAsc(userId, CreditCardStatus.ACTIVE)
            .filter { it.usedAmount > BigDecimal.ZERO }

        for (card in activeCards) {
            val cardId = requireNotNull(card.id)
            val activePurchases = creditCardPurchaseRepository.findByCardIdAndStatusOrderByPurchaseDateAscIdAsc(
                cardId, CardPurchaseStatus.ACTIVE
            )
            val estimatedDue = if (activePurchases.isNotEmpty()) {
                activePurchases.fold(BigDecimal.ZERO) { acc, p -> acc.add(p.monthlyInstallment.min(p.remainingBalance)) }
                    .min(card.usedAmount)
            } else {
                card.usedAmount
            }
            if (estimatedDue <= BigDecimal.ZERO) continue

            val ym = YearMonth.from(today)
            val thisMonthDue = ym.atDay(card.paymentDueDay.coerceIn(1, ym.lengthOfMonth()))
            val dueDate = if (thisMonthDue.isBefore(today)) {
                val nextYm = ym.plusMonths(1)
                nextYm.atDay(card.paymentDueDay.coerceIn(1, nextYm.lengthOfMonth()))
            } else {
                thisMonthDue
            }

            if (!dueDate.isAfter(endDate)) {
                events += CalendarProjectionEventDto(
                    source = CalendarEventSource.CREDIT_CARD,
                    sourceId = cardId,
                    date = dueDate,
                    title = "Pago ${card.name}",
                    subtitle = "Tarjeta ${card.issuerName}",
                    direction = CalendarEventDirection.EXPENSE,
                    amount = MoneyUtils.normalizeMoney(estimatedDue),
                    currency = card.currency,
                    amountInBaseCurrency = convertSafe(estimatedDue, card.currency, baseCurrency)
                )
            }
        }

        // 4. Deudas personales abiertas con fecha límite dentro del horizonte
        val openDebts = personalDebtRepository
            .findByUserIdAndStatusOrderByDueDateAsc(userId, PersonalDebtStatus.OPEN)
            .filter { it.remainingAmount > BigDecimal.ZERO && it.dueDate != null }

        for (debt in openDebts) {
            val due = debt.dueDate ?: continue
            if (!due.isBefore(today) && !due.isAfter(endDate)) {
                val isRec = debt.direction == PersonalDebtDirection.RECEIVABLE
                val subtitle = if (debt.interestAmount > BigDecimal.ZERO) {
                    val rateTxt = debt.interestRatePct.stripTrailingZeros().toPlainString()
                    "${debt.concept} · Cap. ${debt.currency} ${debt.originalAmount.setScale(2, RoundingMode.HALF_UP)} (+$rateTxt%)"
                } else {
                    debt.concept
                }
                events += CalendarProjectionEventDto(
                    source = CalendarEventSource.PERSONAL_DEBT,
                    sourceId = requireNotNull(debt.id),
                    date = due,
                    title = if (isRec) "Cobrar a ${debt.counterpartyName}" else "Pagar a ${debt.counterpartyName}",
                    subtitle = subtitle,
                    direction = if (isRec) CalendarEventDirection.INCOME else CalendarEventDirection.EXPENSE,
                    amount = MoneyUtils.normalizeMoney(debt.remainingAmount),
                    currency = debt.currency,
                    amountInBaseCurrency = convertSafe(debt.remainingAmount, debt.currency, baseCurrency)
                )
            }
        }

        val sortedEvents = events.sortedWith(compareBy<CalendarProjectionEventDto> { it.date }.thenBy { it.direction.ordinal })
        return computeCalendarMetrics(
            baseCurrency = baseCurrency,
            today = today,
            endDate = endDate,
            horizonDays = days,
            currentLiquidBalance = currentLiquidBalance,
            events = sortedEvents
        )
    }

    internal fun computeCalendarMetrics(
        baseCurrency: String,
        today: LocalDate,
        endDate: LocalDate,
        horizonDays: Int,
        currentLiquidBalance: BigDecimal,
        events: List<CalendarProjectionEventDto>
    ): FinancialCalendarProjectionDto {
        val byDate = events.groupBy { it.date }
        var running = currentLiquidBalance
        var lowestBalance = currentLiquidBalance
        var lowestDate = today
        var totalIncome = MoneyUtils.ZERO
        var totalExpense = MoneyUtils.ZERO

        val dailyList = mutableListOf<DailyProjectedBalanceDto>()
        var cursor = today
        while (!cursor.isAfter(endDate)) {
            val dayEvents = byDate[cursor].orEmpty()
            val dayInc = dayEvents
                .filter { it.direction == CalendarEventDirection.INCOME }
                .fold(BigDecimal.ZERO) { a, e -> a.add(e.amountInBaseCurrency) }
            val dayExp = dayEvents
                .filter { it.direction == CalendarEventDirection.EXPENSE }
                .fold(BigDecimal.ZERO) { a, e -> a.add(e.amountInBaseCurrency) }

            totalIncome = totalIncome.add(dayInc)
            totalExpense = totalExpense.add(dayExp)
            running = running.add(dayInc).subtract(dayExp)

            if (running < lowestBalance) {
                lowestBalance = running
                lowestDate = cursor
            }

            dailyList += DailyProjectedBalanceDto(
                date = cursor,
                label = "${cursor.dayOfMonth}/${cursor.monthValue}",
                projectedBalance = MoneyUtils.normalizeMoney(running),
                dayIncome = MoneyUtils.normalizeMoney(dayInc),
                dayExpense = MoneyUtils.normalizeMoney(dayExp),
                eventCount = dayEvents.size
            )
            cursor = cursor.plusDays(1)
        }

        val nextIncomeDate = events
            .firstOrNull { it.direction == CalendarEventDirection.INCOME && it.date.isAfter(today) }
            ?.date
        val safeWindowEnd = nextIncomeDate?.minusDays(1) ?: endDate
        val daysUntilNextIncome = (ChronoUnit.DAYS.between(today, nextIncomeDate ?: endDate).toInt()).coerceAtLeast(1)

        val committedUntilNextIncome = MoneyUtils.normalizeMoney(
            events
                .filter { it.direction == CalendarEventDirection.EXPENSE && !it.date.isAfter(safeWindowEnd) }
                .fold(BigDecimal.ZERO) { a, e -> a.add(e.amountInBaseCurrency) }
        )

        val safeToSpend = MoneyUtils.normalizeMoney(
            currentLiquidBalance.subtract(committedUntilNextIncome).max(BigDecimal.ZERO)
        )
        val dailySafeToSpend = MoneyUtils.normalizeMoney(
            safeToSpend.divide(BigDecimal.valueOf(daysUntilNextIncome.toLong()), 2, RoundingMode.HALF_UP)
        )

        return FinancialCalendarProjectionDto(
            baseCurrency = baseCurrency,
            startDate = today,
            endDate = endDate,
            horizonDays = horizonDays,
            currentLiquidBalance = currentLiquidBalance,
            upcomingIncomeTotal = MoneyUtils.normalizeMoney(totalIncome),
            upcomingExpenseTotal = MoneyUtils.normalizeMoney(totalExpense),
            committedUntilNextIncome = committedUntilNextIncome,
            safeToSpend = safeToSpend,
            dailySafeToSpend = dailySafeToSpend,
            nextIncomeDate = nextIncomeDate,
            daysUntilNextIncome = daysUntilNextIncome,
            lowestProjectedBalance = MoneyUtils.normalizeMoney(lowestBalance),
            lowestProjectedDate = lowestDate,
            willDropBelowZero = lowestBalance < BigDecimal.ZERO,
            events = events,
            dailyProjection = dailyList
        )
    }

    @Transactional(readOnly = true)
    fun getMonthlyInsights(
        userId: Long,
        year: Int? = null,
        month: Int? = null
    ): MonthlyInsightsDto {
        val user = userRepository.findById(userId).orElseThrow {
            ResourceNotFoundException("Usuario no encontrado")
        }
        val zone = resolveZone(user.timezone)
        val today = LocalDate.now(zone)
        val targetYm = YearMonth.of(year ?: today.year, (month ?: today.monthValue).coerceIn(1, 12))
        val prevYm = targetYm.minusMonths(1)
        val baseCurrency = user.defaultCurrency

        val startInstant = targetYm.atDay(1).atStartOfDay(zone).toInstant()
        val endExclusive = targetYm.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant()
        val prevStart = prevYm.atDay(1).atStartOfDay(zone).toInstant()

        val typesById = transactionTypeRepository.findAll().associateBy { it.id }
        val incomeId = requireNotNull(typesById.values.first { it.code == TransactionTypeCode.INCOME }.id)
        val expenseId = requireNotNull(typesById.values.first { it.code == TransactionTypeCode.EXPENSE }.id)

        val currentTxs = transactionRepository
            .findByUserIdAndStatusAndTransactionDateGreaterThanEqualAndTransactionDateLessThanOrderByTransactionDateAscIdAsc(
                userId, TransactionStatus.CONFIRMED, startInstant, endExclusive
            )
        val prevIncome = MoneyUtils.normalizeMoney(
            transactionRepository.sumBaseAmountByTypeAndPeriod(
                userId, incomeId, TransactionStatus.CONFIRMED, prevStart, startInstant
            )
        )
        val prevExpense = MoneyUtils.normalizeMoney(
            transactionRepository.sumBaseAmountByTypeAndPeriod(
                userId, expenseId, TransactionStatus.CONFIRMED, prevStart, startInstant
            )
        )

        val currentIncome = MoneyUtils.normalizeMoney(
            currentTxs.filter { it.transactionTypeId == incomeId }.fold(BigDecimal.ZERO) { a, t -> a.add(t.baseAmount) }
        )
        val expenseTxs = currentTxs.filter { it.transactionTypeId == expenseId }
        val currentExpense = MoneyUtils.normalizeMoney(
            expenseTxs.fold(BigDecimal.ZERO) { a, t -> a.add(t.baseAmount) }
        )
        val netSavings = MoneyUtils.normalizeMoney(currentIncome.subtract(currentExpense))

        val savingsRatePct = if (currentIncome > BigDecimal.ZERO) {
            netSavings.multiply(BigDecimal("100")).divide(currentIncome, 1, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ZERO
        }

        val incomeDeltaPct = percentageChange(currentIncome, prevIncome)
        val expenseDeltaPct = percentageChange(currentExpense, prevExpense)

        // Carga mensual de deudas (cuotas de préstamos activos + tarjetas con uso)
        val activeLoans = loanRepository.findByUserIdAndStatusOrderByNextPaymentDateAsc(userId, LoanStatus.ACTIVE)
        val monthlyDebtLoad = activeLoans.fold(BigDecimal.ZERO) { acc, loan ->
            acc.add(convertSafe(loan.monthlyInstallment.min(loan.remainingBalance), loan.currency, baseCurrency))
        }
        val debtToIncomePct = if (currentIncome > BigDecimal.ZERO) {
            monthlyDebtLoad.multiply(BigDecimal("100")).divide(currentIncome, 1, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ZERO
        }

        // Radar de gastos hormiga (gastos pequeños <= S/ 25 en PEN o <= $10 en USD/EUR)
        val antThreshold = if (baseCurrency == "PEN") BigDecimal("25.00") else BigDecimal("10.00")
        val antTxs = expenseTxs.filter { it.baseAmount > BigDecimal.ZERO && it.baseAmount <= antThreshold }
        val antTotal = MoneyUtils.normalizeMoney(antTxs.fold(BigDecimal.ZERO) { a, t -> a.add(t.baseAmount) })
        val antSharePct = if (currentExpense > BigDecimal.ZERO) {
            antTotal.multiply(BigDecimal("100")).divide(currentExpense, 1, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ZERO
        }

        val categories = categoryRepository.findAvailableForUser(userId, null, onlyActive = false).associateBy { it.id }
        val topAntCategories = antTxs
            .groupBy { it.categoryId }
            .map { (catId, group) ->
                val catName = catId?.let { categories[it]?.name } ?: "Otros"
                val sample = group.firstNotNullOfOrNull { it.sourceOrMerchant?.ifBlank { null } ?: it.description }
                AntExpenseCategoryDto(
                    categoryName = catName,
                    sampleMerchant = sample,
                    count = group.size,
                    totalAmount = MoneyUtils.normalizeMoney(group.fold(BigDecimal.ZERO) { a, t -> a.add(t.baseAmount) })
                )
            }
            .sortedByDescending { it.totalAmount }
            .take(4)

        val accountsSummary = accountService.listAccounts(userId, includeInactive = false)
        val hasNegativeAccount = accountsSummary.accounts.any { it.currentBalance < BigDecimal.ZERO }
        val activeBudgetsCount = budgetRepository.findByUserIdAndStatusOrderByStartDateDesc(userId, BudgetStatus.ACTIVE).size

        val (score, scoreLabel) = calculateFinancialHealthScore(
            currentIncome = currentIncome,
            currentExpense = currentExpense,
            savingsRatePct = savingsRatePct,
            debtToIncomePct = debtToIncomePct,
            antSharePct = antSharePct,
            hasNegativeAccount = hasNegativeAccount,
            hasActiveBudgets = activeBudgetsCount > 0
        )

        val insights = buildSmartHighlights(
            baseCurrency = baseCurrency,
            currentIncome = currentIncome,
            currentExpense = currentExpense,
            prevExpense = prevExpense,
            expenseDeltaPct = expenseDeltaPct,
            savingsRatePct = savingsRatePct,
            debtToIncomePct = debtToIncomePct,
            antCount = antTxs.size,
            antTotal = antTotal,
            antThreshold = antThreshold,
            hasNegativeAccount = hasNegativeAccount
        )

        val localeEs = Locale.forLanguageTag("es-PE")
        val monthName = targetYm.month.getDisplayName(TextStyle.FULL, localeEs)
            .replaceFirstChar { it.uppercase() }

        return MonthlyInsightsDto(
            baseCurrency = baseCurrency,
            year = targetYm.year,
            month = targetYm.monthValue,
            monthLabel = "$monthName ${targetYm.year}",
            healthScore = score,
            scoreLabel = scoreLabel,
            currentIncome = currentIncome,
            previousIncome = prevIncome,
            incomeDeltaPct = incomeDeltaPct,
            currentExpense = currentExpense,
            previousExpense = prevExpense,
            expenseDeltaPct = expenseDeltaPct,
            netSavings = netSavings,
            savingsRatePct = savingsRatePct,
            debtToIncomePct = debtToIncomePct,
            antExpenseThreshold = antThreshold,
            antExpenseCount = antTxs.size,
            antExpenseTotal = antTotal,
            antExpenseSharePct = antSharePct,
            topAntCategories = topAntCategories,
            insights = insights
        )
    }

    internal fun calculateFinancialHealthScore(
        currentIncome: BigDecimal,
        currentExpense: BigDecimal,
        savingsRatePct: BigDecimal,
        debtToIncomePct: BigDecimal,
        antSharePct: BigDecimal,
        hasNegativeAccount: Boolean,
        hasActiveBudgets: Boolean
    ): Pair<Int, String> {
        if (currentIncome <= BigDecimal.ZERO && currentExpense <= BigDecimal.ZERO) {
            return 70 to "Iniciando mes"
        }

        // 1. Tasa de ahorro (hasta 35 pts)
        val savingsPts = when {
            savingsRatePct >= BigDecimal("25") -> 35
            savingsRatePct >= BigDecimal("15") -> 28
            savingsRatePct >= BigDecimal("5") -> 20
            savingsRatePct >= BigDecimal.ZERO -> 12
            else -> 4
        }

        // 2. Balance flujo (hasta 25 pts)
        val flowPts = when {
            currentIncome > BigDecimal.ZERO && currentExpense <= currentIncome.multiply(BigDecimal("0.75")) -> 25
            currentIncome > BigDecimal.ZERO && currentExpense <= currentIncome -> 18
            currentIncome <= BigDecimal.ZERO && currentExpense > BigDecimal.ZERO -> 8
            else -> 5
        }

        // 3. Carga de deuda (hasta 20 pts)
        val debtPts = when {
            debtToIncomePct <= BigDecimal("15") -> 20
            debtToIncomePct <= BigDecimal("30") -> 15
            debtToIncomePct <= BigDecimal("45") -> 9
            else -> 4
        }

        // 4. Higiene financiera: sin cuentas negativas + control hormiga + presupuestos (hasta 20 pts)
        var hygienePts = 0
        if (!hasNegativeAccount) hygienePts += 10
        hygienePts += when {
            antSharePct <= BigDecimal("10") -> 6
            antSharePct <= BigDecimal("20") -> 4
            else -> 1
        }
        if (hasActiveBudgets) hygienePts += 4

        val total = (savingsPts + flowPts + debtPts + hygienePts).coerceIn(0, 100)
        val label = when {
            total >= 80 -> "Excelente"
            total >= 65 -> "Saludable"
            total >= 45 -> "Atención"
            else -> "Riesgo"
        }
        return total to label
    }

    private fun buildSmartHighlights(
        baseCurrency: String,
        currentIncome: BigDecimal,
        currentExpense: BigDecimal,
        prevExpense: BigDecimal,
        expenseDeltaPct: BigDecimal,
        savingsRatePct: BigDecimal,
        debtToIncomePct: BigDecimal,
        antCount: Int,
        antTotal: BigDecimal,
        antThreshold: BigDecimal,
        hasNegativeAccount: Boolean
    ): List<SmartInsightDto> {
        val list = mutableListOf<SmartInsightDto>()
        val sym = if (baseCurrency == "USD") "US$" else if (baseCurrency == "EUR") "€" else "S/"

        if (hasNegativeAccount) {
            list += SmartInsightDto(
                title = "Cuenta en saldo negativo",
                detail = "Tienes al menos una cuenta por debajo de $sym 0.00. Revisa tus transferencias o ingresos próximos.",
                tone = "WARNING"
            )
        }

        if (prevExpense > BigDecimal.ZERO && currentExpense > BigDecimal.ZERO) {
            val deltaAbs = expenseDeltaPct.abs().setScale(0, RoundingMode.HALF_UP)
            if (expenseDeltaPct <= BigDecimal("-5")) {
                list += SmartInsightDto(
                    title = "Bajaste tus gastos $deltaAbs%",
                    detail = "Llevas $sym ${currentExpense.setScale(2, RoundingMode.HALF_UP)} frente a $sym ${prevExpense.setScale(2, RoundingMode.HALF_UP)} el mes pasado.",
                    tone = "POSITIVE"
                )
            } else if (expenseDeltaPct >= BigDecimal("10")) {
                list += SmartInsightDto(
                    title = "Tus gastos subieron $deltaAbs%",
                    detail = "Superan al mes anterior ($sym ${prevExpense.setScale(2, RoundingMode.HALF_UP)}). Revisa tus presupuestos activos.",
                    tone = "WARNING"
                )
            }
        }

        if (antCount >= 3 && antTotal > BigDecimal.ZERO) {
            list += SmartInsightDto(
                title = "Radar hormiga: $antCount compras pequeñas",
                detail = "Gastos menores a $sym ${antThreshold.setScale(0, RoundingMode.HALF_UP)} ya suman $sym ${antTotal.setScale(2, RoundingMode.HALF_UP)} este mes.",
                tone = "INFO"
            )
        }

        if (currentIncome > BigDecimal.ZERO && savingsRatePct >= BigDecimal("20")) {
            list += SmartInsightDto(
                title = "Gran ritmo de ahorro (${savingsRatePct.setScale(0, RoundingMode.HALF_UP)}%)",
                detail = "Estás reteniendo más del 20% de tus ingresos del mes. Ideal para aportar a una meta.",
                tone = "POSITIVE"
            )
        }

        if (debtToIncomePct > BigDecimal("35")) {
            list += SmartInsightDto(
                title = "Carga de deudas elevada (${debtToIncomePct.setScale(0, RoundingMode.HALF_UP)}%)",
                detail = "Tus cuotas de préstamos superan el 35% de tus ingresos registrados este mes.",
                tone = "WARNING"
            )
        }

        if (list.isEmpty()) {
            list += SmartInsightDto(
                title = "Mes en marcha y bajo control",
                detail = "Registra tus ingresos y gastos del mes para desbloquear comparativas y alertas personalizadas.",
                tone = "INFO"
            )
        }
        return list.take(5)
    }

    private fun percentageChange(current: BigDecimal, previous: BigDecimal): BigDecimal {
        if (previous <= BigDecimal.ZERO) return BigDecimal.ZERO
        return current.subtract(previous)
            .multiply(BigDecimal("100"))
            .divide(previous, 1, RoundingMode.HALF_UP)
    }

    private fun convertSafe(amount: BigDecimal, from: String, to: String): BigDecimal {
        if (from.equals(to, ignoreCase = true)) return MoneyUtils.normalizeMoney(amount)
        val rate = exchangeRateService.resolveRate(from, to)
        return MoneyUtils.convert(amount, rate)
    }

    private fun resolveZone(tz: String): ZoneId =
        runCatching { ZoneId.of(tz) }.getOrElse { ZoneId.of("America/Lima") }
}
