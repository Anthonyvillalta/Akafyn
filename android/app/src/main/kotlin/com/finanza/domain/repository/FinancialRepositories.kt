package com.finanza.domain.repository

import android.net.Uri
import com.finanza.core.common.AppResult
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
import java.io.File
import java.math.BigDecimal

interface AccountRepository {
    suspend fun listAccounts(includeInactive: Boolean = false): AppResult<AccountsSummary>
    suspend fun createAccount(
        name: String,
        accountType: String,
        institutionName: String?,
        currency: String,
        initialBalance: BigDecimal,
        allowNegative: Boolean,
        colorHex: String
    ): AppResult<Account>
    suspend fun updateAccount(
        id: Long,
        name: String,
        accountType: String,
        institutionName: String?,
        allowNegative: Boolean,
        colorHex: String
    ): AppResult<Account>
    suspend fun deactivateAccount(id: Long): AppResult<Account>
    suspend fun activateAccount(id: Long): AppResult<Account>
}

interface CategoryRepository {
    suspend fun listCategories(flowType: String? = null, includeInactive: Boolean = false): AppResult<List<Category>>
    suspend fun createCategory(name: String, flowType: String, colorHex: String): AppResult<Category>
    suspend fun deactivateCategory(id: Long): AppResult<Unit>
    suspend fun getPaymentMethods(): AppResult<List<PaymentMethod>>
    suspend fun getExchangeRates(): AppResult<List<ExchangeRate>>
}

interface TransactionRepository {
    suspend fun listTransactions(
        accountId: Long? = null,
        categoryId: Long? = null,
        types: List<String>? = null,
        status: String? = null,
        search: String? = null,
        page: Int = 0,
        size: Int = 20
    ): AppResult<PagedData<TransactionItem>>

    suspend fun getTransaction(id: Long): AppResult<TransactionItem>
    suspend fun createTransaction(
        kind: String,
        accountId: Long,
        categoryId: Long,
        paymentMethodId: Short?,
        amount: BigDecimal,
        description: String,
        sourceOrMerchant: String?,
        notes: String?,
        transactionDateIso: String?
    ): AppResult<TransactionItem>

    suspend fun voidTransaction(id: Long, reason: String): AppResult<TransactionItem>
    suspend fun uploadReceipt(id: Long, fileUri: Uri): AppResult<TransactionItem>
}

interface TransferRepository {
    suspend fun executeTransfer(
        sourceAccountId: Long,
        destinationAccountId: Long,
        amount: BigDecimal,
        exchangeRate: BigDecimal?,
        description: String?
    ): AppResult<TransferItem>
    suspend fun listTransfers(page: Int = 0, size: Int = 20): AppResult<PagedData<TransferItem>>
    suspend fun voidTransfer(id: Long, reason: String): AppResult<TransferItem>
}

interface BudgetRepository {
    suspend fun listActive(): AppResult<List<BudgetItem>>
    suspend fun listHistory(): AppResult<List<BudgetItem>>
    suspend fun createBudget(
        name: String,
        categoryId: Long?,
        periodType: String,
        amount: BigDecimal,
        currency: String?,
        startDate: String,
        endDate: String
    ): AppResult<BudgetItem>
    suspend fun archiveBudget(id: Long): AppResult<Unit>
}

interface SavingsRepository {
    suspend fun listGoals(): AppResult<List<SavingsGoal>>
    suspend fun createGoal(
        name: String,
        targetAmount: BigDecimal,
        linkedAccountId: Long?,
        targetDate: String?,
        colorHex: String
    ): AppResult<SavingsGoal>
    suspend fun contribute(goalId: Long, accountId: Long?, amount: BigDecimal, notes: String?): AppResult<SavingsGoal>
    suspend fun withdraw(goalId: Long, accountId: Long?, amount: BigDecimal, notes: String?): AppResult<SavingsGoal>
    suspend fun markCompleted(goalId: Long): AppResult<SavingsGoal>
    suspend fun listContributions(goalId: Long): AppResult<PagedData<SavingsContribution>>
}

interface RecurringRepository {
    suspend fun list(): AppResult<List<RecurringItem>>
    suspend fun create(
        kind: String,
        accountId: Long,
        categoryId: Long,
        paymentMethodId: Short?,
        title: String,
        amount: BigDecimal,
        frequency: String,
        intervalValue: Int,
        startDate: String,
        endDate: String?,
        secondAmount: BigDecimal? = null,
        firstDayOfMonth: Int? = null,
        firstMonthOfYear: Int? = null,
        secondDayOfMonth: Int? = null,
        secondMonthOfYear: Int? = null,
        endOfMonth: Boolean = false,
        firstSplitPercentage: BigDecimal? = null
    ): AppResult<RecurringItem>
    suspend fun update(
        id: Long,
        accountId: Long,
        categoryId: Long,
        paymentMethodId: Short?,
        title: String,
        amount: BigDecimal,
        frequency: String,
        intervalValue: Int,
        endDate: String?,
        secondAmount: BigDecimal? = null,
        firstDayOfMonth: Int? = null,
        firstMonthOfYear: Int? = null,
        secondDayOfMonth: Int? = null,
        secondMonthOfYear: Int? = null,
        endOfMonth: Boolean = false,
        firstSplitPercentage: BigDecimal? = null,
        startDate: String? = null
    ): AppResult<RecurringItem>
    suspend fun pause(id: Long): AppResult<RecurringItem>
    suspend fun resume(id: Long): AppResult<RecurringItem>
    suspend fun executeNow(
        id: Long,
        amount: BigDecimal? = null,
        accountId: Long? = null,
        paymentMethodId: Short? = null,
        notes: String? = null
    ): AppResult<RecurringItem>
}

interface ReportRepository {
    suspend fun getDashboard(
        period: ReportPeriodOption,
        startDate: String? = null,
        endDate: String? = null
    ): AppResult<DashboardSummary>
    suspend fun getIncomeExpenses(year: Int, granularity: String): AppResult<IncomeExpenseReport>
    suspend fun getCategoryDistribution(
        flowType: String,
        period: ReportPeriodOption,
        startDate: String? = null,
        endDate: String? = null
    ): AppResult<CategoryDistribution>
    suspend fun getCashFlow(
        period: ReportPeriodOption,
        startDate: String? = null,
        endDate: String? = null
    ): AppResult<CashFlowReport>
    suspend fun exportPdf(period: ReportPeriodOption, startDate: String? = null, endDate: String? = null): AppResult<File>
    suspend fun exportExcel(period: ReportPeriodOption, startDate: String? = null, endDate: String? = null): AppResult<File>
}

interface NotificationRepository {
    suspend fun listNotifications(unreadOnly: Boolean = false): AppResult<PagedData<NotificationItem>>
    suspend fun getUnreadCount(): AppResult<Long>
    suspend fun markAsRead(id: Long): AppResult<NotificationItem>
    suspend fun markAllRead(): AppResult<Unit>
    suspend fun getPreferences(): AppResult<NotificationPreferences>
    suspend fun updatePreferences(prefs: NotificationPreferences): AppResult<NotificationPreferences>
    suspend fun checkAlertsNow(): AppResult<AlertCheckResult>
}
