package com.finanza.data.remote.dto

import com.finanza.core.network.BigDecimalStringSerializer
import kotlinx.serialization.Serializable
import java.math.BigDecimal

@Serializable
data class AccountDto(
    val id: Long,
    val name: String,
    val accountType: String,
    val institutionName: String? = null,
    val currency: String,
    @Serializable(with = BigDecimalStringSerializer::class) val initialBalance: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val currentBalance: BigDecimal,
    val allowNegative: Boolean,
    val colorHex: String,
    val iconName: String,
    val status: String,
    val createdAt: String,
    val updatedAt: String
)

@Serializable
data class AccountsSummaryDto(
    val baseCurrency: String,
    @Serializable(with = BigDecimalStringSerializer::class) val totalBalanceInBaseCurrency: BigDecimal,
    val accounts: List<AccountDto> = emptyList()
)

@Serializable
data class CreateAccountRequestDto(
    val name: String,
    val accountType: String,
    val institutionName: String? = null,
    val currency: String = "PEN",
    @Serializable(with = BigDecimalStringSerializer::class) val initialBalance: BigDecimal = BigDecimal.ZERO,
    val allowNegative: Boolean = false,
    val colorHex: String = "#FF6B00",
    val iconName: String = "account_balance_wallet"
)

@Serializable
data class UpdateAccountRequestDto(
    val name: String,
    val accountType: String,
    val institutionName: String? = null,
    val allowNegative: Boolean = false,
    val colorHex: String = "#FF6B00",
    val iconName: String = "account_balance_wallet"
)

@Serializable
data class CategoryDto(
    val id: Long,
    val name: String,
    val flowType: String,
    val iconName: String,
    val colorHex: String,
    val isSystem: Boolean,
    val active: Boolean
)

@Serializable
data class CreateCategoryRequestDto(
    val name: String,
    val flowType: String,
    val iconName: String = "category",
    val colorHex: String = "#FF6B00"
)

@Serializable
data class PaymentMethodDto(
    val id: Short,
    val code: String,
    val name: String
)

@Serializable
data class ExchangeRateDto(
    val id: Long,
    val baseCurrency: String,
    val targetCurrency: String,
    @Serializable(with = BigDecimalStringSerializer::class) val rate: BigDecimal,
    val source: String,
    val effectiveAt: String
)

@Serializable
data class TransactionDto(
    val id: Long,
    val referenceCode: String,
    val typeCode: String,
    val typeName: String,
    val balanceSign: Int,
    val accountId: Long,
    val accountName: String,
    val categoryId: Long? = null,
    val categoryName: String? = null,
    val categoryColorHex: String? = null,
    val categoryIconName: String? = null,
    val paymentMethodId: Short? = null,
    val paymentMethodName: String? = null,
    val transferId: Long? = null,
    val originalTransactionId: Long? = null,
    @Serializable(with = BigDecimalStringSerializer::class) val amount: BigDecimal,
    val currency: String,
    @Serializable(with = BigDecimalStringSerializer::class) val exchangeRateToBase: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val baseAmount: BigDecimal,
    val description: String,
    val sourceOrMerchant: String? = null,
    val notes: String? = null,
    val hasReceipt: Boolean = false,
    val transactionDate: String,
    val status: String,
    val voidedAt: String? = null,
    val voidReason: String? = null,
    val createdAt: String
)

@Serializable
data class CreateTransactionRequestDto(
    val kind: String,
    val accountId: Long,
    val categoryId: Long,
    val paymentMethodId: Short? = null,
    @Serializable(with = BigDecimalStringSerializer::class) val amount: BigDecimal,
    val description: String,
    val sourceOrMerchant: String? = null,
    val notes: String? = null,
    val transactionDate: String? = null
)

@Serializable
data class UpdateTransactionRequestDto(
    val accountId: Long,
    val categoryId: Long,
    val paymentMethodId: Short? = null,
    @Serializable(with = BigDecimalStringSerializer::class) val amount: BigDecimal,
    val description: String,
    val sourceOrMerchant: String? = null,
    val notes: String? = null,
    val transactionDate: String? = null
)

@Serializable
data class VoidReasonRequestDto(
    val reason: String
)

@Serializable
data class TransferDto(
    val id: Long,
    val transferGroupId: String,
    val sourceAccountId: Long,
    val sourceAccountName: String,
    val destinationAccountId: Long,
    val destinationAccountName: String,
    @Serializable(with = BigDecimalStringSerializer::class) val sourceAmount: BigDecimal,
    val sourceCurrency: String,
    @Serializable(with = BigDecimalStringSerializer::class) val destinationAmount: BigDecimal,
    val destinationCurrency: String,
    @Serializable(with = BigDecimalStringSerializer::class) val exchangeRate: BigDecimal,
    val description: String? = null,
    val transferDate: String,
    val status: String,
    val voidedAt: String? = null,
    val voidReason: String? = null,
    val createdAt: String
)

@Serializable
data class CreateTransferRequestDto(
    val sourceAccountId: Long,
    val destinationAccountId: Long,
    @Serializable(with = BigDecimalStringSerializer::class) val amount: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val exchangeRate: BigDecimal? = null,
    val description: String? = null,
    val transferDate: String? = null
)

@Serializable
data class BudgetDto(
    val id: Long,
    val name: String,
    val categoryId: Long? = null,
    val categoryName: String? = null,
    val periodType: String,
    @Serializable(with = BigDecimalStringSerializer::class) val budgetedAmount: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val spentAmount: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val remainingAmount: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val percentageUsed: BigDecimal,
    val alertLevel: String,
    val currency: String,
    val startDate: String,
    val endDate: String,
    val status: String,
    val createdAt: String
)

@Serializable
data class CreateBudgetRequestDto(
    val name: String,
    val categoryId: Long? = null,
    val periodType: String,
    @Serializable(with = BigDecimalStringSerializer::class) val budgetedAmount: BigDecimal,
    val currency: String? = null,
    val startDate: String,
    val endDate: String
)

@Serializable
data class SavingsGoalDto(
    val id: Long,
    val name: String,
    val linkedAccountId: Long? = null,
    val linkedAccountName: String? = null,
    @Serializable(with = BigDecimalStringSerializer::class) val targetAmount: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val currentAmount: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val remainingAmount: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val progressPercentage: BigDecimal,
    val currency: String,
    val targetDate: String? = null,
    val iconName: String,
    val colorHex: String,
    val status: String,
    val completedAt: String? = null,
    val createdAt: String
)

@Serializable
data class SavingsContributionDto(
    val id: Long,
    val savingsGoalId: Long,
    val accountId: Long,
    val accountName: String,
    val transactionId: Long,
    val movementKind: String,
    @Serializable(with = BigDecimalStringSerializer::class) val amount: BigDecimal,
    val notes: String? = null,
    val contributedAt: String
)

@Serializable
data class CreateSavingsGoalRequestDto(
    val name: String,
    @Serializable(with = BigDecimalStringSerializer::class) val targetAmount: BigDecimal,
    val linkedAccountId: Long? = null,
    val currency: String? = null,
    val targetDate: String? = null,
    val iconName: String = "savings",
    val colorHex: String = "#FF6B00"
)

@Serializable
data class SavingsMovementRequestDto(
    val accountId: Long? = null,
    @Serializable(with = BigDecimalStringSerializer::class) val amount: BigDecimal,
    val notes: String? = null
)

@Serializable
data class RecurringExecutionDto(
    val id: Long,
    val scheduledDate: String,
    val transactionId: Long? = null,
    val executionStatus: String,
    val errorMessage: String? = null,
    val executedAt: String
)

@Serializable
data class RecurringTransactionDto(
    val id: Long,
    val kind: String,
    val accountId: Long,
    val accountName: String,
    val categoryId: Long,
    val categoryName: String,
    val paymentMethodId: Short? = null,
    val title: String,
    val description: String? = null,
    @Serializable(with = BigDecimalStringSerializer::class) val amount: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val secondAmount: BigDecimal? = null,
    @Serializable(with = BigDecimalStringSerializer::class) val nextExecutionAmount: BigDecimal? = null,
    @Serializable(with = BigDecimalStringSerializer::class) val monthlyTotalAmount: BigDecimal? = null,
    val currency: String,
    val frequency: String,
    val intervalValue: Int,
    val firstDayOfMonth: Int? = null,
    val firstMonthOfYear: Int? = null,
    val secondDayOfMonth: Int? = null,
    val secondMonthOfYear: Int? = null,
    val endOfMonth: Boolean = false,
    @Serializable(with = BigDecimalStringSerializer::class) val firstSplitPercentage: BigDecimal? = null,
    val startDate: String,
    val endDate: String? = null,
    val nextExecutionDate: String,
    val active: Boolean,
    val completed: Boolean = false,
    val createdAt: String,
    val executions: List<RecurringExecutionDto> = emptyList()
)

@Serializable
data class CreateRecurringRequestDto(
    val kind: String = "EXPENSE",
    val accountId: Long,
    val categoryId: Long,
    val paymentMethodId: Short? = null,
    val title: String,
    val description: String? = null,
    @Serializable(with = BigDecimalStringSerializer::class) val amount: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val secondAmount: BigDecimal? = null,
    val frequency: String,
    val intervalValue: Int = 1,
    val firstDayOfMonth: Int? = null,
    val firstMonthOfYear: Int? = null,
    val secondDayOfMonth: Int? = null,
    val secondMonthOfYear: Int? = null,
    val endOfMonth: Boolean = false,
    @Serializable(with = BigDecimalStringSerializer::class) val firstSplitPercentage: BigDecimal? = null,
    val startDate: String,
    val endDate: String? = null
)

@Serializable
data class UpdateRecurringRequestDto(
    val accountId: Long,
    val categoryId: Long,
    val paymentMethodId: Short? = null,
    val title: String,
    val description: String? = null,
    @Serializable(with = BigDecimalStringSerializer::class) val amount: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val secondAmount: BigDecimal? = null,
    val frequency: String,
    val intervalValue: Int = 1,
    val firstDayOfMonth: Int? = null,
    val firstMonthOfYear: Int? = null,
    val secondDayOfMonth: Int? = null,
    val secondMonthOfYear: Int? = null,
    val endOfMonth: Boolean = false,
    @Serializable(with = BigDecimalStringSerializer::class) val firstSplitPercentage: BigDecimal? = null,
    val startDate: String? = null,
    val endDate: String? = null
)

@Serializable
data class ExecuteRecurringRequestDto(
    @Serializable(with = BigDecimalStringSerializer::class) val amount: BigDecimal? = null,
    val accountId: Long? = null,
    val paymentMethodId: Short? = null,
    val notes: String? = null
)

@Serializable
data class BalancePointDto(
    val label: String,
    val date: String,
    @Serializable(with = BigDecimalStringSerializer::class) val balance: BigDecimal
)

@Serializable
data class CategoryBreakdownItemDto(
    val categoryId: Long? = null,
    val categoryName: String,
    val colorHex: String,
    val iconName: String,
    @Serializable(with = BigDecimalStringSerializer::class) val amount: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val percentage: BigDecimal,
    val transactionCount: Int
)

@Serializable
data class PeriodComparisonItemDto(
    val label: String,
    @Serializable(with = BigDecimalStringSerializer::class) val income: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val expense: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val netBalance: BigDecimal
)

@Serializable
data class DashboardSummaryDto(
    val baseCurrency: String,
    val period: String,
    val startDate: String,
    val endDate: String,
    @Serializable(with = BigDecimalStringSerializer::class) val totalAccountsBalance: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val totalSavingsBalance: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val totalNetWorth: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val totalIncome: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val totalExpense: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val periodBalance: BigDecimal,
    val balanceEvolution: List<BalancePointDto> = emptyList(),
    val recentTransactions: List<TransactionDto> = emptyList(),
    val expensesByCategory: List<CategoryBreakdownItemDto> = emptyList(),
    val incomeVsExpenseComparison: List<PeriodComparisonItemDto> = emptyList(),
    val accounts: List<AccountDto> = emptyList(),
    val savingsGoals: List<SavingsGoalDto> = emptyList()
)

@Serializable
data class CategoryDistributionDto(
    val baseCurrency: String,
    val flowType: String,
    val startDate: String,
    val endDate: String,
    @Serializable(with = BigDecimalStringSerializer::class) val totalAmount: BigDecimal,
    val items: List<CategoryBreakdownItemDto> = emptyList()
)

@Serializable
data class IncomeExpenseReportDto(
    val baseCurrency: String,
    val granularity: String,
    val year: Int,
    @Serializable(with = BigDecimalStringSerializer::class) val totalIncome: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val totalExpense: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val netBalance: BigDecimal,
    val series: List<PeriodComparisonItemDto> = emptyList()
)

@Serializable
data class CashFlowReportDto(
    val baseCurrency: String,
    val startDate: String,
    val endDate: String,
    @Serializable(with = BigDecimalStringSerializer::class) val totalInflow: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val totalOutflow: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val netCashFlow: BigDecimal,
    val series: List<PeriodComparisonItemDto> = emptyList(),
    val balanceEvolution: List<BalancePointDto> = emptyList()
)

@Serializable
data class NotificationDto(
    val id: Long,
    val notificationType: String,
    val title: String,
    val body: String,
    val referenceEntity: String? = null,
    val referenceId: Long? = null,
    val isRead: Boolean,
    val readAt: String? = null,
    val createdAt: String
)

@Serializable
data class UnreadCountDto(
    val unreadCount: Long
)

@Serializable
data class NotificationPreferenceDto(
    val budgetAlertsEnabled: Boolean,
    val savingsAlertsEnabled: Boolean,
    val negativeBalanceAlertsEnabled: Boolean = true,
    val recurringRemindersEnabled: Boolean,
    val creditPaymentAlertsEnabled: Boolean = true,
    val weeklySummaryEnabled: Boolean,
    val monthlySummaryEnabled: Boolean,
    val emailNotificationsEnabled: Boolean,
    val pushNotificationsEnabled: Boolean,
    val recurringReminderDaysBefore: Int
)

@Serializable
data class UpdateNotificationPreferencesRequestDto(
    val budgetAlertsEnabled: Boolean,
    val savingsAlertsEnabled: Boolean,
    val negativeBalanceAlertsEnabled: Boolean = true,
    val recurringRemindersEnabled: Boolean,
    val creditPaymentAlertsEnabled: Boolean = true,
    val weeklySummaryEnabled: Boolean,
    val monthlySummaryEnabled: Boolean,
    val emailNotificationsEnabled: Boolean,
    val pushNotificationsEnabled: Boolean,
    val recurringReminderDaysBefore: Int
)

@Serializable
data class AlertCheckResultDto(
    val generatedCount: Int,
    val unreadCount: Long,
    val unreadNotifications: List<NotificationDto> = emptyList()
)
