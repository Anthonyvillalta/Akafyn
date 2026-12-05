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
import com.finanza.personaldebt.dto.PersonalDebtDto
import com.finanza.personaldebt.dto.PersonalDebtPaymentDto
import com.finanza.personaldebt.dto.PersonalDebtsOverviewDto
import com.finanza.personaldebt.dto.RecordPersonalDebtPaymentRequest
import com.finanza.personaldebt.entity.PersonalDebtDirection
import com.finanza.personaldebt.entity.PersonalDebtEntity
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
        var openReceivableCount = 0
        var openPayableCount = 0
        var settledCount = 0

        for (debt in debts) {
            if (debt.status == PersonalDebtStatus.SETTLED || debt.remainingAmount <= BigDecimal.ZERO) {
                settledCount++
                continue
            }
            val inBase = convertSafe(debt.remainingAmount, debt.currency, baseCurrency)
            if (debt.direction == PersonalDebtDirection.RECEIVABLE) {
                totalReceivable = totalReceivable.add(inBase)
                openReceivableCount++
            } else {
                totalPayable = totalPayable.add(inBase)
                openPayableCount++
            }
        }

        val normalizedRec = MoneyUtils.normalizeMoney(totalReceivable)
        val normalizedPay = MoneyUtils.normalizeMoney(totalPayable)

        return PersonalDebtsOverviewDto(
            baseCurrency = baseCurrency,
            totalReceivable = normalizedRec,
            totalPayable = normalizedPay,
            netBalance = MoneyUtils.normalizeMoney(normalizedRec.subtract(normalizedPay)),
            openReceivableCount = openReceivableCount,
            openPayableCount = openPayableCount,
            settledCount = settledCount,
            items = debts.map { it.toDto(paymentsByDebt[it.id].orEmpty(), accountsById) }
        )
    }

    @Transactional
    fun createDebt(userId: Long, request: CreatePersonalDebtRequest): PersonalDebtDto {
        val currency = MoneyUtils.normalizeCurrency(request.currency)
        val amount = MoneyUtils.requirePositive(request.amount, "amount")
        val now = Instant.now()

        val saved = debtRepository.save(
            PersonalDebtEntity(
                userId = userId,
                direction = request.direction,
                counterpartyName = request.counterpartyName.trim(),
                counterpartyPhone = request.counterpartyPhone?.trim()?.ifBlank { null },
                concept = request.concept.trim(),
                currency = currency,
                originalAmount = amount,
                remainingAmount = amount,
                dueDate = request.dueDate,
                notes = request.notes?.trim()?.ifBlank { null },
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
                "amount" to saved.originalAmount.toPlainString(),
                "currency" to saved.currency
            )
        )

        return saved.toDto(emptyList(), emptyMap())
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

        debt.remainingAmount = MoneyUtils.normalizeMoney(debt.remainingAmount.subtract(appliedAmount).max(BigDecimal.ZERO))
        if (debt.remainingAmount <= BigDecimal.ZERO) {
            debt.remainingAmount = MoneyUtils.ZERO
            debt.status = PersonalDebtStatus.SETTLED
        }
        debt.updatedAt = now
        debtRepository.save(debt)

        val actionTitle = if (debt.status == PersonalDebtStatus.SETTLED) {
            "¡Deuda saldada con ${debt.counterpartyName}!"
        } else {
            "Abono registrado: ${debt.counterpartyName}"
        }
        val acctSuffix = if (accountNameUsed != null) " en $accountNameUsed" else ""
        notificationService.dispatch(
            userId = userId,
            type = NotificationType.RECURRING_EXECUTED,
            title = actionTitle,
            body = "Se registró ${debt.currency} ${appliedAmount.setScale(2, RoundingMode.HALF_UP)}$acctSuffix. " +
                "Pendiente: ${debt.currency} ${debt.remainingAmount.setScale(2, RoundingMode.HALF_UP)}.",
            referenceEntity = "PERSONAL_DEBT",
            referenceId = debt.id
        )

        val accountsById = accountRepository.findByUserIdOrderByStatusAscNameAsc(userId).associateBy { it.id }
        val payments = paymentRepository.findByDebtIdOrderByPaidAtDesc(requireNotNull(debt.id))
        return debt.toDto(payments, accountsById)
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
        accountsById: Map<Long?, com.finanza.account.entity.AccountEntity>
    ): PersonalDebtDto {
        val paid = MoneyUtils.normalizeMoney(originalAmount.subtract(remainingAmount).max(BigDecimal.ZERO))
        val pct = if (originalAmount > BigDecimal.ZERO) {
            paid.multiply(BigDecimal("100")).divide(originalAmount, 2, RoundingMode.HALF_UP)
                .coerceAtMost(BigDecimal("100.00"))
        } else {
            BigDecimal.ZERO
        }
        return PersonalDebtDto(
            id = requireNotNull(id),
            direction = direction,
            counterpartyName = counterpartyName,
            counterpartyPhone = counterpartyPhone,
            concept = concept,
            currency = currency,
            originalAmount = originalAmount,
            remainingAmount = remainingAmount,
            paidAmount = paid,
            progressPercentage = pct,
            dueDate = dueDate,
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
