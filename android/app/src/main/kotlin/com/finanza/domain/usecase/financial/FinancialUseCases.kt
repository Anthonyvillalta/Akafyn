package com.finanza.domain.usecase.financial

import android.net.Uri
import com.finanza.core.common.AppResult
import com.finanza.core.common.ValidationUtils
import com.finanza.core.datastore.AppThemeMode
import com.finanza.domain.model.Account
import com.finanza.domain.model.AccountsSummary
import com.finanza.domain.model.AlertCheckResult
import com.finanza.domain.model.BudgetItem
import com.finanza.domain.model.CashFlowReport
import com.finanza.domain.model.Category
import com.finanza.domain.model.CategoryDistribution
import com.finanza.domain.model.DashboardSummary
import com.finanza.domain.model.ExchangeRate
import com.finanza.domain.model.IncomeExpenseReport
import com.finanza.domain.model.NotificationItem
import com.finanza.domain.model.NotificationPreferences
import com.finanza.domain.model.PagedData
import com.finanza.domain.model.PaymentMethod
import com.finanza.domain.model.RecurringItem
import com.finanza.domain.model.ReportPeriodOption
import com.finanza.domain.model.SavingsContribution
import com.finanza.domain.model.SavingsGoal
import com.finanza.domain.model.TransactionItem
import com.finanza.domain.model.TransferItem
import com.finanza.domain.model.UserProfile
import com.finanza.domain.model.UserSessionDevice
import com.finanza.domain.repository.AccountRepository
import com.finanza.domain.repository.AuthRepository
import com.finanza.domain.repository.BudgetRepository
import com.finanza.domain.repository.CategoryRepository
import com.finanza.domain.repository.NotificationRepository
import com.finanza.domain.repository.RecurringRepository
import com.finanza.domain.repository.ReportRepository
import com.finanza.domain.repository.SavingsRepository
import com.finanza.domain.repository.TransactionRepository
import com.finanza.domain.repository.TransferRepository
import com.finanza.domain.repository.UserRepository
import java.io.File
import java.math.BigDecimal
import javax.inject.Inject

class GetDashboardUseCase @Inject constructor(
    private val reportRepository: ReportRepository
) {
    suspend operator fun invoke(
        period: ReportPeriodOption,
        startDate: String? = null,
        endDate: String? = null
    ): AppResult<DashboardSummary> = reportRepository.getDashboard(period, startDate, endDate)
}

class GetTransactionsUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository
) {
    suspend operator fun invoke(
        accountId: Long? = null,
        categoryId: Long? = null,
        types: List<String>? = null,
        status: String? = null,
        search: String? = null,
        page: Int = 0
    ): AppResult<PagedData<TransactionItem>> = transactionRepository.listTransactions(
        accountId = accountId,
        categoryId = categoryId,
        types = types,
        status = status,
        search = search,
        page = page,
        size = 20
    )
}

class CreateTransactionUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository
) {
    suspend operator fun invoke(
        kind: String,
        accountId: Long?,
        categoryId: Long?,
        paymentMethodId: Short?,
        rawAmount: String,
        description: String,
        sourceOrMerchant: String?,
        notes: String?,
        receiptUri: Uri?
    ): AppResult<TransactionItem> {
        if (accountId == null) return AppResult.Error("Selecciona una cuenta financiera")
        if (categoryId == null) return AppResult.Error("Selecciona una categoría")
        val amount = ValidationUtils.parsePositiveAmount(rawAmount)
            ?: return AppResult.Error("Ingresa un monto válido mayor a cero")
        if (description.trim().length < 2) {
            return AppResult.Error("Ingresa una descripción de al menos 2 caracteres")
        }

        val created = transactionRepository.createTransaction(
            kind = kind,
            accountId = accountId,
            categoryId = categoryId,
            paymentMethodId = paymentMethodId,
            amount = amount,
            description = description.trim(),
            sourceOrMerchant = sourceOrMerchant?.trim()?.ifBlank { null },
            notes = notes?.trim()?.ifBlank { null },
            transactionDateIso = null
        )

        if (created is AppResult.Success && receiptUri != null) {
            transactionRepository.uploadReceipt(created.data.id, receiptUri)
        }
        return created
    }
}

class VoidTransactionUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository
) {
    suspend operator fun invoke(id: Long, reason: String): AppResult<TransactionItem> {
        if (reason.trim().length < 3) {
            return AppResult.Error("Indica un motivo de anulación (mínimo 3 caracteres)")
        }
        return transactionRepository.voidTransaction(id, reason.trim())
    }
}

class ManageAccountsUseCase @Inject constructor(
    private val accountRepository: AccountRepository
) {
    suspend fun list(includeInactive: Boolean = true): AppResult<AccountsSummary> =
        accountRepository.listAccounts(includeInactive)

    suspend fun create(
        name: String,
        accountType: String,
        institutionName: String?,
        currency: String,
        rawInitialBalance: String,
        allowNegative: Boolean,
        colorHex: String
    ): AppResult<Account> {
        if (name.trim().length < 2) return AppResult.Error("El nombre de cuenta debe tener al menos 2 caracteres")
        val initial = rawInitialBalance.trim().replace(",", ".").toBigDecimalOrNull()
            ?: return AppResult.Error("Saldo inicial inválido")
        if (!allowNegative && initial < BigDecimal.ZERO) {
            return AppResult.Error("El saldo inicial no puede ser negativo")
        }
        return accountRepository.createAccount(name.trim(), accountType, institutionName, currency, initial, allowNegative, colorHex)
    }

    suspend fun update(
        id: Long,
        name: String,
        accountType: String,
        institutionName: String?,
        allowNegative: Boolean,
        colorHex: String
    ): AppResult<Account> {
        if (name.trim().length < 2) return AppResult.Error("Nombre de cuenta inválido")
        return accountRepository.updateAccount(id, name.trim(), accountType, institutionName, allowNegative, colorHex)
    }

    suspend fun toggleActive(id: Long, currentlyActive: Boolean): AppResult<Account> =
        if (currentlyActive) accountRepository.deactivateAccount(id) else accountRepository.activateAccount(id)
}

class ManageTransfersUseCase @Inject constructor(
    private val transferRepository: TransferRepository,
    private val categoryRepository: CategoryRepository
) {
    suspend fun list(page: Int = 0): AppResult<PagedData<TransferItem>> = transferRepository.listTransfers(page)

    suspend fun getRates(): AppResult<List<ExchangeRate>> = categoryRepository.getExchangeRates()

    suspend fun execute(
        sourceAccountId: Long?,
        destinationAccountId: Long?,
        rawAmount: String,
        rawExchangeRate: String?,
        description: String?
    ): AppResult<TransferItem> {
        if (sourceAccountId == null || destinationAccountId == null) {
            return AppResult.Error("Selecciona cuenta origen y cuenta destino")
        }
        if (sourceAccountId == destinationAccountId) {
            return AppResult.Error("No puedes transferir hacia la misma cuenta")
        }
        val amount = ValidationUtils.parsePositiveAmount(rawAmount)
            ?: return AppResult.Error("Ingresa un monto válido mayor a cero")
        val rate = rawExchangeRate?.takeIf { it.isNotBlank() }?.let {
            ValidationUtils.parsePositiveAmount(it) ?: return AppResult.Error("Tipo de cambio inválido")
        }
        return transferRepository.executeTransfer(sourceAccountId, destinationAccountId, amount, rate, description?.trim()?.ifBlank { null })
    }

    suspend fun voidTransfer(id: Long, reason: String): AppResult<TransferItem> =
        if (reason.trim().length < 3) AppResult.Error("Indica el motivo de anulación")
        else transferRepository.voidTransfer(id, reason.trim())
}

class ManageBudgetsUseCase @Inject constructor(
    private val budgetRepository: BudgetRepository
) {
    suspend fun listActive(): AppResult<List<BudgetItem>> = budgetRepository.listActive()
    suspend fun listHistory(): AppResult<List<BudgetItem>> = budgetRepository.listHistory()
    suspend fun create(
        name: String,
        categoryId: Long?,
        periodType: String,
        rawAmount: String,
        startDate: String,
        endDate: String
    ): AppResult<BudgetItem> {
        if (name.trim().length < 2) return AppResult.Error("Ingresa un nombre para el presupuesto")
        val amount = ValidationUtils.parsePositiveAmount(rawAmount)
            ?: return AppResult.Error("El monto presupuestado debe ser mayor a cero")
        return budgetRepository.createBudget(name.trim(), categoryId, periodType, amount, null, startDate, endDate)
    }

    suspend fun archive(id: Long): AppResult<Unit> = budgetRepository.archiveBudget(id)
}

class ManageSavingsUseCase @Inject constructor(
    private val savingsRepository: SavingsRepository
) {
    suspend fun listGoals(): AppResult<List<SavingsGoal>> = savingsRepository.listGoals()
    suspend fun listContributions(goalId: Long): AppResult<PagedData<SavingsContribution>> =
        savingsRepository.listContributions(goalId)

    suspend fun createGoal(
        name: String,
        rawTarget: String,
        linkedAccountId: Long?,
        targetDate: String?,
        colorHex: String
    ): AppResult<SavingsGoal> {
        if (name.trim().length < 2) return AppResult.Error("Ingresa un nombre para la meta")
        val target = ValidationUtils.parsePositiveAmount(rawTarget)
            ?: return AppResult.Error("El monto objetivo debe ser mayor a cero")
        return savingsRepository.createGoal(name.trim(), target, linkedAccountId, targetDate?.ifBlank { null }, colorHex)
    }

    suspend fun contribute(goalId: Long, accountId: Long?, rawAmount: String, notes: String?): AppResult<SavingsGoal> {
        val amount = ValidationUtils.parsePositiveAmount(rawAmount)
            ?: return AppResult.Error("El monto del aporte debe ser mayor a cero")
        return savingsRepository.contribute(goalId, accountId, amount, notes?.trim()?.ifBlank { null })
    }

    suspend fun withdraw(goalId: Long, accountId: Long?, rawAmount: String, notes: String?): AppResult<SavingsGoal> {
        val amount = ValidationUtils.parsePositiveAmount(rawAmount)
            ?: return AppResult.Error("El monto a retirar debe ser mayor a cero")
        return savingsRepository.withdraw(goalId, accountId, amount, notes?.trim()?.ifBlank { null })
    }

    suspend fun complete(goalId: Long): AppResult<SavingsGoal> = savingsRepository.markCompleted(goalId)
}

class ManageRecurringUseCase @Inject constructor(
    private val recurringRepository: RecurringRepository
) {
    suspend fun list(): AppResult<List<RecurringItem>> = recurringRepository.list()
    suspend fun create(
        kind: String,
        accountId: Long?,
        categoryId: Long?,
        title: String,
        rawAmount: String,
        frequency: String,
        startDate: String,
        rawSecondAmount: String? = null,
        firstDayOfMonth: Int? = null,
        firstMonthOfYear: Int? = null,
        secondDayOfMonth: Int? = null,
        secondMonthOfYear: Int? = null,
        endOfMonth: Boolean = false,
        firstSplitPercentage: BigDecimal? = null,
        paymentMethodId: Short? = null
    ): AppResult<RecurringItem> {
        if (accountId == null || categoryId == null) return AppResult.Error("Selecciona cuenta y categoría")
        if (title.trim().length < 2) return AppResult.Error("Ingresa un concepto de al menos 2 caracteres")
        val amount = ValidationUtils.parsePositiveAmount(rawAmount)
            ?: return AppResult.Error("Ingresa un monto válido mayor a cero")

        var parsedSecondAmount: BigDecimal? = null
        when (frequency) {
            "ONCE", "BIWEEKLY" -> {
                if (runCatching { java.time.LocalDate.parse(startDate.trim()) }.isFailure) {
                    return AppResult.Error("Selecciona una fecha válida (YYYY-MM-DD)")
                }
            }
            "SEMI_MONTHLY" -> {
                parsedSecondAmount = ValidationUtils.parsePositiveAmount(rawSecondAmount.orEmpty())
                    ?: return AppResult.Error("Ingresa el monto de la segunda quincena")
                if (firstDayOfMonth == null || firstDayOfMonth !in 1..28) {
                    return AppResult.Error("El día de la primera quincena debe estar entre 1 y 28")
                }
                if (!endOfMonth && (secondDayOfMonth == null || secondDayOfMonth !in 2..31 || secondDayOfMonth <= firstDayOfMonth)) {
                    return AppResult.Error("El día de la segunda quincena debe ser posterior al día $firstDayOfMonth")
                }
            }
            "SEMI_ANNUAL" -> {
                parsedSecondAmount = if (rawSecondAmount.isNullOrBlank()) {
                    amount
                } else {
                    ValidationUtils.parsePositiveAmount(rawSecondAmount)
                        ?: return AppResult.Error("Ingresa un monto válido para la segunda parte del año")
                }
                val m1 = firstMonthOfYear ?: return AppResult.Error("Selecciona el mes de la primera parte")
                val d1 = firstDayOfMonth ?: return AppResult.Error("Ingresa el día de la primera parte")
                val m2 = secondMonthOfYear ?: return AppResult.Error("Selecciona el mes de la segunda parte")
                val d2 = secondDayOfMonth ?: return AppResult.Error("Ingresa el día de la segunda parte")
                if (m1 !in 1..12 || m2 !in 1..12 || d1 !in 1..31 || d2 !in 1..31) {
                    return AppResult.Error("Revisa los meses y días de ambas partes del año")
                }
                if (m2 < m1 || (m2 == m1 && d2 <= d1)) {
                    return AppResult.Error("La segunda fecha del año debe ser posterior a la primera")
                }
            }
            "MONTHLY" -> {
                if (!endOfMonth && firstDayOfMonth != null && firstDayOfMonth !in 1..31) {
                    return AppResult.Error("El día mensual debe estar entre 1 y 31")
                }
            }
        }

        return recurringRepository.create(
            kind = kind,
            accountId = accountId,
            categoryId = categoryId,
            paymentMethodId = paymentMethodId,
            title = title.trim(),
            amount = amount,
            frequency = frequency,
            intervalValue = 1,
            startDate = startDate.trim(),
            endDate = null,
            secondAmount = parsedSecondAmount,
            firstDayOfMonth = firstDayOfMonth,
            firstMonthOfYear = firstMonthOfYear,
            secondDayOfMonth = if (frequency == "SEMI_MONTHLY" && endOfMonth) null else secondDayOfMonth,
            secondMonthOfYear = secondMonthOfYear,
            endOfMonth = endOfMonth,
            firstSplitPercentage = firstSplitPercentage
        )
    }

    suspend fun update(
        id: Long,
        accountId: Long?,
        categoryId: Long?,
        title: String,
        rawAmount: String,
        frequency: String,
        rawSecondAmount: String? = null,
        firstDayOfMonth: Int? = null,
        firstMonthOfYear: Int? = null,
        secondDayOfMonth: Int? = null,
        secondMonthOfYear: Int? = null,
        endOfMonth: Boolean = false,
        firstSplitPercentage: BigDecimal? = null,
        startDate: String? = null
    ): AppResult<RecurringItem> {
        if (accountId == null || categoryId == null) return AppResult.Error("Selecciona cuenta y categoría")
        if (title.trim().length < 2) return AppResult.Error("Ingresa un concepto de al menos 2 caracteres")
        val amount = ValidationUtils.parsePositiveAmount(rawAmount)
            ?: return AppResult.Error("Ingresa un monto válido mayor a cero")

        var parsedSecondAmount: BigDecimal? = null
        when (frequency) {
            "ONCE" -> {
                if (startDate != null && runCatching { java.time.LocalDate.parse(startDate.trim()) }.isFailure) {
                    return AppResult.Error("Selecciona una fecha válida (YYYY-MM-DD)")
                }
            }
            "SEMI_MONTHLY" -> {
                parsedSecondAmount = ValidationUtils.parsePositiveAmount(rawSecondAmount.orEmpty())
                    ?: return AppResult.Error("Ingresa el monto de la segunda quincena")
                if (firstDayOfMonth == null || firstDayOfMonth !in 1..28) {
                    return AppResult.Error("El día de la primera quincena debe estar entre 1 y 28")
                }
                if (!endOfMonth && (secondDayOfMonth == null || secondDayOfMonth !in 2..31 || secondDayOfMonth <= firstDayOfMonth)) {
                    return AppResult.Error("El día de la segunda quincena debe ser posterior al día $firstDayOfMonth")
                }
            }
            "SEMI_ANNUAL" -> {
                parsedSecondAmount = if (rawSecondAmount.isNullOrBlank()) {
                    amount
                } else {
                    ValidationUtils.parsePositiveAmount(rawSecondAmount)
                        ?: return AppResult.Error("Ingresa un monto válido para la segunda parte del año")
                }
                val m1 = firstMonthOfYear ?: return AppResult.Error("Selecciona el mes de la primera parte")
                val d1 = firstDayOfMonth ?: return AppResult.Error("Ingresa el día de la primera parte")
                val m2 = secondMonthOfYear ?: return AppResult.Error("Selecciona el mes de la segunda parte")
                val d2 = secondDayOfMonth ?: return AppResult.Error("Ingresa el día de la segunda parte")
                if (m1 !in 1..12 || m2 !in 1..12 || d1 !in 1..31 || d2 !in 1..31) {
                    return AppResult.Error("Revisa los meses y días de ambas partes del año")
                }
                if (m2 < m1 || (m2 == m1 && d2 <= d1)) {
                    return AppResult.Error("La segunda fecha del año debe ser posterior a la primera")
                }
            }
            "MONTHLY" -> {
                if (!endOfMonth && firstDayOfMonth != null && firstDayOfMonth !in 1..31) {
                    return AppResult.Error("El día mensual debe estar entre 1 y 31")
                }
            }
        }

        return recurringRepository.update(
            id = id,
            accountId = accountId,
            categoryId = categoryId,
            paymentMethodId = null,
            title = title.trim(),
            amount = amount,
            frequency = frequency,
            intervalValue = 1,
            endDate = null,
            secondAmount = parsedSecondAmount,
            firstDayOfMonth = firstDayOfMonth,
            firstMonthOfYear = firstMonthOfYear,
            secondDayOfMonth = if (frequency == "SEMI_MONTHLY" && endOfMonth) null else secondDayOfMonth,
            secondMonthOfYear = secondMonthOfYear,
            endOfMonth = endOfMonth,
            firstSplitPercentage = firstSplitPercentage,
            startDate = startDate?.trim()?.ifBlank { null }
        )
    }

    suspend fun toggleActive(id: Long, active: Boolean): AppResult<RecurringItem> =
        if (active) recurringRepository.pause(id) else recurringRepository.resume(id)

    suspend fun executeNow(
        id: Long,
        rawAmount: String? = null,
        accountId: Long? = null,
        paymentMethodId: Short? = null,
        notes: String? = null
    ): AppResult<RecurringItem> {
        val parsedAmount = rawAmount?.takeIf { it.isNotBlank() }?.let {
            ValidationUtils.parsePositiveAmount(it)
                ?: return AppResult.Error("Ingresa un monto válido mayor a cero")
        }
        return recurringRepository.executeNow(
            id = id,
            amount = parsedAmount,
            accountId = accountId,
            paymentMethodId = paymentMethodId,
            notes = notes?.trim()?.ifBlank { null }
        )
    }
}

class GetStatisticsAndExportUseCase @Inject constructor(
    private val reportRepository: ReportRepository
) {
    suspend fun incomeExpenses(year: Int, granularity: String): AppResult<IncomeExpenseReport> =
        reportRepository.getIncomeExpenses(year, granularity)

    suspend fun categoryDistribution(flowType: String, period: ReportPeriodOption): AppResult<CategoryDistribution> =
        reportRepository.getCategoryDistribution(flowType, period)

    suspend fun cashFlow(period: ReportPeriodOption): AppResult<CashFlowReport> =
        reportRepository.getCashFlow(period)

    suspend fun exportPdf(period: ReportPeriodOption): AppResult<File> = reportRepository.exportPdf(period)
    suspend fun exportExcel(period: ReportPeriodOption): AppResult<File> = reportRepository.exportExcel(period)
}

class ManageNotificationsUseCase @Inject constructor(
    private val notificationRepository: NotificationRepository
) {
    suspend fun list(unreadOnly: Boolean = false): AppResult<PagedData<NotificationItem>> =
        notificationRepository.listNotifications(unreadOnly)

    suspend fun unreadCount(): AppResult<Long> = notificationRepository.getUnreadCount()
    suspend fun markRead(id: Long): AppResult<NotificationItem> = notificationRepository.markAsRead(id)
    suspend fun markAllRead(): AppResult<Unit> = notificationRepository.markAllRead()
    suspend fun getPreferences(): AppResult<NotificationPreferences> = notificationRepository.getPreferences()
    suspend fun updatePreferences(prefs: NotificationPreferences): AppResult<NotificationPreferences> =
        notificationRepository.updatePreferences(prefs)
    suspend fun checkAlertsNow(): AppResult<AlertCheckResult> = notificationRepository.checkAlertsNow()
}

class ManageCategoriesAndCatalogsUseCase @Inject constructor(
    private val categoryRepository: CategoryRepository
) {
    suspend fun categories(flowType: String? = null): AppResult<List<Category>> =
        categoryRepository.listCategories(flowType)

    suspend fun createCategory(name: String, flowType: String, colorHex: String): AppResult<Category> =
        if (name.trim().length < 2) AppResult.Error("Ingresa al menos 2 caracteres")
        else categoryRepository.createCategory(name.trim(), flowType, colorHex)

    suspend fun deleteCategory(id: Long): AppResult<Unit> = categoryRepository.deactivateCategory(id)
    suspend fun paymentMethods(): AppResult<List<PaymentMethod>> = categoryRepository.getPaymentMethods()
}

class ManageProfileUseCase @Inject constructor(
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository
) {
    suspend fun getProfile(): AppResult<UserProfile> = userRepository.getProfile()
    suspend fun updateProfile(
        fullName: String,
        phone: String?,
        defaultCurrency: String,
        themePreference: AppThemeMode
    ): AppResult<UserProfile> =
        if (fullName.trim().length < 2) AppResult.Error("El nombre debe tener al menos 2 caracteres")
        else userRepository.updateProfile(fullName.trim(), phone?.trim()?.ifBlank { null }, defaultCurrency, null, themePreference)

    suspend fun changePassword(currentPassword: String, newPassword: String): AppResult<Unit> {
        if (currentPassword.isBlank()) return AppResult.Error("Ingresa tu contraseña actual")
        ValidationUtils.validatePassword(newPassword)?.let { return AppResult.Error(it) }
        return userRepository.changePassword(currentPassword, newPassword)
    }

    suspend fun getSessions(): AppResult<List<UserSessionDevice>> = authRepository.getActiveSessions()
    suspend fun revokeSession(deviceId: Long): AppResult<Unit> = authRepository.revokeSession(deviceId)
    suspend fun logoutAll(): AppResult<Unit> = authRepository.logoutAll()
}
