package com.finanza.personaldebt.service

import com.finanza.account.entity.AccountStatus
import com.finanza.account.repository.AccountRepository
import com.finanza.category.entity.FlowType
import com.finanza.category.repository.CategoryRepository
import com.finanza.common.audit.AuditService
import com.finanza.common.exception.BusinessRuleException
import com.finanza.common.exception.ResourceNotFoundException
import com.finanza.common.util.MoneyUtils
import com.finanza.currency.service.ExchangeRateService
import com.finanza.notification.entity.NotificationType
import com.finanza.notification.service.NotificationService
import com.finanza.personaldebt.dto.CreatePersonalDebtRequest
import com.finanza.personaldebt.dto.ExtendPersonalDebtRequest
import com.finanza.personaldebt.dto.PersonalDebtDto
import com.finanza.personaldebt.dto.PersonalDebtPaymentDto
import com.finanza.personaldebt.dto.PersonalDebtsOverviewDto
import com.finanza.personaldebt.dto.RecordPersonalDebtPaymentRequest
import com.finanza.personaldebt.entity.PersonalDebtDirection
import com.finanza.personaldebt.entity.PersonalDebtEntity
import com.finanza.personaldebt.entity.PersonalDebtInterestPeriod
import com.finanza.personaldebt.entity.PersonalDebtPaymentEntity
import com.finanza.personaldebt.entity.PersonalDebtStatus
import com.finanza.personaldebt.repository.PersonalDebtPaymentRepository
import com.finanza.personaldebt.repository.PersonalDebtRepository
import com.finanza.transaction.dto.CreateTransactionRequest
import com.finanza.transaction.dto.EntryKind
import com.finanza.transaction.service.TransactionService
import com.finanza.user.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

@Service
class PersonalDebtService(
    private val debtRepository: PersonalDebtRepository,
    private val paymentRepository: PersonalDebtPaymentRepository,
    private val accountRepository: AccountRepository,
    private val categoryRepository: CategoryRepository,
    private val userRepository: UserRepository,
    private val exchangeRateService: ExchangeRateService,
    private val transactionService: TransactionService,
    private val notificationService: NotificationService,
    private val auditService: AuditService
) {

    companion object {
        private val LIMA_ZONE: ZoneId = ZoneId.of("America/Lima")
        private val HUNDRED: BigDecimal = BigDecimal("100")
    }

    @Transactional(readOnly = true)
    fun getOverview(userId: Long): PersonalDebtsOverviewDto {
        val baseCurrency = userRepository.findById(userId).map { it.defaultCurrency }.orElse("PEN")
        val debts = debtRepository.findByUserIdOrderByStatusAscDueDateAscCreatedAtDesc(userId)
        val accountsById = accountRepository.findByUserIdOrderByStatusAscNameAsc(userId).associateBy { it.id }
        val paymentsByDebt = if (debts.isNotEmpty()) {
            paymentRepository.findByDebtIdInOrderByPaidAtDesc(debts.mapNotNull { it.id }).groupBy { it.debtId }
        } else {
            emptyMap()
        }

        var totalReceivable = MoneyUtils.ZERO
        var totalPayable = MoneyUtils.ZERO
        var totalInterestReceivable = MoneyUtils.ZERO
        var totalInterestPayable = MoneyUtils.ZERO
        var openReceivableCount = 0
        var openPayableCount = 0
        var settledCount = 0

        for (debt in debts) {
            if (debt.status == PersonalDebtStatus.SETTLED || debt.remainingAmount <= BigDecimal.ZERO) {
                settledCount++
                continue
            }
            val inBase = convertSafe(debt.remainingAmount, debt.currency, baseCurrency)
            val interestInBase = convertSafe(debt.interestAmount, debt.currency, baseCurrency)
            if (debt.direction == PersonalDebtDirection.RECEIVABLE) {
                totalReceivable = totalReceivable.add(inBase)
                totalInterestReceivable = totalInterestReceivable.add(interestInBase)
                openReceivableCount++
            } else {
                totalPayable = totalPayable.add(inBase)
                totalInterestPayable = totalInterestPayable.add(interestInBase)
                openPayableCount++
            }
        }

        val normalizedRec = MoneyUtils.normalizeMoney(totalReceivable)
        val normalizedPay = MoneyUtils.normalizeMoney(totalPayable)
        val today = LocalDate.now(LIMA_ZONE)

        return PersonalDebtsOverviewDto(
            baseCurrency = baseCurrency,
            totalReceivable = normalizedRec,
            totalPayable = normalizedPay,
            netBalance = MoneyUtils.normalizeMoney(normalizedRec.subtract(normalizedPay)),
            totalExpectedInterestReceivable = MoneyUtils.normalizeMoney(totalInterestReceivable),
            totalExpectedInterestPayable = MoneyUtils.normalizeMoney(totalInterestPayable),
            openReceivableCount = openReceivableCount,
            openPayableCount = openPayableCount,
            settledCount = settledCount,
            items = debts.map { it.toDto(paymentsByDebt[it.id].orEmpty(), accountsById, today) }
        )
    }

    @Transactional
    fun createDebt(userId: Long, request: CreatePersonalDebtRequest): PersonalDebtDto {
        val currency = MoneyUtils.normalizeCurrency(request.currency)
        val principal = MoneyUtils.requirePositive(request.amount, "amount")
        val now = Instant.now()
        val today = LocalDate.now(LIMA_ZONE)
        val startDate = request.startDate ?: today

        val calc = computeTerms(
            principal = principal,
            rawRatePct = request.interestRatePct,
            rawPeriod = request.interestPeriod,
            rawTermCount = request.termCount,
            rawTermDays = request.termDays,
            startDate = startDate,
            explicitDueDate = request.dueDate
        )

        var disbursementTxId: Long? = null
        var disbursementAccountName: String? = null
        val accountsById = mutableMapOf<Long?, com.finanza.account.entity.AccountEntity>()

        if (request.disbursementAccountId != null) {
            val account = accountRepository.findByIdAndUserId(request.disbursementAccountId, userId)
                ?: throw ResourceNotFoundException("Cuenta de desembolso no encontrada")
            if (account.status != AccountStatus.ACTIVE) {
                throw BusinessRuleException("La cuenta '${account.name}' está desactivada")
            }
            accountsById[account.id] = account
            disbursementAccountName = account.name

            val accountAmount = convertSafe(principal, currency, account.currency)
            val isReceivable = request.direction == PersonalDebtDirection.RECEIVABLE
            // Si yo presto (RECEIVABLE), sale dinero de mi cuenta (EXPENSE). Si me prestan (PAYABLE), entra dinero (INCOME).
            val kind = if (isReceivable) EntryKind.EXPENSE else EntryKind.INCOME
            val categoryId = resolveCategoryId(userId, if (isReceivable) FlowType.EXPENSE else FlowType.INCOME)
            val desc = if (isReceivable) {
                "Préstamo entregado a ${request.counterpartyName.trim()} - ${request.concept.trim()}"
            } else {
                "Préstamo recibido de ${request.counterpartyName.trim()} - ${request.concept.trim()}"
            }

            val createdTx = transactionService.createIncomeOrExpense(
                userId = userId,
                request = CreateTransactionRequest(
                    kind = kind,
                    accountId = requireNotNull(account.id),
                    categoryId = categoryId,
                    paymentMethodId = null,
                    amount = accountAmount,
                    description = desc.take(200),
                    sourceOrMerchant = request.counterpartyName.trim(),
                    notes = buildDisbursementNote(calc.interestRatePct, calc.interestPeriod, calc.totalAmount, currency),
                    transactionDate = now
                ),
                ipAddress = null,
                userAgent = "AKAFYN-PERSONAL-DEBT"
            )
            disbursementTxId = createdTx.id
        }

        val saved = debtRepository.save(
            PersonalDebtEntity(
                userId = userId,
                direction = request.direction,
                counterpartyName = request.counterpartyName.trim(),
                counterpartyPhone = request.counterpartyPhone?.trim()?.ifBlank { null },
                concept = request.concept.trim(),
                currency = currency,
                originalAmount = principal,
                interestRatePct = calc.interestRatePct,
                interestPeriod = calc.interestPeriod,
                termCount = calc.termCount,
                termDays = calc.termDays,
                interestAmount = calc.interestAmount,
                remainingPrincipal = principal,
                startDate = startDate,
                remainingAmount = calc.totalAmount,
                dueDate = calc.dueDate,
                notes = request.notes?.trim()?.ifBlank { null },
                disbursementAccountId = request.disbursementAccountId,
                disbursementTransactionId = disbursementTxId,
                status = PersonalDebtStatus.OPEN,
                createdAt = now,
                updatedAt = now
            )
        )

        auditService.record(
            userId = userId,
            entityName = "PERSONAL_DEBT",
            entityId = requireNotNull(saved.id),
            action = "PERSONAL_DEBT_CREATED",
            newValues = mapOf(
                "direction" to saved.direction.name,
                "counterparty" to saved.counterpartyName,
                "principal" to saved.originalAmount.toPlainString(),
                "interestRatePct" to saved.interestRatePct.toPlainString(),
                "interestPeriod" to saved.interestPeriod.name,
                "interestAmount" to saved.interestAmount.toPlainString(),
                "totalAmount" to saved.totalAmountDue().toPlainString(),
                "currency" to saved.currency,
                "disbursementAccount" to (disbursementAccountName ?: "NONE")
            )
        )

        return saved.toDto(emptyList(), accountsById, today)
    }

    @Transactional
    fun extendDebt(userId: Long, debtId: Long, request: ExtendPersonalDebtRequest): PersonalDebtDto {
        val debt = debtRepository.findByIdAndUserId(debtId, userId)
            ?: throw ResourceNotFoundException("Deuda personal no encontrada")
        if (debt.status == PersonalDebtStatus.SETTLED || debt.remainingAmount <= BigDecimal.ZERO) {
            throw BusinessRuleException("Esta deuda ya fue saldada y no se puede renovar")
        }

        val today = LocalDate.now(LIMA_ZONE)
        val extraPeriods = request.extraPeriods.coerceAtLeast(1)
        val effectiveRate = (request.interestRatePct ?: debt.interestRatePct).max(BigDecimal.ZERO)
        val baseForInterest = if (request.applyOnRemaining) debt.remainingAmount else debt.effectiveRemainingPrincipal()

        val extraInterest = if (request.extraInterestAmount != null) {
            MoneyUtils.normalizeMoney(request.extraInterestAmount.max(BigDecimal.ZERO))
        } else if (effectiveRate > BigDecimal.ZERO) {
            val multiplier = when (debt.interestPeriod) {
                PersonalDebtInterestPeriod.NONE, PersonalDebtInterestPeriod.FIXED -> BigDecimal.ONE
                PersonalDebtInterestPeriod.DAILY,
                PersonalDebtInterestPeriod.WEEKLY,
                PersonalDebtInterestPeriod.BIWEEKLY,
                PersonalDebtInterestPeriod.MONTHLY -> BigDecimal.valueOf(extraPeriods.toLong())
            }
            MoneyUtils.normalizeMoney(
                baseForInterest.multiply(effectiveRate).multiply(multiplier)
                    .divide(HUNDRED, 4, RoundingMode.HALF_UP)
            )
        } else {
            MoneyUtils.ZERO
        }

        val anchorDate = listOfNotNull(debt.dueDate, today).maxOrNull() ?: today
        val computedNewDueDate = request.newDueDate ?: when {
            request.extraDays != null -> anchorDate.plusDays(request.extraDays.toLong())
            debt.interestPeriod == PersonalDebtInterestPeriod.DAILY -> anchorDate.plusDays(extraPeriods.toLong())
            debt.interestPeriod == PersonalDebtInterestPeriod.WEEKLY -> anchorDate.plusWeeks(extraPeriods.toLong())
            debt.interestPeriod == PersonalDebtInterestPeriod.BIWEEKLY -> anchorDate.plusDays(15L * extraPeriods)
            debt.interestPeriod == PersonalDebtInterestPeriod.MONTHLY -> anchorDate.plusMonths(extraPeriods.toLong())
            debt.termDays != null && debt.termDays!! > 0 -> anchorDate.plusDays(debt.termDays!!.toLong())
            else -> anchorDate.plusDays(15L)
        }

        val addedDays = ChronoUnit.DAYS.between(anchorDate, computedNewDueDate).toInt().coerceAtLeast(0)
        debt.interestAmount = MoneyUtils.normalizeMoney(debt.interestAmount.add(extraInterest))
        debt.remainingAmount = MoneyUtils.normalizeMoney(debt.remainingAmount.add(extraInterest))
        if (request.interestRatePct != null && request.interestRatePct > BigDecimal.ZERO) {
            debt.interestRatePct = request.interestRatePct.setScale(4, RoundingMode.HALF_UP)
            if (debt.interestPeriod == PersonalDebtInterestPeriod.NONE) {
                debt.interestPeriod = PersonalDebtInterestPeriod.FIXED
            }
        }
        debt.termCount += extraPeriods
        debt.termDays = (debt.termDays ?: 0) + addedDays
        debt.dueDate = computedNewDueDate
        if (!request.notes.isNullOrBlank()) {
            val existing = debt.notes?.takeIf { it.isNotBlank() }
            debt.notes = listOfNotNull(existing, request.notes.trim()).joinToString(" | ").take(255)
        }
        debt.updatedAt = Instant.now()
        debtRepository.save(debt)

        notificationService.dispatch(
            userId = userId,
            type = NotificationType.RECURRING_EXECUTED,
            title = "Plazo renovado: ${debt.counterpartyName}",
            body = "Se sumó ${debt.currency} ${extraInterest.setScale(2, RoundingMode.HALF_UP)} de interés. " +
                "Nuevo pendiente: ${debt.currency} ${debt.remainingAmount.setScale(2, RoundingMode.HALF_UP)} (vence $computedNewDueDate).",
            referenceEntity = "PERSONAL_DEBT",
            referenceId = debt.id
        )

        auditService.record(
            userId = userId,
            entityName = "PERSONAL_DEBT",
            entityId = requireNotNull(debt.id),
            action = "PERSONAL_DEBT_EXTENDED",
            newValues = mapOf(
                "extraInterest" to extraInterest.toPlainString(),
                "newDueDate" to computedNewDueDate.toString(),
                "newRemaining" to debt.remainingAmount.toPlainString()
            )
        )

        val accountsById = accountRepository.findByUserIdOrderByStatusAscNameAsc(userId).associateBy { it.id }
        val payments = paymentRepository.findByDebtIdOrderByPaidAtDesc(requireNotNull(debt.id))
        return debt.toDto(payments, accountsById, today)
    }

    @Transactional
    fun recordPayment(userId: Long, debtId: Long, request: RecordPersonalDebtPaymentRequest): PersonalDebtDto {
        val debt = debtRepository.findByIdAndUserId(debtId, userId)
            ?: throw ResourceNotFoundException("Deuda personal no encontrada")
        if (debt.status == PersonalDebtStatus.SETTLED || debt.remainingAmount <= BigDecimal.ZERO) {
            throw BusinessRuleException("Esta deuda personal ya fue saldada por completo")
        }

        val rawPay = MoneyUtils.requirePositive(request.amount, "amount")
        val appliedAmount = rawPay.min(debt.remainingAmount)
        var linkedTxId: Long? = null
        var accountNameUsed: String? = null

        if (request.accountId != null) {
            val account = accountRepository.findByIdAndUserId(request.accountId, userId)
                ?: throw ResourceNotFoundException("Cuenta asociada no encontrada")
            if (account.status != AccountStatus.ACTIVE) {
                throw BusinessRuleException("La cuenta '${account.name}' está desactivada")
            }
            accountNameUsed = account.name

            val accountAmount = convertSafe(appliedAmount, debt.currency, account.currency)
            val isReceivable = debt.direction == PersonalDebtDirection.RECEIVABLE
            val kind = if (isReceivable) EntryKind.INCOME else EntryKind.EXPENSE
            val categoryId = resolveCategoryId(userId, if (isReceivable) FlowType.INCOME else FlowType.EXPENSE)
            val desc = if (isReceivable) {
                "Cobro a ${debt.counterpartyName} - ${debt.concept}"
            } else {
                "Pago a ${debt.counterpartyName} - ${debt.concept}"
            }

            val createdTx = transactionService.createIncomeOrExpense(
                userId = userId,
                request = CreateTransactionRequest(
                    kind = kind,
                    accountId = requireNotNull(account.id),
                    categoryId = categoryId,
                    paymentMethodId = null,
                    amount = accountAmount,
                    description = desc.take(200),
                    sourceOrMerchant = debt.counterpartyName,
                    notes = request.notes?.trim()?.ifBlank { null } ?: "Abono de deuda personal",
                    transactionDate = Instant.now()
                ),
                ipAddress = null,
                userAgent = "AKAFYN-PERSONAL-DEBT"
            )
            linkedTxId = createdTx.id
        }

        val now = Instant.now()
        paymentRepository.save(
            PersonalDebtPaymentEntity(
                debtId = requireNotNull(debt.id),
                userId = userId,
                accountId = request.accountId,
                transactionId = linkedTxId,
                amount = appliedAmount,
                currency = debt.currency,
                notes = request.notes?.trim()?.ifBlank { null },
                paidAt = now
            )
        )

        val currentPendingInterest = debt.pendingInterestDue()
        val currentPrincipal = debt.effectiveRemainingPrincipal()
        val paidTowardInterest = appliedAmount.min(currentPendingInterest)
        val paidTowardPrincipal = appliedAmount.subtract(paidTowardInterest).max(BigDecimal.ZERO)
        val newRemainingPrincipal = MoneyUtils.normalizeMoney(currentPrincipal.subtract(paidTowardPrincipal).max(BigDecimal.ZERO))

        debt.remainingPrincipal = newRemainingPrincipal
        debt.remainingAmount = MoneyUtils.normalizeMoney(debt.remainingAmount.subtract(appliedAmount).max(BigDecimal.ZERO))

        var renewedExtraInterest = MoneyUtils.ZERO
        var renewedDueDate: LocalDate? = null
        val today = LocalDate.now(LIMA_ZONE)

        if (request.renewAfterPayment && debt.remainingAmount > BigDecimal.ZERO && newRemainingPrincipal > BigDecimal.ZERO) {
            val effectiveRate = (request.nextPeriodRatePct ?: debt.interestRatePct).max(BigDecimal.ZERO)
            if (effectiveRate > BigDecimal.ZERO) {
                renewedExtraInterest = MoneyUtils.normalizeMoney(
                    newRemainingPrincipal.multiply(effectiveRate).divide(HUNDRED, 4, RoundingMode.HALF_UP)
                )
                if (request.nextPeriodRatePct != null) {
                    debt.interestRatePct = effectiveRate.setScale(4, RoundingMode.HALF_UP)
                    if (debt.interestPeriod == PersonalDebtInterestPeriod.NONE) {
                        debt.interestPeriod = PersonalDebtInterestPeriod.MONTHLY
                    }
                }
            }
            val anchorDate = listOfNotNull(debt.dueDate, today).maxOrNull() ?: today
            val computedNextDue = request.nextDueDate ?: when (debt.interestPeriod) {
                PersonalDebtInterestPeriod.DAILY -> anchorDate.plusDays(1L)
                PersonalDebtInterestPeriod.WEEKLY -> anchorDate.plusWeeks(1L)
                PersonalDebtInterestPeriod.BIWEEKLY -> anchorDate.plusDays(15L)
                PersonalDebtInterestPeriod.MONTHLY -> anchorDate.plusMonths(1L)
                PersonalDebtInterestPeriod.FIXED -> anchorDate.plusDays((debt.termDays ?: 30).toLong().coerceAtLeast(1L))
                PersonalDebtInterestPeriod.NONE -> anchorDate.plusMonths(1L)
            }
            val addedDays = ChronoUnit.DAYS.between(anchorDate, computedNextDue).toInt().coerceAtLeast(0)
            debt.interestAmount = MoneyUtils.normalizeMoney(debt.interestAmount.add(renewedExtraInterest))
            debt.remainingAmount = MoneyUtils.normalizeMoney(debt.remainingAmount.add(renewedExtraInterest))
            debt.termCount += 1
            debt.termDays = (debt.termDays ?: 0) + addedDays
            debt.dueDate = computedNextDue
            renewedDueDate = computedNextDue
        }

        if (debt.remainingAmount <= BigDecimal.ZERO) {
            debt.remainingAmount = MoneyUtils.ZERO
            debt.remainingPrincipal = MoneyUtils.ZERO
            debt.status = PersonalDebtStatus.SETTLED
        }
        debt.updatedAt = now
        debtRepository.save(debt)

        val actionTitle = when {
            debt.status == PersonalDebtStatus.SETTLED -> "¡Deuda saldada con ${debt.counterpartyName}!"
            renewedDueDate != null -> "Interés registrado y renovado: ${debt.counterpartyName}"
            else -> "Abono registrado: ${debt.counterpartyName}"
        }
        val acctSuffix = if (accountNameUsed != null) " en $accountNameUsed" else ""
        val renewSuffix = if (renewedDueDate != null) {
            " Capital vigente: ${debt.currency} ${newRemainingPrincipal.setScale(2, RoundingMode.HALF_UP)} (+${debt.currency} ${renewedExtraInterest.setScale(2, RoundingMode.HALF_UP)} nuevo interés, vence $renewedDueDate)."
        } else {
            ""
        }
        notificationService.dispatch(
            userId = userId,
            type = NotificationType.RECURRING_EXECUTED,
            title = actionTitle,
            body = "Se registró ${debt.currency} ${appliedAmount.setScale(2, RoundingMode.HALF_UP)}$acctSuffix.$renewSuffix " +
                "Pendiente: ${debt.currency} ${debt.remainingAmount.setScale(2, RoundingMode.HALF_UP)}.",
            referenceEntity = "PERSONAL_DEBT",
            referenceId = debt.id
        )

        val accountsById = accountRepository.findByUserIdOrderByStatusAscNameAsc(userId).associateBy { it.id }
        val payments = paymentRepository.findByDebtIdOrderByPaidAtDesc(requireNotNull(debt.id))
        return debt.toDto(payments, accountsById, today)
    }

    @Transactional
    fun deleteDebt(userId: Long, debtId: Long) {
        val debt = debtRepository.findByIdAndUserId(debtId, userId)
            ?: throw ResourceNotFoundException("Deuda personal no encontrada")
        debtRepository.delete(debt)
        auditService.record(
            userId = userId,
            entityName = "PERSONAL_DEBT",
            entityId = debtId,
            action = "PERSONAL_DEBT_DELETED",
            oldValues = mapOf("counterparty" to debt.counterpartyName, "concept" to debt.concept)
        )
    }

    private data class ComputedLoanTerms(
        val interestRatePct: BigDecimal,
        val interestPeriod: PersonalDebtInterestPeriod,
        val termCount: Int,
        val termDays: Int?,
        val interestAmount: BigDecimal,
        val totalAmount: BigDecimal,
        val dueDate: LocalDate?
    )

    private fun computeTerms(
        principal: BigDecimal,
        rawRatePct: BigDecimal,
        rawPeriod: PersonalDebtInterestPeriod,
        rawTermCount: Int,
        rawTermDays: Int?,
        startDate: LocalDate,
        explicitDueDate: LocalDate?
    ): ComputedLoanTerms {
        val rate = rawRatePct.max(BigDecimal.ZERO).setScale(4, RoundingMode.HALF_UP)
        val termCount = rawTermCount.coerceAtLeast(1)

        val effectivePeriod = when {
            rate <= BigDecimal.ZERO -> PersonalDebtInterestPeriod.NONE
            rawPeriod == PersonalDebtInterestPeriod.NONE -> PersonalDebtInterestPeriod.FIXED
            else -> rawPeriod
        }

        val interestAmount = when (effectivePeriod) {
            PersonalDebtInterestPeriod.NONE -> MoneyUtils.ZERO
            PersonalDebtInterestPeriod.FIXED -> MoneyUtils.normalizeMoney(
                principal.multiply(rate).divide(HUNDRED, 4, RoundingMode.HALF_UP)
            )
            PersonalDebtInterestPeriod.DAILY,
            PersonalDebtInterestPeriod.WEEKLY,
            PersonalDebtInterestPeriod.BIWEEKLY,
            PersonalDebtInterestPeriod.MONTHLY -> MoneyUtils.normalizeMoney(
                principal.multiply(rate).multiply(BigDecimal.valueOf(termCount.toLong()))
                    .divide(HUNDRED, 4, RoundingMode.HALF_UP)
            )
        }

        val computedDueDate = explicitDueDate ?: when (effectivePeriod) {
            PersonalDebtInterestPeriod.NONE -> rawTermDays?.let { startDate.plusDays(it.toLong()) }
            PersonalDebtInterestPeriod.FIXED -> rawTermDays?.let { startDate.plusDays(it.toLong()) }
            PersonalDebtInterestPeriod.DAILY -> startDate.plusDays(termCount.toLong())
            PersonalDebtInterestPeriod.WEEKLY -> startDate.plusWeeks(termCount.toLong())
            PersonalDebtInterestPeriod.BIWEEKLY -> startDate.plusDays(15L * termCount)
            PersonalDebtInterestPeriod.MONTHLY -> startDate.plusMonths(termCount.toLong())
        }

        val computedTermDays = rawTermDays ?: computedDueDate?.let {
            ChronoUnit.DAYS.between(startDate, it).toInt().takeIf { days -> days > 0 }
        }

        val totalAmount = MoneyUtils.normalizeMoney(principal.add(interestAmount))

        return ComputedLoanTerms(
            interestRatePct = if (effectivePeriod == PersonalDebtInterestPeriod.NONE) BigDecimal.ZERO.setScale(4) else rate,
            interestPeriod = effectivePeriod,
            termCount = termCount,
            termDays = computedTermDays,
            interestAmount = interestAmount,
            totalAmount = totalAmount,
            dueDate = computedDueDate
        )
    }

    private fun buildDisbursementNote(
        ratePct: BigDecimal,
        period: PersonalDebtInterestPeriod,
        totalAmount: BigDecimal,
        currency: String
    ): String {
        if (period == PersonalDebtInterestPeriod.NONE || ratePct <= BigDecimal.ZERO) {
            return "Desembolso de préstamo personal sin interés"
        }
        val periodLabel = when (period) {
            PersonalDebtInterestPeriod.FIXED -> "tasa única"
            PersonalDebtInterestPeriod.DAILY -> "diario"
            PersonalDebtInterestPeriod.WEEKLY -> "semanal"
            PersonalDebtInterestPeriod.BIWEEKLY -> "quincenal"
            PersonalDebtInterestPeriod.MONTHLY -> "mensual"
            PersonalDebtInterestPeriod.NONE -> ""
        }
        return "Préstamo al ${ratePct.stripTrailingZeros().toPlainString()}% $periodLabel · Total pactado: $currency ${totalAmount.setScale(2, RoundingMode.HALF_UP)}"
    }

    private fun resolveCategoryId(userId: Long, flowType: FlowType): Long {
        val available = categoryRepository.findAvailableForUser(userId, flowType, onlyActive = true)
        val preferred = available.firstOrNull {
            val n = it.name.lowercase()
            "deud" in n || "préstam" in n || "prestam" in n || "otros" in n
        } ?: available.firstOrNull()
            ?: throw BusinessRuleException("No se encontró una categoría activa disponible para registrar el movimiento")
        return requireNotNull(preferred.id)
    }

    private fun convertSafe(amount: BigDecimal, from: String, to: String): BigDecimal {
        if (from.equals(to, ignoreCase = true)) return MoneyUtils.normalizeMoney(amount)
        val rate = exchangeRateService.resolveRate(from, to)
        return MoneyUtils.convert(amount, rate)
    }

    private fun PersonalDebtEntity.toDto(
        payments: List<PersonalDebtPaymentEntity>,
        accountsById: Map<Long?, com.finanza.account.entity.AccountEntity>,
        today: LocalDate
    ): PersonalDebtDto {
        val totalDue = MoneyUtils.normalizeMoney(totalAmountDue())
        val paid = MoneyUtils.normalizeMoney(totalDue.subtract(remainingAmount).max(BigDecimal.ZERO))
        val remPrincipal = MoneyUtils.normalizeMoney(effectiveRemainingPrincipal())
        val pendingInt = MoneyUtils.normalizeMoney(pendingInterestDue())
        val nextPeriodPreview = if (status == PersonalDebtStatus.OPEN && remPrincipal > BigDecimal.ZERO && interestRatePct > BigDecimal.ZERO) {
            MoneyUtils.normalizeMoney(remPrincipal.multiply(interestRatePct).divide(HUNDRED, 4, RoundingMode.HALF_UP))
        } else {
            MoneyUtils.ZERO
        }
        val pct = if (totalDue > BigDecimal.ZERO) {
            paid.multiply(HUNDRED).divide(totalDue, 2, RoundingMode.HALF_UP)
                .coerceAtMost(BigDecimal("100.00"))
        } else {
            BigDecimal.ZERO
        }
        val daysUntilDue = if (status == PersonalDebtStatus.OPEN && dueDate != null) {
            ChronoUnit.DAYS.between(today, dueDate)
        } else {
            null
        }
        return PersonalDebtDto(
            id = requireNotNull(id),
            direction = direction,
            counterpartyName = counterpartyName,
            counterpartyPhone = counterpartyPhone,
            concept = concept,
            currency = currency,
            originalAmount = originalAmount,
            interestRatePct = interestRatePct,
            interestPeriod = interestPeriod,
            termCount = termCount,
            termDays = termDays,
            interestAmount = interestAmount,
            totalAmount = totalDue,
            remainingPrincipal = remPrincipal,
            pendingInterestAmount = pendingInt,
            nextPeriodInterestPreview = nextPeriodPreview,
            remainingAmount = remainingAmount,
            paidAmount = paid,
            progressPercentage = pct,
            startDate = startDate,
            dueDate = dueDate,
            daysUntilDue = daysUntilDue,
            disbursementAccountId = disbursementAccountId,
            disbursementAccountName = disbursementAccountId?.let { accountsById[it]?.name },
            notes = notes,
            status = status,
            createdAt = createdAt,
            payments = payments.map { p ->
                PersonalDebtPaymentDto(
                    id = requireNotNull(p.id),
                    accountId = p.accountId,
                    accountName = p.accountId?.let { accountsById[it]?.name },
                    transactionId = p.transactionId,
                    amount = p.amount,
                    currency = p.currency,
                    notes = p.notes,
                    paidAt = p.paidAt
                )
            }
        )
    }
}
