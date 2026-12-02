package com.finanza.savings.service

import com.finanza.account.repository.AccountRepository
import com.finanza.account.service.AccountService
import com.finanza.common.audit.AuditService
import com.finanza.common.exception.BusinessRuleException
import com.finanza.common.exception.ResourceNotFoundException
import com.finanza.common.response.PageResponse
import com.finanza.common.util.MoneyUtils
import com.finanza.currency.service.ExchangeRateService
import com.finanza.notification.entity.NotificationType
import com.finanza.notification.service.NotificationService
import com.finanza.savings.dto.CreateSavingsGoalRequest
import com.finanza.savings.dto.SavingsContributionDto
import com.finanza.savings.dto.SavingsGoalDto
import com.finanza.savings.dto.SavingsMovementRequest
import com.finanza.savings.dto.UpdateSavingsGoalRequest
import com.finanza.savings.entity.SavingsContributionEntity
import com.finanza.savings.entity.SavingsGoalEntity
import com.finanza.savings.entity.SavingsGoalStatus
import com.finanza.savings.entity.SavingsMovementKind
import com.finanza.savings.repository.SavingsContributionRepository
import com.finanza.savings.repository.SavingsGoalRepository
import com.finanza.transaction.entity.TransactionEntity
import com.finanza.transaction.entity.TransactionStatus
import com.finanza.transaction.entity.TransactionTypeCode
import com.finanza.transaction.repository.TransactionRepository
import com.finanza.transaction.repository.TransactionTypeRepository
import com.finanza.user.repository.UserRepository
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.util.UUID

@Service
class SavingsGoalService(
    private val goalRepository: SavingsGoalRepository,
    private val contributionRepository: SavingsContributionRepository,
    private val accountRepository: AccountRepository,
    private val accountService: AccountService,
    private val transactionRepository: TransactionRepository,
    private val transactionTypeRepository: TransactionTypeRepository,
    private val userRepository: UserRepository,
    private val exchangeRateService: ExchangeRateService,
    private val notificationService: NotificationService,
    private val auditService: AuditService
) {

    @Transactional(readOnly = true)
    fun listGoals(userId: Long): List<SavingsGoalDto> {
        val accounts = accountRepository.findByUserIdOrderByStatusAscNameAsc(userId).associateBy { it.id }
        return goalRepository.findByUserIdOrderByStatusAscCreatedAtDesc(userId).map { goal ->
            goal.toDto(goal.linkedAccountId?.let { accounts[it]?.name })
        }
    }

    @Transactional(readOnly = true)
    fun getGoal(userId: Long, goalId: Long): SavingsGoalDto {
        val goal = goalRepository.findByIdAndUserId(goalId, userId)
            ?: throw ResourceNotFoundException("Objetivo de ahorro no encontrado")
        val accName = goal.linkedAccountId?.let { accountRepository.findByIdAndUserId(it, userId)?.name }
        return goal.toDto(accName)
    }

    @Transactional
    fun createGoal(userId: Long, request: CreateSavingsGoalRequest): SavingsGoalDto {
        val user = userRepository.findById(userId).orElseThrow {
            ResourceNotFoundException("Usuario no encontrado")
        }
        val linkedAccount = request.linkedAccountId?.let { accId ->
            accountRepository.findByIdAndUserId(accId, userId)
                ?: throw ResourceNotFoundException("La cuenta asociada no existe")
        }

        val currency = MoneyUtils.normalizeCurrency(
            request.currency ?: linkedAccount?.currency ?: user.defaultCurrency
        )
        val targetAmount = MoneyUtils.requirePositive(request.targetAmount, "targetAmount")
        val now = Instant.now()

        val saved = goalRepository.save(
            SavingsGoalEntity(
                userId = userId,
                linkedAccountId = linkedAccount?.id,
                name = request.name.trim(),
                targetAmount = targetAmount,
                currentAmount = MoneyUtils.ZERO,
                currency = currency,
                targetDate = request.targetDate,
                iconName = request.iconName.trim().ifBlank { "savings" },
                colorHex = request.colorHex.uppercase(),
                status = SavingsGoalStatus.ACTIVE,
                createdAt = now,
                updatedAt = now
            )
        )

        auditService.record(
            userId = userId,
            entityName = "SAVINGS_GOAL",
            entityId = requireNotNull(saved.id),
            action = "SAVINGS_GOAL_CREATED",
            newValues = mapOf("name" to saved.name, "targetAmount" to saved.targetAmount.toPlainString())
        )
        return saved.toDto(linkedAccount?.name)
    }

    @Transactional
    fun updateGoal(userId: Long, goalId: Long, request: UpdateSavingsGoalRequest): SavingsGoalDto {
        val goal = goalRepository.findByIdAndUserIdForUpdate(goalId, userId)
            ?: throw ResourceNotFoundException("Objetivo de ahorro no encontrado")
        val linkedAccount = request.linkedAccountId?.let { accId ->
            accountRepository.findByIdAndUserId(accId, userId)
                ?: throw ResourceNotFoundException("La cuenta asociada no existe")
        }

        goal.name = request.name.trim()
        goal.targetAmount = MoneyUtils.requirePositive(request.targetAmount, "targetAmount")
        goal.linkedAccountId = linkedAccount?.id
        goal.targetDate = request.targetDate
        goal.iconName = request.iconName.trim().ifBlank { goal.iconName }
        goal.colorHex = request.colorHex.uppercase()
        if (goal.currentAmount >= goal.targetAmount && goal.status == SavingsGoalStatus.ACTIVE) {
            goal.status = SavingsGoalStatus.COMPLETED
            goal.completedAt = Instant.now()
        }
        goal.updatedAt = Instant.now()

        val saved = goalRepository.save(goal)
        return saved.toDto(linkedAccount?.name)
    }

    /**
     * Aporte contable: descuenta saldo disponible de la cuenta origen y reserva en `savings_goals.current_amount`.
     * No computa como gasto global (`counts_in_income_expense = false`), evitando duplicar patrimonio.
     */
    @Transactional
    fun contribute(
        userId: Long,
        goalId: Long,
        request: SavingsMovementRequest,
        ipAddress: String?,
        userAgent: String?
    ): SavingsGoalDto {
        val goal = goalRepository.findByIdAndUserIdForUpdate(goalId, userId)
            ?: throw ResourceNotFoundException("Objetivo de ahorro no encontrado")
        if (goal.status == SavingsGoalStatus.CANCELLED) {
            throw BusinessRuleException("No puedes aportar a un objetivo cancelado")
        }

        val sourceAccountId = request.accountId ?: goal.linkedAccountId
            ?: throw BusinessRuleException("Debes indicar una cuenta de origen para el aporte")
        val amountInGoalCurrency = MoneyUtils.requirePositive(request.amount, "amount")

        val user = userRepository.findById(userId).orElseThrow()
        val accountMeta = accountRepository.findByIdAndUserId(sourceAccountId, userId)
            ?: throw ResourceNotFoundException("Cuenta de origen no encontrada")

        val accountToGoalRate = exchangeRateService.resolveRate(accountMeta.currency, goal.currency)
        val goalToAccountRate = exchangeRateService.resolveRate(goal.currency, accountMeta.currency)
        val debitAccountAmount = if (accountMeta.currency == goal.currency) {
            amountInGoalCurrency
        } else {
            MoneyUtils.convert(amountInGoalCurrency, goalToAccountRate)
        }
        val creditGoalAmount = if (accountMeta.currency == goal.currency) {
            amountInGoalCurrency
        } else {
            MoneyUtils.convert(debitAccountAmount, accountToGoalRate)
        }

        val updatedAccount = accountService.lockAndApplyBalanceDelta(
            userId = userId,
            accountId = sourceAccountId,
            deltaSigned = debitAccountAmount.negate()
        )

        val now = Instant.now()
        val txType = requireNotNull(transactionTypeRepository.findByCode(TransactionTypeCode.SAVINGS_CONTRIBUTION))
        val rateToBase = exchangeRateService.resolveRate(updatedAccount.currency, user.defaultCurrency)

        val tx = transactionRepository.save(
            TransactionEntity(
                userId = userId,
                accountId = requireNotNull(updatedAccount.id),
                categoryId = null,
                transactionTypeId = txType.id,
                referenceCode = UUID.randomUUID().toString(),
                amount = debitAccountAmount,
                currency = updatedAccount.currency,
                exchangeRateToBase = rateToBase,
                baseAmount = MoneyUtils.convert(debitAccountAmount, rateToBase),
                description = "Aporte a objetivo: ${goal.name}".take(200),
                notes = request.notes?.trim()?.ifBlank { null },
                transactionDate = now,
                status = TransactionStatus.CONFIRMED,
                createdBy = userId,
                createdAt = now,
                updatedAt = now
            )
        )

        contributionRepository.save(
            SavingsContributionEntity(
                savingsGoalId = goalId,
                accountId = requireNotNull(updatedAccount.id),
                transactionId = requireNotNull(tx.id),
                movementKind = SavingsMovementKind.CONTRIBUTION,
                amount = creditGoalAmount,
                notes = request.notes?.trim()?.ifBlank { null },
                contributedAt = now
            )
        )

        val prevPct = goal.progressPercent()
        goal.currentAmount = MoneyUtils.normalizeMoney(goal.currentAmount.add(creditGoalAmount))
        if (goal.currentAmount >= goal.targetAmount && goal.status == SavingsGoalStatus.ACTIVE) {
            goal.status = SavingsGoalStatus.COMPLETED
            goal.completedAt = now
            notificationService.dispatch(
                userId = userId,
                type = NotificationType.SAVINGS_COMPLETED,
                title = "¡Objetivo '${goal.name}' completado!",
                body = "Alcanzaste tu meta de ahorro de ${goal.currency} ${goal.targetAmount.toPlainString()}.",
                referenceEntity = "SAVINGS_GOAL",
                referenceId = goalId
            )
        } else {
            val newPct = goal.progressPercent()
            if (prevPct < BigDecimal("50") && newPct >= BigDecimal("50")) {
                notificationService.dispatch(
                    userId = userId,
                    type = NotificationType.SAVINGS_MILESTONE,
                    title = "50% logrado en '${goal.name}'",
                    body = "Ya llevas ahorrado ${goal.currency} ${goal.currentAmount.toPlainString()}.",
                    referenceEntity = "SAVINGS_GOAL",
                    referenceId = goalId
                )
            }
        }
        goal.updatedAt = now
        val savedGoal = goalRepository.save(goal)

        auditService.record(
            userId = userId,
            entityName = "SAVINGS_GOAL",
            entityId = goalId,
            action = "SAVINGS_CONTRIBUTION",
            newValues = mapOf(
                "accountId" to sourceAccountId,
                "amount" to creditGoalAmount.toPlainString(),
                "currentAmount" to savedGoal.currentAmount.toPlainString()
            ),
            ipAddress = ipAddress,
            userAgent = userAgent
        )

        return savedGoal.toDto(updatedAccount.name)
    }

    @Transactional
    fun withdraw(
        userId: Long,
        goalId: Long,
        request: SavingsMovementRequest,
        ipAddress: String?,
        userAgent: String?
    ): SavingsGoalDto {
        val goal = goalRepository.findByIdAndUserIdForUpdate(goalId, userId)
            ?: throw ResourceNotFoundException("Objetivo de ahorro no encontrado")

        val destAccountId = request.accountId ?: goal.linkedAccountId
            ?: throw BusinessRuleException("Debes indicar la cuenta de destino para retirar fondos")

        val withdrawAmount = MoneyUtils.requirePositive(request.amount, "amount")
        if (withdrawAmount > goal.currentAmount) {
            throw BusinessRuleException(
                "El monto a retirar supera el saldo reservado (${goal.currency} ${goal.currentAmount.toPlainString()})"
            )
        }

        val user = userRepository.findById(userId).orElseThrow()
        val accountMeta = accountRepository.findByIdAndUserId(destAccountId, userId)
            ?: throw ResourceNotFoundException("Cuenta de destino no encontrada")
        val goalToAccountRate = exchangeRateService.resolveRate(goal.currency, accountMeta.currency)
        val creditAccountAmount = MoneyUtils.convert(withdrawAmount, goalToAccountRate)

        val updatedAccount = accountService.lockAndApplyBalanceDelta(
            userId = userId,
            accountId = destAccountId,
            deltaSigned = creditAccountAmount
        )

        val now = Instant.now()
        val txType = requireNotNull(transactionTypeRepository.findByCode(TransactionTypeCode.SAVINGS_WITHDRAWAL))
        val rateToBase = exchangeRateService.resolveRate(updatedAccount.currency, user.defaultCurrency)

        val tx = transactionRepository.save(
            TransactionEntity(
                userId = userId,
                accountId = requireNotNull(updatedAccount.id),
                categoryId = null,
                transactionTypeId = txType.id,
                referenceCode = UUID.randomUUID().toString(),
                amount = creditAccountAmount,
                currency = updatedAccount.currency,
                exchangeRateToBase = rateToBase,
                baseAmount = MoneyUtils.convert(creditAccountAmount, rateToBase),
                description = "Retiro de objetivo: ${goal.name}".take(200),
                notes = request.notes?.trim()?.ifBlank { null },
                transactionDate = now,
                status = TransactionStatus.CONFIRMED,
                createdBy = userId,
                createdAt = now,
                updatedAt = now
            )
        )

        contributionRepository.save(
            SavingsContributionEntity(
                savingsGoalId = goalId,
                accountId = requireNotNull(updatedAccount.id),
                transactionId = requireNotNull(tx.id),
                movementKind = SavingsMovementKind.WITHDRAWAL,
                amount = withdrawAmount,
                notes = request.notes?.trim()?.ifBlank { null },
                contributedAt = now
            )
        )

        goal.currentAmount = MoneyUtils.normalizeMoney(goal.currentAmount.subtract(withdrawAmount))
        if (goal.status == SavingsGoalStatus.COMPLETED && goal.currentAmount < goal.targetAmount) {
            goal.status = SavingsGoalStatus.ACTIVE
            goal.completedAt = null
        }
        goal.updatedAt = now
        val savedGoal = goalRepository.save(goal)

        auditService.record(
            userId = userId,
            entityName = "SAVINGS_GOAL",
            entityId = goalId,
            action = "SAVINGS_WITHDRAWAL",
            newValues = mapOf("accountId" to destAccountId, "amount" to withdrawAmount.toPlainString()),
            ipAddress = ipAddress,
            userAgent = userAgent
        )

        return savedGoal.toDto(updatedAccount.name)
    }

    @Transactional
    fun markCompleted(userId: Long, goalId: Long): SavingsGoalDto {
        val goal = goalRepository.findByIdAndUserIdForUpdate(goalId, userId)
            ?: throw ResourceNotFoundException("Objetivo de ahorro no encontrado")
        goal.status = SavingsGoalStatus.COMPLETED
        goal.completedAt = Instant.now()
        goal.updatedAt = Instant.now()
        val saved = goalRepository.save(goal)
        val accName = saved.linkedAccountId?.let { accountRepository.findByIdAndUserId(it, userId)?.name }
        return saved.toDto(accName)
    }

    @Transactional(readOnly = true)
    fun listContributions(userId: Long, goalId: Long, page: Int, size: Int): PageResponse<SavingsContributionDto> {
        goalRepository.findByIdAndUserId(goalId, userId)
            ?: throw ResourceNotFoundException("Objetivo de ahorro no encontrado")
        val accounts = accountRepository.findByUserIdOrderByStatusAscNameAsc(userId).associateBy { it.id }
        val pageData = contributionRepository.findBySavingsGoalIdOrderByContributedAtDesc(
            goalId,
            PageRequest.of(page.coerceAtLeast(0), size.coerceIn(1, 100))
        )
        return PageResponse.from(pageData) { c ->
            SavingsContributionDto(
                id = requireNotNull(c.id),
                savingsGoalId = c.savingsGoalId,
                accountId = c.accountId,
                accountName = accounts[c.accountId]?.name ?: "Cuenta",
                transactionId = c.transactionId,
                movementKind = c.movementKind,
                amount = c.amount,
                notes = c.notes,
                contributedAt = c.contributedAt
            )
        }
    }

    private fun SavingsGoalEntity.progressPercent(): BigDecimal {
        if (targetAmount <= BigDecimal.ZERO) return BigDecimal.ZERO
        return currentAmount.multiply(BigDecimal("100"))
            .divide(targetAmount, 2, RoundingMode.HALF_UP)
            .min(BigDecimal("100.00"))
    }

    private fun SavingsGoalEntity.toDto(linkedAccountName: String?): SavingsGoalDto = SavingsGoalDto(
        id = requireNotNull(id),
        name = name,
        linkedAccountId = linkedAccountId,
        linkedAccountName = linkedAccountName,
        targetAmount = targetAmount,
        currentAmount = currentAmount,
        remainingAmount = MoneyUtils.normalizeMoney(targetAmount.subtract(currentAmount).max(BigDecimal.ZERO)),
        progressPercentage = progressPercent(),
        currency = currency,
        targetDate = targetDate,
        iconName = iconName,
        colorHex = colorHex,
        status = status,
        completedAt = completedAt,
        createdAt = createdAt
    )
}
