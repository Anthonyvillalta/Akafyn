package com.finanza.report.service

import com.finanza.account.service.AccountService
import com.finanza.category.entity.FlowType
import com.finanza.category.repository.CategoryRepository
import com.finanza.common.exception.ResourceNotFoundException
import com.finanza.common.util.DateRangeUtils
import com.finanza.common.util.MoneyUtils
import com.finanza.common.util.ReportPeriod
import com.finanza.currency.service.ExchangeRateService
import com.finanza.report.dto.BalancePointDto
import com.finanza.report.dto.CashFlowReportDto
import com.finanza.report.dto.CategoryBreakdownItemDto
import com.finanza.report.dto.CategoryDistributionDto
import com.finanza.report.dto.DashboardSummaryDto
import com.finanza.report.dto.IncomeExpenseReportDto
import com.finanza.report.dto.PeriodComparisonItemDto
import com.finanza.savings.entity.SavingsGoalStatus
import com.finanza.savings.service.SavingsGoalService
import com.finanza.transaction.entity.TransactionEntity
import com.finanza.transaction.entity.TransactionStatus
import com.finanza.transaction.entity.TransactionTypeCode
import com.finanza.transaction.repository.TransactionFilterCriteria
import com.finanza.transaction.repository.TransactionRepository
import com.finanza.transaction.repository.TransactionSpecifications
import com.finanza.transaction.repository.TransactionTypeRepository
import com.finanza.transaction.service.TransactionService
import com.finanza.user.repository.UserRepository
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

@Service
class DashboardReportService(
    private val userRepository: UserRepository,
    private val accountService: AccountService,
    private val savingsGoalService: SavingsGoalService,
    private val transactionService: TransactionService,
    private val transactionRepository: TransactionRepository,
    private val transactionTypeRepository: TransactionTypeRepository,
    private val categoryRepository: CategoryRepository,
    private val exchangeRateService: ExchangeRateService
) {

    @Transactional(readOnly = true)
    fun getDashboard(
        userId: Long,
        period: ReportPeriod,
        customStart: LocalDate?,
        customEnd: LocalDate?
    ): DashboardSummaryDto {
        val user = userRepository.findById(userId).orElseThrow {
            ResourceNotFoundException("Usuario no encontrado")
        }
        val zone = resolveZone(user.timezone)
        val range = DateRangeUtils.resolve(period, customStart, customEnd, user.timezone)

        val accountsSummary = accountService.listAccounts(userId, includeInactive = false)
        val goals = savingsGoalService.listGoals(userId).filter { it.status != SavingsGoalStatus.CANCELLED }

        var totalSavingsBase = MoneyUtils.ZERO
        for (goal in goals) {
            val rate = exchangeRateService.resolveRate(goal.currency, user.defaultCurrency)
            totalSavingsBase = totalSavingsBase.add(MoneyUtils.convert(goal.currentAmount, rate))
        }
        totalSavingsBase = MoneyUtils.normalizeMoney(totalSavingsBase)
        val netWorth = MoneyUtils.normalizeMoney(accountsSummary.totalBalanceInBaseCurrency.add(totalSavingsBase))

        val typesById = transactionTypeRepository.findAll().associateBy { it.id }
        val incomeTypeId = requireNotNull(typesById.values.first { it.code == TransactionTypeCode.INCOME }.id)
        val expenseTypeId = requireNotNull(typesById.values.first { it.code == TransactionTypeCode.EXPENSE }.id)

        val totalIncome = MoneyUtils.normalizeMoney(
            transactionRepository.sumBaseAmountByTypeAndPeriod(
                userId, incomeTypeId, TransactionStatus.CONFIRMED, range.startInstant, range.endExclusiveInstant
            )
        )
        val totalExpense = MoneyUtils.normalizeMoney(
            transactionRepository.sumBaseAmountByTypeAndPeriod(
                userId, expenseTypeId, TransactionStatus.CONFIRMED, range.startInstant, range.endExclusiveInstant
            )
        )
        val periodBalance = MoneyUtils.normalizeMoney(totalIncome.subtract(totalExpense))

        val periodTxs = transactionRepository
            .findByUserIdAndStatusAndTransactionDateGreaterThanEqualAndTransactionDateLessThanOrderByTransactionDateAscIdAsc(
                userId, TransactionStatus.CONFIRMED, range.startInstant, range.endExclusiveInstant
            )

        val changesAfterEndDate = transactionRepository.sumSignedNonTransferBaseAmountFrom(
            userId = userId,
            status = TransactionStatus.CONFIRMED,
            excludedCodes = TRANSFER_CODES,
            afterExclusive = range.endExclusiveInstant
        )
        val balanceEvolution = buildBalanceEvolution(
            currentTotalAccountsBalance = accountsSummary.totalBalanceInBaseCurrency,
            periodConfirmedTxs = periodTxs,
            changesAfterEndDate = changesAfterEndDate,
            typesById = typesById,
            startDate = range.startDate,
            endDate = range.endDate,
            zone = zone
        )

        val expensesByCategory = buildCategoryBreakdown(
            userId = userId,
            txs = periodTxs.filter { it.transactionTypeId == expenseTypeId },
            totalAmount = totalExpense
        )

        val comparison = buildPeriodComparison(
            txs = periodTxs,
            incomeTypeId = incomeTypeId,
            expenseTypeId = expenseTypeId,
            startDate = range.startDate,
            endDate = range.endDate,
            zone = zone
        )

        val recentPage = transactionRepository.findAll(
            TransactionSpecifications.withFilter(
                TransactionFilterCriteria(userId = userId)
            ),
            PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "transactionDate", "id"))
        )
        val recentTxs = transactionService.enrichPage(userId, recentPage).content

        return DashboardSummaryDto(
            baseCurrency = user.defaultCurrency,
            period = period,
            startDate = range.startDate,
            endDate = range.endDate,
            totalAccountsBalance = accountsSummary.totalBalanceInBaseCurrency,
            totalSavingsBalance = totalSavingsBase,
            totalNetWorth = netWorth,
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            periodBalance = periodBalance,
            balanceEvolution = balanceEvolution,
            recentTransactions = recentTxs,
            expensesByCategory = expensesByCategory,
            incomeVsExpenseComparison = comparison,
            accounts = accountsSummary.accounts,
            savingsGoals = goals.filter { it.status == SavingsGoalStatus.ACTIVE }
        )
    }

    @Transactional(readOnly = true)
    fun getCategoryDistribution(
        userId: Long,
        flowType: FlowType,
        period: ReportPeriod,
        customStart: LocalDate?,
        customEnd: LocalDate?
    ): CategoryDistributionDto {
        val user = userRepository.findById(userId).orElseThrow { ResourceNotFoundException("Usuario no encontrado") }
        val range = DateRangeUtils.resolve(period, customStart, customEnd, user.timezone)
        val typeCode = if (flowType == FlowType.INCOME) TransactionTypeCode.INCOME else TransactionTypeCode.EXPENSE
        val typeEntity = requireNotNull(transactionTypeRepository.findByCode(typeCode))

        val txs = transactionRepository
            .findByUserIdAndStatusAndTransactionDateGreaterThanEqualAndTransactionDateLessThanOrderByTransactionDateAscIdAsc(
                userId, TransactionStatus.CONFIRMED, range.startInstant, range.endExclusiveInstant
            )
            .filter { it.transactionTypeId == typeEntity.id }

        val total = MoneyUtils.normalizeMoney(txs.fold(BigDecimal.ZERO) { acc, tx -> acc.add(tx.baseAmount) })
        val items = buildCategoryBreakdown(userId, txs, total)

        return CategoryDistributionDto(
            baseCurrency = user.defaultCurrency,
            flowType = flowType,
            startDate = range.startDate,
            endDate = range.endDate,
            totalAmount = total,
            items = items
        )
    }

    @Transactional(readOnly = true)
    fun getIncomeExpensesReport(userId: Long, year: Int, granularity: String): IncomeExpenseReportDto {
        val user = userRepository.findById(userId).orElseThrow { ResourceNotFoundException("Usuario no encontrado") }
        val zone = resolveZone(user.timezone)
        val incomeId = requireNotNull(transactionTypeRepository.findByCode(TransactionTypeCode.INCOME)).id
        val expenseId = requireNotNull(transactionTypeRepository.findByCode(TransactionTypeCode.EXPENSE)).id

        val isYearly = granularity.equals("YEARLY", ignoreCase = true)
        val startDate = if (isYearly) LocalDate.of(year - 4, 1, 1) else LocalDate.of(year, 1, 1)
        val endDate = LocalDate.of(year, 12, 31)

        val txs = transactionRepository
            .findByUserIdAndStatusAndTransactionDateGreaterThanEqualAndTransactionDateLessThanOrderByTransactionDateAscIdAsc(
                userId,
                TransactionStatus.CONFIRMED,
                startDate.atStartOfDay(zone).toInstant(),
                endDate.plusDays(1).atStartOfDay(zone).toInstant()
            )
            .filter { it.transactionTypeId == incomeId || it.transactionTypeId == expenseId }

        val series = if (isYearly) {
            (year - 4..year).map { y ->
                val yTxs = txs.filter { it.transactionDate.atZone(zone).year == y }
                val inc = MoneyUtils.normalizeMoney(yTxs.filter { it.transactionTypeId == incomeId }.fold(BigDecimal.ZERO) { a, t -> a.add(t.baseAmount) })
                val exp = MoneyUtils.normalizeMoney(yTxs.filter { it.transactionTypeId == expenseId }.fold(BigDecimal.ZERO) { a, t -> a.add(t.baseAmount) })
                PeriodComparisonItemDto(y.toString(), inc, exp, MoneyUtils.normalizeMoney(inc.subtract(exp)))
            }
        } else {
            val localeEs = Locale.forLanguageTag("es-PE")
            (1..12).map { month ->
                val mTxs = txs.filter { it.transactionDate.atZone(zone).monthValue == month }
                val inc = MoneyUtils.normalizeMoney(mTxs.filter { it.transactionTypeId == incomeId }.fold(BigDecimal.ZERO) { a, t -> a.add(t.baseAmount) })
                val exp = MoneyUtils.normalizeMoney(mTxs.filter { it.transactionTypeId == expenseId }.fold(BigDecimal.ZERO) { a, t -> a.add(t.baseAmount) })
                val label = YearMonth.of(year, month).month.getDisplayName(TextStyle.SHORT, localeEs)
                    .replaceFirstChar { it.uppercase() }
                PeriodComparisonItemDto(label, inc, exp, MoneyUtils.normalizeMoney(inc.subtract(exp)))
            }
        }

        val totalIncome = MoneyUtils.normalizeMoney(series.fold(BigDecimal.ZERO) { a, s -> a.add(s.income) })
        val totalExpense = MoneyUtils.normalizeMoney(series.fold(BigDecimal.ZERO) { a, s -> a.add(s.expense) })

        return IncomeExpenseReportDto(
            baseCurrency = user.defaultCurrency,
            granularity = if (isYearly) "YEARLY" else "MONTHLY",
            year = year,
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            netBalance = MoneyUtils.normalizeMoney(totalIncome.subtract(totalExpense)),
            series = series
        )
    }

    @Transactional(readOnly = true)
    fun getCashFlow(
        userId: Long,
        period: ReportPeriod,
        customStart: LocalDate?,
        customEnd: LocalDate?
    ): CashFlowReportDto {
        val user = userRepository.findById(userId).orElseThrow { ResourceNotFoundException("Usuario no encontrado") }
        val zone = resolveZone(user.timezone)
        val range = DateRangeUtils.resolve(period, customStart, customEnd, user.timezone)
        val accountsSummary = accountService.listAccounts(userId, includeInactive = false)

        val typesById = transactionTypeRepository.findAll().associateBy { it.id }
        val incomeId = requireNotNull(typesById.values.first { it.code == TransactionTypeCode.INCOME }.id)
        val expenseId = requireNotNull(typesById.values.first { it.code == TransactionTypeCode.EXPENSE }.id)

        val periodTxs = transactionRepository
            .findByUserIdAndStatusAndTransactionDateGreaterThanEqualAndTransactionDateLessThanOrderByTransactionDateAscIdAsc(
                userId, TransactionStatus.CONFIRMED, range.startInstant, range.endExclusiveInstant
            )
        val changesAfterEndDate = transactionRepository.sumSignedNonTransferBaseAmountFrom(
            userId = userId,
            status = TransactionStatus.CONFIRMED,
            excludedCodes = TRANSFER_CODES,
            afterExclusive = range.endExclusiveInstant
        )

        val inflow = MoneyUtils.normalizeMoney(
            periodTxs.filter { it.transactionTypeId == incomeId }.fold(BigDecimal.ZERO) { a, t -> a.add(t.baseAmount) }
        )
        val outflow = MoneyUtils.normalizeMoney(
            periodTxs.filter { it.transactionTypeId == expenseId }.fold(BigDecimal.ZERO) { a, t -> a.add(t.baseAmount) }
        )

        val comparison = buildPeriodComparison(periodTxs, incomeId, expenseId, range.startDate, range.endDate, zone)
        val evolution = buildBalanceEvolution(
            currentTotalAccountsBalance = accountsSummary.totalBalanceInBaseCurrency,
            periodConfirmedTxs = periodTxs,
            changesAfterEndDate = changesAfterEndDate,
            typesById = typesById,
            startDate = range.startDate,
            endDate = range.endDate,
            zone = zone
        )

        return CashFlowReportDto(
            baseCurrency = user.defaultCurrency,
            startDate = range.startDate,
            endDate = range.endDate,
            totalInflow = inflow,
            totalOutflow = outflow,
            netCashFlow = MoneyUtils.normalizeMoney(inflow.subtract(outflow)),
            series = comparison,
            balanceEvolution = evolution
        )
    }

    private fun buildCategoryBreakdown(
        userId: Long,
        txs: List<TransactionEntity>,
        totalAmount: BigDecimal
    ): List<CategoryBreakdownItemDto> {
        val categories = categoryRepository.findAvailableForUser(userId, null, onlyActive = false).associateBy { it.id }
        return txs.groupBy { it.categoryId }
            .map { (catId, group) ->
                val cat = catId?.let { categories[it] }
                val sum = MoneyUtils.normalizeMoney(group.fold(BigDecimal.ZERO) { acc, t -> acc.add(t.baseAmount) })
                val pct = if (totalAmount > BigDecimal.ZERO) {
                    sum.multiply(BigDecimal("100")).divide(totalAmount, 2, RoundingMode.HALF_UP)
                } else {
                    BigDecimal.ZERO
                }
                CategoryBreakdownItemDto(
                    categoryId = catId,
                    categoryName = cat?.name ?: "Sin categoría",
                    colorHex = cat?.colorHex ?: "#6B7280",
                    iconName = cat?.iconName ?: "category",
                    amount = sum,
                    percentage = pct,
                    transactionCount = group.size
                )
            }
            .sortedByDescending { it.amount }
    }

    private fun buildPeriodComparison(
        txs: List<TransactionEntity>,
        incomeTypeId: Short,
        expenseTypeId: Short,
        startDate: LocalDate,
        endDate: LocalDate,
        zone: ZoneId
    ): List<PeriodComparisonItemDto> {
        val daysBetween = java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate)
        return if (daysBetween > 35) {
            val localeEs = Locale.forLanguageTag("es-PE")
            val byMonth = txs.groupBy { YearMonth.from(it.transactionDate.atZone(zone).toLocalDate()) }
            val result = mutableListOf<PeriodComparisonItemDto>()
            var ym = YearMonth.from(startDate)
            val endYm = YearMonth.from(endDate)
            while (!ym.isAfter(endYm)) {
                val mTxs = byMonth[ym].orEmpty()
                val inc = MoneyUtils.normalizeMoney(mTxs.filter { it.transactionTypeId == incomeTypeId }.fold(BigDecimal.ZERO) { a, t -> a.add(t.baseAmount) })
                val exp = MoneyUtils.normalizeMoney(mTxs.filter { it.transactionTypeId == expenseTypeId }.fold(BigDecimal.ZERO) { a, t -> a.add(t.baseAmount) })
                val label = "${ym.month.getDisplayName(TextStyle.SHORT, localeEs).replaceFirstChar { it.uppercase() }} ${ym.year}"
                result += PeriodComparisonItemDto(label, inc, exp, MoneyUtils.normalizeMoney(inc.subtract(exp)))
                ym = ym.plusMonths(1)
            }
            result
        } else {
            val byDay = txs.groupBy { it.transactionDate.atZone(zone).toLocalDate() }
            val result = mutableListOf<PeriodComparisonItemDto>()
            var d = startDate
            while (!d.isAfter(endDate)) {
                val dTxs = byDay[d].orEmpty()
                val inc = MoneyUtils.normalizeMoney(dTxs.filter { it.transactionTypeId == incomeTypeId }.fold(BigDecimal.ZERO) { a, t -> a.add(t.baseAmount) })
                val exp = MoneyUtils.normalizeMoney(dTxs.filter { it.transactionTypeId == expenseTypeId }.fold(BigDecimal.ZERO) { a, t -> a.add(t.baseAmount) })
                result += PeriodComparisonItemDto("${d.dayOfMonth}/${d.monthValue}", inc, exp, MoneyUtils.normalizeMoney(inc.subtract(exp)))
                d = d.plusDays(1)
            }
            result
        }
    }

    companion object {
        private val TRANSFER_CODES = listOf(TransactionTypeCode.TRANSFER_IN, TransactionTypeCode.TRANSFER_OUT)
    }

    internal fun buildBalanceEvolution(
        currentTotalAccountsBalance: BigDecimal,
        periodConfirmedTxs: List<TransactionEntity>,
        changesAfterEndDate: BigDecimal,
        typesById: Map<Short, com.finanza.transaction.entity.TransactionTypeEntity>,
        startDate: LocalDate,
        endDate: LocalDate,
        zone: ZoneId
    ): List<BalancePointDto> {
        val dailySignedChanges = mutableMapOf<LocalDate, BigDecimal>()

        for (tx in periodConfirmedTxs) {
            val type = typesById[tx.transactionTypeId] ?: continue
            // Las transferencias mueven dinero entre cuentas sin alterar el total consolidado en moneda base
            if (type.code == TransactionTypeCode.TRANSFER_IN || type.code == TransactionTypeCode.TRANSFER_OUT) continue

            val signed = tx.baseAmount.multiply(BigDecimal.valueOf(type.balanceSign.toLong()))
            val txDate = tx.transactionDate.atZone(zone).toLocalDate()
            if (!txDate.isBefore(startDate) && !txDate.isAfter(endDate)) {
                dailySignedChanges[txDate] = (dailySignedChanges[txDate] ?: BigDecimal.ZERO).add(signed)
            }
        }

        // Balance al cierre de `endDate` = balance actual menos movimientos posteriores a `endDate`
        var runningBalanceAtEnd = currentTotalAccountsBalance.subtract(changesAfterEndDate)
        val daysBetween = java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate)

        // Construir saldo diario de fin a inicio y luego invertir orden cronológico
        val dailyBalances = linkedMapOf<LocalDate, BigDecimal>()
        var cursor = endDate
        while (!cursor.isBefore(startDate)) {
            dailyBalances[cursor] = MoneyUtils.normalizeMoney(runningBalanceAtEnd)
            val dayDelta = dailySignedChanges[cursor] ?: BigDecimal.ZERO
            runningBalanceAtEnd = runningBalanceAtEnd.subtract(dayDelta)
            cursor = cursor.minusDays(1)
        }

        val ordered = dailyBalances.entries.reversed()
        return if (daysBetween > 45) {
            // Agrupar al último día de cada mes cuando el rango es extenso
            ordered.groupBy { YearMonth.from(it.key) }.values.map { monthEntries ->
                val last = monthEntries.last()
                BalancePointDto("${last.key.monthValue}/${last.key.year}", last.key, last.value)
            }
        } else {
            ordered.map { (date, bal) ->
                BalancePointDto("${date.dayOfMonth}/${date.monthValue}", date, bal)
            }
        }
    }

    private fun resolveZone(tz: String): ZoneId =
        runCatching { ZoneId.of(tz) }.getOrElse { ZoneId.of("America/Lima") }
}
