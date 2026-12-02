package com.finanza.recurring.service

import com.finanza.account.entity.AccountStatus
import com.finanza.account.repository.AccountRepository
import com.finanza.category.entity.FlowType
import com.finanza.category.repository.CategoryRepository
import com.finanza.category.service.CategoryService
import com.finanza.common.audit.AuditService
import com.finanza.common.exception.BusinessRuleException
import com.finanza.common.exception.ResourceNotFoundException
import com.finanza.common.util.MoneyUtils
import com.finanza.notification.entity.NotificationType
import com.finanza.notification.service.NotificationService
import com.finanza.recurring.dto.CreateRecurringRequest
import com.finanza.recurring.dto.ExecuteRecurringRequest
import com.finanza.recurring.dto.RecurringExecutionDto
import com.finanza.recurring.dto.RecurringTransactionDto
import com.finanza.recurring.dto.UpdateRecurringRequest
import com.finanza.recurring.entity.RecurringExecutionEntity
import com.finanza.recurring.entity.RecurringExecutionStatus
import com.finanza.recurring.entity.RecurringFrequency
import com.finanza.recurring.entity.RecurringTransactionEntity
import com.finanza.recurring.repository.RecurringExecutionRepository
import com.finanza.recurring.repository.RecurringTransactionRepository
import com.finanza.transaction.dto.CreateTransactionRequest
import com.finanza.transaction.dto.EntryKind
import com.finanza.transaction.entity.TransactionTypeCode
import com.finanza.transaction.repository.TransactionTypeRepository
import com.finanza.transaction.service.TransactionService
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset

@Service
class RecurringTransactionService(
    private val recurringRepository: RecurringTransactionRepository,
    private val executionRepository: RecurringExecutionRepository,
    private val accountRepository: AccountRepository,
    private val categoryRepository: CategoryRepository,
    private val categoryService: CategoryService,
    private val transactionTypeRepository: TransactionTypeRepository,
    private val transactionService: TransactionService,
    private val notificationService: NotificationService,
    private val auditService: AuditService
) {

    @Transactional(readOnly = true)
    fun listRecurring(userId: Long): List<RecurringTransactionDto> {
        val accounts = accountRepository.findByUserIdOrderByStatusAscNameAsc(userId).associateBy { it.id }
        val categories = categoryRepository.findAvailableForUser(userId, null, onlyActive = false).associateBy { it.id }
        val types = transactionTypeRepository.findAll().associateBy { it.id }
        val items = recurringRepository.findByUserIdOrderByActiveDescNextExecutionDateAsc(userId)
        val onceInactiveIds = items.filter { it.frequency == RecurringFrequency.ONCE && !it.active }.mapNotNull { it.id }
        val executedOnceIds = if (onceInactiveIds.isNotEmpty()) {
            executionRepository.findRecurringIdsByStatus(onceInactiveIds, RecurringExecutionStatus.SUCCESS)
        } else {
            emptySet()
        }
        return items.map { rec ->
            rec.toDto(
                kind = if (types[rec.transactionTypeId]?.code == TransactionTypeCode.INCOME) EntryKind.INCOME else EntryKind.EXPENSE,
                accountName = accounts[rec.accountId]?.name ?: "Cuenta",
                categoryName = categories[rec.categoryId]?.name ?: "Categoría",
                completed = rec.frequency == RecurringFrequency.ONCE && !rec.active && rec.id in executedOnceIds
            )
        }
    }

    @Transactional(readOnly = true)
    fun getRecurringDetail(userId: Long, id: Long): RecurringTransactionDto {
        val rec = recurringRepository.findByIdAndUserId(id, userId)
            ?: throw ResourceNotFoundException("Operación recurrente no encontrada")
        val account = accountRepository.findByIdAndUserId(rec.accountId, userId)
        val category = categoryRepository.findById(rec.categoryId).orElse(null)
        val type = transactionTypeRepository.findById(rec.transactionTypeId).orElse(null)
        val executions = executionRepository.findByRecurringTransactionIdOrderByScheduledDateDesc(id).map {
            RecurringExecutionDto(
                id = requireNotNull(it.id),
                scheduledDate = it.scheduledDate,
                transactionId = it.transactionId,
                executionStatus = it.executionStatus,
                errorMessage = it.errorMessage,
                executedAt = it.executedAt
            )
        }
        val completed = rec.frequency == RecurringFrequency.ONCE &&
            !rec.active &&
            executions.any { it.executionStatus == RecurringExecutionStatus.SUCCESS }
        return rec.toDto(
            kind = if (type?.code == TransactionTypeCode.INCOME) EntryKind.INCOME else EntryKind.EXPENSE,
            accountName = account?.name ?: "Cuenta",
            categoryName = category?.name ?: "Categoría",
            completed = completed,
            executions = executions
        )
    }

    @Transactional
    fun createRecurring(userId: Long, request: CreateRecurringRequest): RecurringTransactionDto {
        if (request.endDate != null && request.endDate.isBefore(request.startDate)) {
            throw BusinessRuleException("La fecha de fin no puede ser anterior a la fecha de inicio")
        }
        val account = accountRepository.findByIdAndUserId(request.accountId, userId)
            ?: throw ResourceNotFoundException("Cuenta asociada no encontrada")
        if (account.status != AccountStatus.ACTIVE) {
            throw BusinessRuleException("La cuenta '${account.name}' está desactivada")
        }

        val flowType = if (request.kind == EntryKind.INCOME) FlowType.INCOME else FlowType.EXPENSE
        val category = categoryService.requireAccessibleForFlow(userId, request.categoryId, flowType)
        val typeCode = if (request.kind == EntryKind.INCOME) TransactionTypeCode.INCOME else TransactionTypeCode.EXPENSE
        val txType = requireNotNull(transactionTypeRepository.findByCode(typeCode))

        val scheduleConfig = validateAndNormalizeSchedule(
            frequency = request.frequency,
            amount = request.amount,
            secondAmount = request.secondAmount,
            firstDayOfMonth = request.firstDayOfMonth,
            firstMonthOfYear = request.firstMonthOfYear,
            secondDayOfMonth = request.secondDayOfMonth,
            secondMonthOfYear = request.secondMonthOfYear,
            endOfMonth = request.endOfMonth,
            firstSplitPercentage = request.firstSplitPercentage,
            referenceDate = request.startDate
        )

        val now = Instant.now()
        val saved = recurringRepository.save(
            RecurringTransactionEntity(
                userId = userId,
                accountId = requireNotNull(account.id),
                categoryId = requireNotNull(category.id),
                transactionTypeId = txType.id,
                paymentMethodId = request.paymentMethodId,
                title = request.title.trim(),
                description = request.description?.trim()?.ifBlank { null },
                amount = scheduleConfig.firstAmount,
                secondAmount = scheduleConfig.secondAmount,
                currency = account.currency,
                frequency = request.frequency,
                intervalValue = request.intervalValue,
                firstDayOfMonth = scheduleConfig.firstDayOfMonth,
                firstMonthOfYear = scheduleConfig.firstMonthOfYear,
                secondDayOfMonth = scheduleConfig.secondDayOfMonth,
                secondMonthOfYear = scheduleConfig.secondMonthOfYear,
                endOfMonth = scheduleConfig.endOfMonth,
                firstSplitPercentage = scheduleConfig.firstSplitPercentage,
                startDate = request.startDate,
                endDate = request.endDate,
                nextExecutionDate = scheduleConfig.initialNextDate,
                active = true,
                createdAt = now,
                updatedAt = now
            )
        )

        auditService.record(
            userId = userId,
            entityName = "RECURRING_TRANSACTION",
            entityId = requireNotNull(saved.id),
            action = "RECURRING_CREATED",
            newValues = mapOf(
                "title" to saved.title,
                "frequency" to saved.frequency.name,
                "firstAmount" to saved.amount.toPlainString(),
                "secondAmount" to (saved.secondAmount?.toPlainString() ?: "")
            )
        )

        return saved.toDto(request.kind, account.name, category.name)
    }

    @Transactional
    fun updateRecurring(userId: Long, id: Long, request: UpdateRecurringRequest): RecurringTransactionDto {
        val rec = recurringRepository.findByIdAndUserId(id, userId)
            ?: throw ResourceNotFoundException("Operación recurrente no encontrada")
        if (rec.frequency == RecurringFrequency.ONCE && !rec.active &&
            executionRepository.existsByRecurringTransactionIdAndExecutionStatus(id, RecurringExecutionStatus.SUCCESS)
        ) {
            throw BusinessRuleException("Esta operación de una sola vez ya fue ejecutada y no puede modificarse")
        }
        val effectiveStartDate = request.startDate ?: rec.startDate
        if (request.endDate != null && request.endDate.isBefore(effectiveStartDate)) {
            throw BusinessRuleException("La fecha de fin no puede ser anterior a la fecha de inicio")
        }
        val account = accountRepository.findByIdAndUserId(request.accountId, userId)
            ?: throw ResourceNotFoundException("Cuenta asociada no encontrada")
        val type = transactionTypeRepository.findById(rec.transactionTypeId).orElseThrow()
        val expectedFlow = if (type.code == TransactionTypeCode.INCOME) FlowType.INCOME else FlowType.EXPENSE
        val category = categoryService.requireAccessibleForFlow(userId, request.categoryId, expectedFlow)

        val today = LocalDate.now(ZoneId.of("America/Lima"))
        val referenceDate = when {
            request.frequency == RecurringFrequency.ONCE -> effectiveStartDate
            request.startDate != null && request.startDate != rec.startDate -> request.startDate
            rec.nextExecutionDate.isBefore(today) -> today
            else -> rec.nextExecutionDate
        }
        val scheduleChanged = rec.frequency != request.frequency ||
            rec.firstDayOfMonth != request.firstDayOfMonth ||
            rec.firstMonthOfYear != request.firstMonthOfYear ||
            rec.secondDayOfMonth != request.secondDayOfMonth ||
            rec.secondMonthOfYear != request.secondMonthOfYear ||
            rec.endOfMonth != request.endOfMonth ||
            (request.startDate != null && request.startDate != rec.startDate)

        val scheduleConfig = validateAndNormalizeSchedule(
            frequency = request.frequency,
            amount = request.amount,
            secondAmount = request.secondAmount,
            firstDayOfMonth = request.firstDayOfMonth,
            firstMonthOfYear = request.firstMonthOfYear,
            secondDayOfMonth = request.secondDayOfMonth,
            secondMonthOfYear = request.secondMonthOfYear,
            endOfMonth = request.endOfMonth,
            firstSplitPercentage = request.firstSplitPercentage,
            referenceDate = referenceDate
        )

        rec.accountId = requireNotNull(account.id)
        rec.categoryId = requireNotNull(category.id)
        rec.paymentMethodId = request.paymentMethodId
        rec.title = request.title.trim()
        rec.description = request.description?.trim()?.ifBlank { null }
        rec.amount = scheduleConfig.firstAmount
        rec.secondAmount = scheduleConfig.secondAmount
        rec.currency = account.currency
        rec.frequency = request.frequency
        rec.intervalValue = request.intervalValue
        rec.firstDayOfMonth = scheduleConfig.firstDayOfMonth
        rec.firstMonthOfYear = scheduleConfig.firstMonthOfYear
        rec.secondDayOfMonth = scheduleConfig.secondDayOfMonth
        rec.secondMonthOfYear = scheduleConfig.secondMonthOfYear
        rec.endOfMonth = scheduleConfig.endOfMonth
        rec.firstSplitPercentage = scheduleConfig.firstSplitPercentage
        if (request.startDate != null) {
            rec.startDate = request.startDate
        }
        if (scheduleChanged) {
            rec.nextExecutionDate = scheduleConfig.initialNextDate
        }
        rec.endDate = request.endDate
        rec.updatedAt = Instant.now()

        val saved = recurringRepository.save(rec)
        return saved.toDto(
            kind = if (type.code == TransactionTypeCode.INCOME) EntryKind.INCOME else EntryKind.EXPENSE,
            accountName = account.name,
            categoryName = category.name
        )
    }

    @Transactional
    fun setActiveState(userId: Long, id: Long, active: Boolean): RecurringTransactionDto {
        val rec = recurringRepository.findByIdAndUserId(id, userId)
            ?: throw ResourceNotFoundException("Operación recurrente no encontrada")
        if (active && rec.frequency == RecurringFrequency.ONCE &&
            executionRepository.existsByRecurringTransactionIdAndExecutionStatus(id, RecurringExecutionStatus.SUCCESS)
        ) {
            throw BusinessRuleException("Esta operación de una sola vez ya fue ejecutada")
        }
        rec.active = active
        rec.updatedAt = Instant.now()
        recurringRepository.save(rec)
        return getRecurringDetail(userId, id)
    }

    @Transactional
    fun executeNow(
        userId: Long,
        id: Long,
        override: ExecuteRecurringRequest? = null
    ): RecurringTransactionDto {
        val rec = recurringRepository.findByIdAndUserId(id, userId)
            ?: throw ResourceNotFoundException("Operación recurrente no encontrada")
        if (!rec.active) {
            throw BusinessRuleException("La programación recurrente se encuentra pausada o desactivada")
        }
        val targetDate = rec.nextExecutionDate
        if (executionRepository.existsByRecurringTransactionIdAndScheduledDate(id, targetDate)) {
            throw BusinessRuleException("La ejecución programada para $targetDate ya fue registrada")
        }

        val targetAccountId = override?.accountId ?: rec.accountId
        val targetAccount = accountRepository.findByIdAndUserId(targetAccountId, userId)
            ?: throw ResourceNotFoundException("Cuenta de pago no encontrada")
        if (targetAccount.status != AccountStatus.ACTIVE) {
            throw BusinessRuleException("La cuenta '${targetAccount.name}' está desactivada")
        }

        val effectiveAmount = override?.amount?.let { raw ->
            MoneyUtils.requirePositive(raw)
        } ?: resolveAmountForDate(rec, targetDate)

        val effectivePaymentMethodId = override?.paymentMethodId ?: rec.paymentMethodId
        val type = transactionTypeRepository.findById(rec.transactionTypeId).orElseThrow()
        val kind = if (type.code == TransactionTypeCode.INCOME) EntryKind.INCOME else EntryKind.EXPENSE

        val slotLabel = resolveSlotLabel(rec, targetDate)
        val baseDesc = rec.description ?: rec.title
        val txDescription = if (slotLabel != null) "$baseDesc ($slotLabel)" else baseDesc
        val txNotes = override?.notes?.trim()?.ifBlank { null }
            ?: ("Pago registrado desde programación: ${rec.title}" + if (slotLabel != null) " ($slotLabel)" else "")

        val createdTx = transactionService.createIncomeOrExpense(
            userId = userId,
            request = CreateTransactionRequest(
                kind = kind,
                accountId = targetAccountId,
                categoryId = rec.categoryId,
                paymentMethodId = effectivePaymentMethodId,
                amount = effectiveAmount,
                description = txDescription,
                notes = txNotes,
                transactionDate = Instant.now()
            ),
            ipAddress = null,
            userAgent = "AKAFYN-MANUAL-EXEC"
        )

        try {
            executionRepository.saveAndFlush(
                RecurringExecutionEntity(
                    recurringTransactionId = id,
                    scheduledDate = targetDate,
                    transactionId = createdTx.id,
                    executionStatus = RecurringExecutionStatus.SUCCESS
                )
            )
        } catch (_: DataIntegrityViolationException) {
            throw BusinessRuleException("La ejecución programada para $targetDate ya fue registrada")
        }

        advanceSchedule(rec, targetDate)

        notificationService.dispatch(
            userId = userId,
            type = NotificationType.RECURRING_EXECUTED,
            title = if (kind == EntryKind.EXPENSE) "Pago registrado: ${rec.title}" else "Ingreso registrado: ${rec.title}",
            body = "Se registró ${targetAccount.currency} ${effectiveAmount.toPlainString()} desde ${targetAccount.name}" +
                (if (slotLabel != null) " ($slotLabel)." else "."),
            referenceEntity = "TRANSACTION",
            referenceId = createdTx.id
        )

        return getRecurringDetail(userId, id)
    }

    /**
     * Ejecuta una fecha programada específica evitando doble registro mediante `uk_recurring_exec_unique_slot`.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun executeSingleSlot(recurringId: Long, scheduledDate: LocalDate): Boolean {
        val rec = recurringRepository.findById(recurringId).orElse(null) ?: return false
        if (!rec.active) return false
        if (executionRepository.existsByRecurringTransactionIdAndScheduledDate(recurringId, scheduledDate)) {
            return false
        }

        val type = transactionTypeRepository.findById(rec.transactionTypeId).orElseThrow()
        val kind = if (type.code == TransactionTypeCode.INCOME) EntryKind.INCOME else EntryKind.EXPENSE

        val execution = try {
            executionRepository.saveAndFlush(
                RecurringExecutionEntity(
                    recurringTransactionId = recurringId,
                    scheduledDate = scheduledDate,
                    executionStatus = RecurringExecutionStatus.SUCCESS
                )
            )
        } catch (_: DataIntegrityViolationException) {
            // Otro hilo/proceso ya reclamó este slot `(recurringId, scheduledDate)`.
            return false
        }

        return try {
            val slotAmount = resolveAmountForDate(rec, scheduledDate)
            val slotLabel = resolveSlotLabel(rec, scheduledDate)
            val baseDesc = rec.description ?: rec.title
            val txDescription = if (slotLabel != null) "$baseDesc ($slotLabel)" else baseDesc

            val createdTx = transactionService.createIncomeOrExpense(
                userId = rec.userId,
                request = CreateTransactionRequest(
                    kind = kind,
                    accountId = rec.accountId,
                    categoryId = rec.categoryId,
                    paymentMethodId = rec.paymentMethodId,
                    amount = slotAmount,
                    description = txDescription,
                    notes = "Generado automáticamente por programación recurrente: ${rec.title}" +
                        if (slotLabel != null) " ($slotLabel)" else "",
                    transactionDate = scheduledDate.atTime(12, 0).toInstant(ZoneOffset.UTC)
                ),
                ipAddress = null,
                userAgent = "FINANZA-SCHEDULER"
            )

            execution.transactionId = createdTx.id
            execution.executionStatus = RecurringExecutionStatus.SUCCESS
            executionRepository.save(execution)

            advanceSchedule(rec, scheduledDate)

            notificationService.dispatch(
                userId = rec.userId,
                type = NotificationType.RECURRING_EXECUTED,
                title = "Movimiento recurrente registrado: ${rec.title}",
                body = "Se registró ${rec.currency} ${slotAmount.toPlainString()} para la fecha $scheduledDate" +
                    (if (slotLabel != null) " ($slotLabel)." else "."),
                referenceEntity = "TRANSACTION",
                referenceId = createdTx.id
            )
            true
        } catch (ex: Exception) {
            execution.executionStatus = RecurringExecutionStatus.FAILED
            execution.errorMessage = ex.message?.take(500)
            executionRepository.save(execution)

            advanceSchedule(rec, scheduledDate)

            notificationService.dispatch(
                userId = rec.userId,
                type = NotificationType.RECURRING_FAILED,
                title = "Error en cargo recurrente: ${rec.title}",
                body = ex.message ?: "No se pudo ejecutar la operación recurrente del $scheduledDate.",
                referenceEntity = "RECURRING_TRANSACTION",
                referenceId = recurringId
            )
            false
        }
    }

    private fun advanceSchedule(rec: RecurringTransactionEntity, executedDate: LocalDate) {
        if (rec.frequency == RecurringFrequency.ONCE) {
            rec.active = false
            rec.updatedAt = Instant.now()
            recurringRepository.save(rec)
            return
        }
        val nextDate = calculateNextDate(executedDate, rec)
        rec.nextExecutionDate = nextDate
        if (rec.endDate != null && nextDate.isAfter(rec.endDate)) {
            rec.active = false
        }
        rec.updatedAt = Instant.now()
        recurringRepository.save(rec)
    }

    fun calculateNextDate(from: LocalDate, frequency: RecurringFrequency, interval: Int): LocalDate =
        when (frequency) {
            RecurringFrequency.ONCE -> from
            RecurringFrequency.DAILY -> from.plusDays(interval.toLong())
            RecurringFrequency.WEEKLY -> from.plusWeeks(interval.toLong())
            RecurringFrequency.BIWEEKLY -> from.plusDays(15L * interval.toLong())
            RecurringFrequency.SEMI_MONTHLY -> calculateNextSemiMonthlyDate(from, firstDay = 15, secondDay = null, endOfMonth = true)
            RecurringFrequency.MONTHLY -> from.plusMonths(interval.toLong())
            RecurringFrequency.SEMI_ANNUAL -> calculateNextSemiAnnualDate(from, firstMonth = 7, firstDay = 15, secondMonth = 12, secondDay = 15)
            RecurringFrequency.YEARLY -> from.plusYears(interval.toLong())
        }

    fun calculateNextDate(from: LocalDate, rec: RecurringTransactionEntity): LocalDate =
        when (rec.frequency) {
            RecurringFrequency.ONCE -> from
            RecurringFrequency.DAILY -> from.plusDays(rec.intervalValue.toLong())
            RecurringFrequency.WEEKLY -> from.plusWeeks(rec.intervalValue.toLong())
            RecurringFrequency.BIWEEKLY -> from.plusDays(15L * rec.intervalValue.toLong())
            RecurringFrequency.SEMI_MONTHLY -> calculateNextSemiMonthlyDate(
                from = from,
                firstDay = rec.firstDayOfMonth ?: rec.startDate.dayOfMonth.coerceIn(1, 27),
                secondDay = rec.secondDayOfMonth,
                endOfMonth = rec.endOfMonth || rec.secondDayOfMonth == null
            )
            RecurringFrequency.MONTHLY -> {
                val targetYm = YearMonth.from(from).plusMonths(rec.intervalValue.toLong())
                if (rec.endOfMonth) {
                    targetYm.atEndOfMonth()
                } else {
                    val anchorDay = rec.firstDayOfMonth ?: rec.startDate.dayOfMonth
                    targetYm.atDay(anchorDay.coerceIn(1, targetYm.lengthOfMonth()))
                }
            }
            RecurringFrequency.SEMI_ANNUAL -> calculateNextSemiAnnualDate(
                from = from,
                firstMonth = rec.firstMonthOfYear ?: 7,
                firstDay = rec.firstDayOfMonth ?: 15,
                secondMonth = rec.secondMonthOfYear ?: 12,
                secondDay = rec.secondDayOfMonth ?: 15
            )
            RecurringFrequency.YEARLY -> from.plusYears(rec.intervalValue.toLong())
        }

    fun calculateNextSemiMonthlyDate(
        from: LocalDate,
        firstDay: Int,
        secondDay: Int?,
        endOfMonth: Boolean
    ): LocalDate {
        val ym = YearMonth.from(from)
        val secondDate = if (endOfMonth || secondDay == null) ym.atEndOfMonth() else resolveDayInMonth(ym, secondDay)
        return if (from.isBefore(secondDate)) {
            secondDate
        } else {
            resolveDayInMonth(ym.plusMonths(1), firstDay)
        }
    }

    fun resolveInitialSemiMonthlyDate(
        referenceDate: LocalDate,
        firstDay: Int,
        secondDay: Int?,
        endOfMonth: Boolean
    ): LocalDate {
        val ym = YearMonth.from(referenceDate)
        val firstDate = resolveDayInMonth(ym, firstDay)
        val secondDate = if (endOfMonth || secondDay == null) ym.atEndOfMonth() else resolveDayInMonth(ym, secondDay)
        return when {
            !referenceDate.isAfter(firstDate) -> firstDate
            !referenceDate.isAfter(secondDate) -> secondDate
            else -> resolveDayInMonth(ym.plusMonths(1), firstDay)
        }
    }

    fun calculateNextSemiAnnualDate(
        from: LocalDate,
        firstMonth: Int,
        firstDay: Int,
        secondMonth: Int,
        secondDay: Int
    ): LocalDate {
        val year = from.year
        val secondDate = resolveDateInYear(year, secondMonth, secondDay)
        return if (from.isBefore(secondDate)) {
            secondDate
        } else {
            resolveDateInYear(year + 1, firstMonth, firstDay)
        }
    }

    fun resolveInitialSemiAnnualDate(
        referenceDate: LocalDate,
        firstMonth: Int,
        firstDay: Int,
        secondMonth: Int,
        secondDay: Int
    ): LocalDate {
        val year = referenceDate.year
        val firstDate = resolveDateInYear(year, firstMonth, firstDay)
        val secondDate = resolveDateInYear(year, secondMonth, secondDay)
        return when {
            !referenceDate.isAfter(firstDate) -> firstDate
            !referenceDate.isAfter(secondDate) -> secondDate
            else -> resolveDateInYear(year + 1, firstMonth, firstDay)
        }
    }

    fun isSecondSemiMonthlySlot(rec: RecurringTransactionEntity, scheduledDate: LocalDate): Boolean {
        if (rec.frequency != RecurringFrequency.SEMI_MONTHLY) return false
        val ym = YearMonth.from(scheduledDate)
        val firstDay = rec.firstDayOfMonth ?: rec.startDate.dayOfMonth.coerceIn(1, 27)
        val firstDate = resolveDayInMonth(ym, firstDay)
        val secondDate = if (rec.endOfMonth || rec.secondDayOfMonth == null) {
            ym.atEndOfMonth()
        } else {
            resolveDayInMonth(ym, rec.secondDayOfMonth!!)
        }
        return scheduledDate == secondDate && secondDate != firstDate
    }

    fun isSecondSemiAnnualSlot(rec: RecurringTransactionEntity, scheduledDate: LocalDate): Boolean {
        if (rec.frequency != RecurringFrequency.SEMI_ANNUAL) return false
        val m1 = rec.firstMonthOfYear ?: 7
        val d1 = rec.firstDayOfMonth ?: 15
        val m2 = rec.secondMonthOfYear ?: 12
        val d2 = rec.secondDayOfMonth ?: 15
        val firstDate = resolveDateInYear(scheduledDate.year, m1, d1)
        val secondDate = resolveDateInYear(scheduledDate.year, m2, d2)
        return scheduledDate == secondDate && secondDate != firstDate
    }

    fun resolveAmountForDate(rec: RecurringTransactionEntity, scheduledDate: LocalDate): BigDecimal =
        when (rec.frequency) {
            RecurringFrequency.SEMI_MONTHLY -> if (isSecondSemiMonthlySlot(rec, scheduledDate)) {
                rec.secondAmount ?: rec.amount
            } else {
                rec.amount
            }
            RecurringFrequency.SEMI_ANNUAL -> if (isSecondSemiAnnualSlot(rec, scheduledDate)) {
                rec.secondAmount ?: rec.amount
            } else {
                rec.amount
            }
            else -> rec.amount
        }

    fun resolveSlotLabel(rec: RecurringTransactionEntity, scheduledDate: LocalDate): String? =
        when (rec.frequency) {
            RecurringFrequency.SEMI_MONTHLY -> if (isSecondSemiMonthlySlot(rec, scheduledDate)) {
                if (rec.endOfMonth || rec.secondDayOfMonth == null) "Fin de mes" else "2da quincena"
            } else {
                "1ra quincena"
            }
            RecurringFrequency.SEMI_ANNUAL -> {
                val monthName = spanishShortMonth(scheduledDate.monthValue)
                if (isSecondSemiAnnualSlot(rec, scheduledDate)) {
                    "2da parte ($monthName)"
                } else {
                    "1ra parte ($monthName)"
                }
            }
            else -> null
        }

    private fun resolveDayInMonth(ym: YearMonth, day: Int): LocalDate =
        ym.atDay(day.coerceIn(1, ym.lengthOfMonth()))

    private fun resolveDateInYear(year: Int, month: Int, day: Int): LocalDate {
        val ym = YearMonth.of(year, month.coerceIn(1, 12))
        return ym.atDay(day.coerceIn(1, ym.lengthOfMonth()))
    }

    private fun spanishShortMonth(month: Int): String = when (month) {
        1 -> "Ene"
        2 -> "Feb"
        3 -> "Mar"
        4 -> "Abr"
        5 -> "May"
        6 -> "Jun"
        7 -> "Jul"
        8 -> "Ago"
        9 -> "Sep"
        10 -> "Oct"
        11 -> "Nov"
        12 -> "Dic"
        else -> month.toString()
    }

    private data class NormalizedSchedule(
        val firstAmount: BigDecimal,
        val secondAmount: BigDecimal?,
        val firstDayOfMonth: Int?,
        val firstMonthOfYear: Int?,
        val secondDayOfMonth: Int?,
        val secondMonthOfYear: Int?,
        val endOfMonth: Boolean,
        val firstSplitPercentage: BigDecimal?,
        val initialNextDate: LocalDate
    )

    private fun validateAndNormalizeSchedule(
        frequency: RecurringFrequency,
        amount: BigDecimal,
        secondAmount: BigDecimal?,
        firstDayOfMonth: Int?,
        firstMonthOfYear: Int?,
        secondDayOfMonth: Int?,
        secondMonthOfYear: Int?,
        endOfMonth: Boolean,
        firstSplitPercentage: BigDecimal?,
        referenceDate: LocalDate
    ): NormalizedSchedule {
        val firstAmt = MoneyUtils.requirePositive(amount, "amount")
        return when (frequency) {
            RecurringFrequency.ONCE -> NormalizedSchedule(
                firstAmount = firstAmt,
                secondAmount = null,
                firstDayOfMonth = null,
                firstMonthOfYear = null,
                secondDayOfMonth = null,
                secondMonthOfYear = null,
                endOfMonth = false,
                firstSplitPercentage = null,
                initialNextDate = referenceDate
            )
            RecurringFrequency.SEMI_MONTHLY -> {
                val day1 = firstDayOfMonth ?: referenceDate.dayOfMonth.coerceIn(1, 27)
                if (day1 !in 1..28) {
                    throw BusinessRuleException("El día de la primera quincena debe estar entre 1 y 28")
                }
                val useEndOfMonth = endOfMonth || secondDayOfMonth == null
                val day2 = if (useEndOfMonth) null else secondDayOfMonth
                if (!useEndOfMonth && day2 != null) {
                    if (day2 !in 2..31 || day2 <= day1) {
                        throw BusinessRuleException("El día de la segunda quincena debe ser posterior al día $day1")
                    }
                }
                val secondAmt = MoneyUtils.requirePositive(secondAmount ?: firstAmt, "secondAmount")
                val totalMonthly = firstAmt.add(secondAmt)
                val computedPct = firstSplitPercentage ?: firstAmt
                    .multiply(BigDecimal("100"))
                    .divide(totalMonthly, 2, RoundingMode.HALF_UP)
                    .coerceIn(BigDecimal("0.01"), BigDecimal("99.99"))

                NormalizedSchedule(
                    firstAmount = firstAmt,
                    secondAmount = secondAmt,
                    firstDayOfMonth = day1,
                    firstMonthOfYear = null,
                    secondDayOfMonth = day2,
                    secondMonthOfYear = null,
                    endOfMonth = useEndOfMonth,
                    firstSplitPercentage = computedPct,
                    initialNextDate = resolveInitialSemiMonthlyDate(referenceDate, day1, day2, useEndOfMonth)
                )
            }
            RecurringFrequency.SEMI_ANNUAL -> {
                val m1 = firstMonthOfYear ?: 7
                val d1 = firstDayOfMonth ?: 15
                val m2 = secondMonthOfYear ?: 12
                val d2 = secondDayOfMonth ?: 15
                if (m1 !in 1..12 || m2 !in 1..12) {
                    throw BusinessRuleException("Los meses de la programación semestral deben estar entre 1 y 12")
                }
                if (d1 !in 1..31 || d2 !in 1..31) {
                    throw BusinessRuleException("Los días de la programación semestral deben estar entre 1 y 31")
                }
                if (m2 < m1 || (m2 == m1 && d2 <= d1)) {
                    throw BusinessRuleException("La segunda fecha anual debe ser posterior a la primera dentro del mismo año")
                }
                val secondAmt = MoneyUtils.requirePositive(secondAmount ?: firstAmt, "secondAmount")
                val totalAnnual = firstAmt.add(secondAmt)
                val computedPct = firstSplitPercentage ?: firstAmt
                    .multiply(BigDecimal("100"))
                    .divide(totalAnnual, 2, RoundingMode.HALF_UP)
                    .coerceIn(BigDecimal("0.01"), BigDecimal("99.99"))

                NormalizedSchedule(
                    firstAmount = firstAmt,
                    secondAmount = secondAmt,
                    firstDayOfMonth = d1,
                    firstMonthOfYear = m1,
                    secondDayOfMonth = d2,
                    secondMonthOfYear = m2,
                    endOfMonth = false,
                    firstSplitPercentage = computedPct,
                    initialNextDate = resolveInitialSemiAnnualDate(referenceDate, m1, d1, m2, d2)
                )
            }
            RecurringFrequency.MONTHLY -> {
                val anchorDay = if (endOfMonth) null else (firstDayOfMonth ?: referenceDate.dayOfMonth)
                if (anchorDay != null && anchorDay !in 1..31) {
                    throw BusinessRuleException("El día mensual debe estar entre 1 y 31")
                }
                val ym = YearMonth.from(referenceDate)
                val targetDate = if (endOfMonth) {
                    ym.atEndOfMonth()
                } else {
                    val candidate = resolveDayInMonth(ym, anchorDay!!)
                    if (candidate.isBefore(referenceDate)) resolveDayInMonth(ym.plusMonths(1), anchorDay) else candidate
                }
                NormalizedSchedule(
                    firstAmount = firstAmt,
                    secondAmount = null,
                    firstDayOfMonth = anchorDay,
                    firstMonthOfYear = null,
                    secondDayOfMonth = null,
                    secondMonthOfYear = null,
                    endOfMonth = endOfMonth,
                    firstSplitPercentage = null,
                    initialNextDate = targetDate
                )
            }
            else -> NormalizedSchedule(
                firstAmount = firstAmt,
                secondAmount = null,
                firstDayOfMonth = null,
                firstMonthOfYear = null,
                secondDayOfMonth = null,
                secondMonthOfYear = null,
                endOfMonth = false,
                firstSplitPercentage = null,
                initialNextDate = referenceDate
            )
        }
    }

    private fun RecurringTransactionEntity.toDto(
        kind: EntryKind,
        accountName: String,
        categoryName: String,
        completed: Boolean = false,
        executions: List<RecurringExecutionDto> = emptyList()
    ): RecurringTransactionDto {
        val nextAmt = resolveAmountForDate(this, nextExecutionDate)
        val monthlyTotal = when (frequency) {
            RecurringFrequency.SEMI_MONTHLY -> amount.add(secondAmount ?: amount)
            RecurringFrequency.SEMI_ANNUAL -> amount.add(secondAmount ?: amount)
            else -> amount
        }
        return RecurringTransactionDto(
            id = requireNotNull(id),
            kind = kind,
            accountId = accountId,
            accountName = accountName,
            categoryId = categoryId,
            categoryName = categoryName,
            paymentMethodId = paymentMethodId,
            title = title,
            description = description,
            amount = amount,
            secondAmount = secondAmount,
            nextExecutionAmount = nextAmt,
            monthlyTotalAmount = monthlyTotal,
            currency = currency,
            frequency = frequency,
            intervalValue = intervalValue,
            firstDayOfMonth = firstDayOfMonth,
            firstMonthOfYear = firstMonthOfYear,
            secondDayOfMonth = secondDayOfMonth,
            secondMonthOfYear = secondMonthOfYear,
            endOfMonth = endOfMonth,
            firstSplitPercentage = firstSplitPercentage,
            startDate = startDate,
            endDate = endDate,
            nextExecutionDate = nextExecutionDate,
            active = active,
            completed = completed,
            createdAt = createdAt,
            executions = executions
        )
    }
}
