package com.finanza.domain.model

import java.math.BigDecimal

enum class ReportPeriodOption(val apiValue: String, val label: String) {
    THIS_WEEK("THIS_WEEK", "Semana"),
    THIS_MONTH("THIS_MONTH", "Este mes"),
    LAST_3_MONTHS("LAST_3_MONTHS", "3 meses"),
    THIS_YEAR("THIS_YEAR", "Este año"),
    CUSTOM("CUSTOM", "Personalizado")
}

data class Account(
    val id: Long,
    val name: String,
    val accountType: String,
    val institutionName: String?,
    val currency: String,
    val initialBalance: BigDecimal,
    val currentBalance: BigDecimal,
    val allowNegative: Boolean,
    val colorHex: String,
    val iconName: String,
    val status: String
)

data class AccountsSummary(
    val baseCurrency: String,
    val totalBalanceInBaseCurrency: BigDecimal,
    val accounts: List<Account>
)

data class Category(
    val id: Long,
    val name: String,
    val flowType: String,
    val iconName: String,
    val colorHex: String,
    val isSystem: Boolean,
    val active: Boolean
)

data class PaymentMethod(
    val id: Short,
    val code: String,
    val name: String
)

data class ExchangeRate(
    val id: Long,
    val baseCurrency: String,
    val targetCurrency: String,
    val rate: BigDecimal,
    val source: String
)

data class TransactionItem(
    val id: Long,
    val referenceCode: String,
    val typeCode: String,
    val typeName: String,
    val balanceSign: Int,
    val accountId: Long,
    val accountName: String,
    val categoryId: Long?,
    val categoryName: String?,
    val categoryColorHex: String?,
    val paymentMethodId: Short?,
    val paymentMethodName: String?,
    val transferId: Long?,
    val amount: BigDecimal,
    val currency: String,
    val baseAmount: BigDecimal,
    val description: String,
    val sourceOrMerchant: String?,
    val notes: String?,
    val hasReceipt: Boolean,
    val transactionDate: String,
    val status: String,
    val voidReason: String?
)

data class PagedData<T>(
    val items: List<T>,
    val page: Int,
    val totalPages: Int,
    val totalElements: Long,
    val hasNext: Boolean
)

data class TransferItem(
    val id: Long,
    val transferGroupId: String,
    val sourceAccountId: Long,
    val sourceAccountName: String,
    val destinationAccountId: Long,
    val destinationAccountName: String,
    val sourceAmount: BigDecimal,
    val sourceCurrency: String,
    val destinationAmount: BigDecimal,
    val destinationCurrency: String,
    val exchangeRate: BigDecimal,
    val description: String?,
    val transferDate: String,
    val status: String
)

data class BudgetItem(
    val id: Long,
    val name: String,
    val categoryId: Long?,
    val categoryName: String?,
    val periodType: String,
    val budgetedAmount: BigDecimal,
    val spentAmount: BigDecimal,
    val remainingAmount: BigDecimal,
    val percentageUsed: BigDecimal,
    val alertLevel: String,
    val currency: String,
    val startDate: String,
    val endDate: String,
    val status: String
)

data class SavingsGoal(
    val id: Long,
    val name: String,
    val linkedAccountId: Long?,
    val linkedAccountName: String?,
    val targetAmount: BigDecimal,
    val currentAmount: BigDecimal,
    val remainingAmount: BigDecimal,
    val progressPercentage: BigDecimal,
    val currency: String,
    val targetDate: String?,
    val colorHex: String,
    val status: String
)

data class SavingsContribution(
    val id: Long,
    val accountName: String,
    val movementKind: String,
    val amount: BigDecimal,
    val notes: String?,
    val contributedAt: String
)

data class RecurringItem(
    val id: Long,
    val kind: String,
    val accountId: Long,
    val accountName: String,
    val categoryId: Long,
    val categoryName: String,
    val title: String,
    val amount: BigDecimal,
    val currency: String,
    val frequency: String,
    val intervalValue: Int,
    val startDate: String,
    val endDate: String?,
    val nextExecutionDate: String,
    val active: Boolean,
    val completed: Boolean = false,
    val secondAmount: BigDecimal? = null,
    val nextExecutionAmount: BigDecimal = amount,
    val monthlyTotalAmount: BigDecimal = if (frequency == "SEMI_MONTHLY" || frequency == "SEMI_ANNUAL") amount + (secondAmount ?: amount) else amount,
    val firstDayOfMonth: Int? = null,
    val firstMonthOfYear: Int? = null,
    val secondDayOfMonth: Int? = null,
    val secondMonthOfYear: Int? = null,
    val endOfMonth: Boolean = false,
    val firstSplitPercentage: BigDecimal? = null
)

data class BalancePoint(
    val label: String,
    val date: String,
    val balance: BigDecimal
)

data class CategoryBreakdown(
    val categoryId: Long?,
    val categoryName: String,
    val colorHex: String,
    val amount: BigDecimal,
    val percentage: BigDecimal,
    val transactionCount: Int
)

data class PeriodComparison(
    val label: String,
    val income: BigDecimal,
    val expense: BigDecimal,
    val netBalance: BigDecimal
)

data class DashboardSummary(
    val baseCurrency: String,
    val period: String,
    val startDate: String,
    val endDate: String,
    val totalAccountsBalance: BigDecimal,
    val totalSavingsBalance: BigDecimal,
    val totalNetWorth: BigDecimal,
    val totalIncome: BigDecimal,
    val totalExpense: BigDecimal,
    val periodBalance: BigDecimal,
    val balanceEvolution: List<BalancePoint>,
    val recentTransactions: List<TransactionItem>,
    val expensesByCategory: List<CategoryBreakdown>,
    val incomeVsExpenseComparison: List<PeriodComparison>,
    val accounts: List<Account>,
    val savingsGoals: List<SavingsGoal>
)

data class IncomeExpenseReport(
    val baseCurrency: String,
    val granularity: String,
    val year: Int,
    val totalIncome: BigDecimal,
    val totalExpense: BigDecimal,
    val netBalance: BigDecimal,
    val series: List<PeriodComparison>
)

data class CategoryDistribution(
    val baseCurrency: String,
    val flowType: String,
    val totalAmount: BigDecimal,
    val items: List<CategoryBreakdown>
)

data class CashFlowReport(
    val baseCurrency: String,
    val totalInflow: BigDecimal,
    val totalOutflow: BigDecimal,
    val netCashFlow: BigDecimal,
    val series: List<PeriodComparison>,
    val balanceEvolution: List<BalancePoint>
)

data class NotificationItem(
    val id: Long,
    val notificationType: String,
    val title: String,
    val body: String,
    val isRead: Boolean,
    val createdAt: String
)

data class NotificationPreferences(
    val budgetAlertsEnabled: Boolean,
    val savingsAlertsEnabled: Boolean,
    val recurringRemindersEnabled: Boolean,
    val weeklySummaryEnabled: Boolean,
    val monthlySummaryEnabled: Boolean,
    val emailNotificationsEnabled: Boolean,
    val pushNotificationsEnabled: Boolean,
    val recurringReminderDaysBefore: Int,
    val negativeBalanceAlertsEnabled: Boolean = true,
    val creditPaymentAlertsEnabled: Boolean = true
)

data class AlertCheckResult(
    val generatedCount: Int,
    val unreadCount: Long,
    val unreadNotifications: List<NotificationItem>
)
