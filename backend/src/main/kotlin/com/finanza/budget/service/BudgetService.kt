package com.finanza.budget.service

import com.finanza.budget.dto.BudgetAlertLevel
import com.finanza.budget.dto.BudgetDto
import com.finanza.budget.dto.CreateBudgetRequest
import com.finanza.budget.dto.UpdateBudgetRequest
import com.finanza.budget.entity.BudgetAlertLogEntity
import com.finanza.budget.entity.BudgetEntity
import com.finanza.budget.entity.BudgetStatus
import com.finanza.budget.repository.BudgetAlertLogRepository
import com.finanza.budget.repository.BudgetRepository
import com.finanza.category.entity.FlowType
import com.finanza.category.repository.CategoryRepository
import com.finanza.category.service.CategoryService
import com.finanza.common.audit.AuditService
import com.finanza.common.exception.BusinessRuleException
import com.finanza.common.exception.ResourceNotFoundException
import com.finanza.common.util.MoneyUtils
import com.finanza.notification.entity.NotificationType
import com.finanza.notification.service.NotificationService
import com.finanza.transaction.entity.TransactionStatus
import com.finanza.transaction.entity.TransactionTypeCode
import com.finanza.transaction.repository.TransactionRepository
import com.finanza.transaction.repository.TransactionTypeRepository
import com.finanza.user.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Service
class BudgetService(
    private val budgetRepository: BudgetRepository,
    private val budgetAlertLogRepository: BudgetAlertLogRepository,
    private val transactionRepository: TransactionRepository,
    private val transactionTypeRepository: TransactionTypeRepository,
    private val categoryRepository: CategoryRepository,
    private val categoryService: CategoryService,
    private val userRepository: UserRepository,
    private val notificationService: NotificationService,
    private val auditService: AuditService
) {

    @Transactional(readOnly = true)
    fun listActiveBudgets(userId: Long): List<BudgetDto> {
        val zone = resolveUserZone(userId)
        val expenseTypeId = expenseTypeId()
        return budgetRepository.findByUserIdAndStatusOrderByStartDateDesc(userId, BudgetStatus.ACTIVE)
            .map { buildDto(it, expenseTypeId, zone) }
    }

    @Transactional(readOnly = true)
    fun listBudgetHistory(userId: Long): List<BudgetDto> {
        val zone = resolveUserZone(userId)
        val expenseTypeId = expenseTypeId()
        return budgetRepository.findByUserIdOrderByStartDateDesc(userId)
            .map { buildDto(it, expenseTypeId, zone) }
    }

    @Transactional(readOnly = true)
    fun getBudget(userId: Long, budgetId: Long): BudgetDto {
        val budget = budgetRepository.findByIdAndUserId(budgetId, userId)
            ?: throw ResourceNotFoundException("Presupuesto no encontrado")
        return buildDto(budget, expenseTypeId(), resolveUserZone(userId))
    }

    @Transactional
    fun createBudget(userId: Long, request: CreateBudgetRequest): BudgetDto {
        validateDates(request.startDate, request.endDate)
        if (request.categoryId != null) {
            categoryService.requireAccessibleForFlow(userId, request.categoryId, FlowType.EXPENSE)
        }

        val user = userRepository.findById(userId).orElseThrow {
            ResourceNotFoundException("Usuario no encontrado")
        }
        val currency = MoneyUtils.normalizeCurrency(request.currency ?: user.defaultCurrency)
        val amount = MoneyUtils.requirePositive(request.budgetedAmount, "budgetedAmount")
        val now = Instant.now()

        val saved = budgetRepository.save(
            BudgetEntity(
                userId = userId,
                categoryId = request.categoryId,
                name = request.name.trim(),
                periodType = request.periodType,
                budgetedAmount = amount,
                currency = currency,
                startDate = request.startDate,
                endDate = request.endDate,
                status = BudgetStatus.ACTIVE,
                createdAt = now,
                updatedAt = now
            )
        )

        val zone = ZoneId.of(user.timezone)
        val dto = buildDto(saved, expenseTypeId(), zone)
        triggerAlertsIfNeeded(saved, dto.spentAmount, dto.percentageUsed)

        auditService.record(
            userId = userId,
            entityName = "BUDGET",
            entityId = requireNotNull(saved.id),
            action = "BUDGET_CREATED",
            newValues = mapOf("name" to saved.name, "amount" to saved.budgetedAmount.toPlainString())
        )
        return dto
    }

    @Transactional
    fun updateBudget(userId: Long, budgetId: Long, request: UpdateBudgetRequest): BudgetDto {
        validateDates(request.startDate, request.endDate)
        val budget = budgetRepository.findByIdAndUserId(budgetId, userId)
            ?: throw ResourceNotFoundException("Presupuesto no encontrado")

        if (request.categoryId != null) {
            categoryService.requireAccessibleForFlow(userId, request.categoryId, FlowType.EXPENSE)
        }

        budget.name = request.name.trim()
        budget.categoryId = request.categoryId
        budget.periodType = request.periodType
        budget.budgetedAmount = MoneyUtils.requirePositive(request.budgetedAmount, "budgetedAmount")
        budget.startDate = request.startDate
        budget.endDate = request.endDate
        budget.updatedAt = Instant.now()

        val saved = budgetRepository.save(budget)
        val dto = buildDto(saved, expenseTypeId(), resolveUserZone(userId))
        triggerAlertsIfNeeded(saved, dto.spentAmount, dto.percentageUsed)

        auditService.record(
            userId = userId,
            entityName = "BUDGET",
            entityId = budgetId,
            action = "BUDGET_UPDATED",
            newValues = mapOf("name" to saved.name, "amount" to saved.budgetedAmount.toPlainString())
        )
        return dto
    }

    @Transactional
    fun archiveBudget(userId: Long, budgetId: Long) {
        val budget = budgetRepository.findByIdAndUserId(budgetId, userId)
            ?: throw ResourceNotFoundException("Presupuesto no encontrado")
        budget.status = BudgetStatus.ARCHIVED
        budget.updatedAt = Instant.now()
        budgetRepository.save(budget)
        auditService.record(
            userId = userId,
            entityName = "BUDGET",
            entityId = budgetId,
            action = "BUDGET_ARCHIVED"
        )
    }

    /**
     * Evalúa presupuestos activos afectados tras confirmar o editar un gasto, emitiendo alertas únicas por umbral.
     */
    @Transactional
    fun evaluateBudgetsAfterExpense(userId: Long, categoryId: Long?, expenseInstant: Instant) {
        val zone = resolveUserZone(userId)
        val expenseDate = expenseInstant.atZone(zone).toLocalDate()
        val budgets = budgetRepository.findMatchingActiveBudgets(
            userId = userId,
            status = BudgetStatus.ACTIVE,
            date = expenseDate,
            categoryId = categoryId
        )
        if (budgets.isEmpty()) return

        val expTypeId = expenseTypeId()
        for (budget in budgets) {
            val dto = buildDto(budget, expTypeId, zone)
            triggerAlertsIfNeeded(budget, dto.spentAmount, dto.percentageUsed)
        }
    }

    private fun triggerAlertsIfNeeded(budget: BudgetEntity, spent: BigDecimal, pct: BigDecimal) {
        if (budget.status != BudgetStatus.ACTIVE) return
        val budgetId = requireNotNull(budget.id)

        val thresholds = listOf(
            50 to NotificationType.BUDGET_50,
            80 to NotificationType.BUDGET_80,
            100 to NotificationType.BUDGET_100
        )
        for ((threshold, notifType) in thresholds) {
            if (pct >= BigDecimal(threshold) && !budgetAlertLogRepository.existsByBudgetIdAndThresholdPercent(budgetId, threshold)) {
                budgetAlertLogRepository.save(BudgetAlertLogEntity(budgetId = budgetId, thresholdPercent = threshold))
                notificationService.dispatch(
                    userId = budget.userId,
                    type = notifType,
                    title = "Presupuesto '${budget.name}' al $threshold%",
                    body = "Has utilizado ${budget.currency} ${spent.toPlainString()} de ${budget.currency} ${budget.budgetedAmount.toPlainString()} (${pct.setScale(1, RoundingMode.HALF_UP)}%).",
                    referenceEntity = "BUDGET",
                    referenceId = budgetId
                )
            }
        }

        if (spent > budget.budgetedAmount && !budgetAlertLogRepository.existsByBudgetIdAndThresholdPercent(budgetId, 101)) {
            budgetAlertLogRepository.save(BudgetAlertLogEntity(budgetId = budgetId, thresholdPercent = 101))
            val exceeded = spent.subtract(budget.budgetedAmount).setScale(2, RoundingMode.HALF_UP)
            notificationService.dispatch(
                userId = budget.userId,
                type = NotificationType.BUDGET_EXCEEDED,
                title = "Presupuesto '${budget.name}' excedido",
                body = "Superaste tu presupuesto por ${budget.currency} ${exceeded.toPlainString()}.",
                referenceEntity = "BUDGET",
                referenceId = budgetId
            )
        }
    }

    private fun buildDto(budget: BudgetEntity, expenseTypeId: Short, zone: ZoneId): BudgetDto {
        val startInstant = budget.startDate.atStartOfDay(zone).toInstant()
        val endExclusive = budget.endDate.plusDays(1).atStartOfDay(zone).toInstant()

        val spent = MoneyUtils.normalizeMoney(
            transactionRepository.sumExpenseAmountForBudget(
                userId = budget.userId,
                expenseTypeId = expenseTypeId,
                status = TransactionStatus.CONFIRMED,
                categoryId = budget.categoryId,
                currency = budget.currency,
                startDate = startInstant,
                endExclusive = endExclusive
            )
        )

        val remaining = MoneyUtils.normalizeMoney(budget.budgetedAmount.subtract(spent))
        val percentage = if (budget.budgetedAmount > BigDecimal.ZERO) {
            spent.multiply(BigDecimal("100"))
                .divide(budget.budgetedAmount, 2, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ZERO
        }

        val alertLevel = when {
            spent > budget.budgetedAmount -> BudgetAlertLevel.EXCEEDED
            percentage >= BigDecimal("100") -> BudgetAlertLevel.LIMIT_100
            percentage >= BigDecimal("80") -> BudgetAlertLevel.WARNING_80
            percentage >= BigDecimal("50") -> BudgetAlertLevel.WARNING_50
            else -> BudgetAlertLevel.NONE
        }

        val catName = budget.categoryId?.let { id -> categoryRepository.findById(id).orElse(null)?.name }

        return BudgetDto(
            id = requireNotNull(budget.id),
            name = budget.name,
            categoryId = budget.categoryId,
            categoryName = catName,
            periodType = budget.periodType,
            budgetedAmount = budget.budgetedAmount,
            spentAmount = spent,
            remainingAmount = remaining,
            percentageUsed = percentage,
            alertLevel = alertLevel,
            currency = budget.currency,
            startDate = budget.startDate,
            endDate = budget.endDate,
            status = budget.status,
            createdAt = budget.createdAt
        )
    }

    private fun validateDates(start: LocalDate, end: LocalDate) {
        if (end.isBefore(start)) {
            throw BusinessRuleException(
                "La fecha de finalización no puede ser anterior a la fecha de inicio",
                fieldErrors = mapOf("endDate" to "Debe ser mayor o igual a startDate")
            )
        }
    }

    private fun resolveUserZone(userId: Long): ZoneId {
        val tz = userRepository.findById(userId).orElse(null)?.timezone ?: "America/Lima"
        return runCatching { ZoneId.of(tz) }.getOrElse { ZoneId.of("America/Lima") }
    }

    private fun expenseTypeId(): Short =
        requireNotNull(transactionTypeRepository.findByCode(TransactionTypeCode.EXPENSE)).id
}
