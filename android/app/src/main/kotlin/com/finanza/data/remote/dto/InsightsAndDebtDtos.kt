package com.finanza.data.remote.dto

import com.finanza.core.network.BigDecimalStringSerializer
import kotlinx.serialization.Serializable
import java.math.BigDecimal

@Serializable
data class CalendarProjectionEventDto(
    val source: String,
    val sourceId: Long,
    val date: String,
    val title: String,
    val subtitle: String,
    val direction: String,
    @Serializable(with = BigDecimalStringSerializer::class) val amount: BigDecimal,
    val currency: String,
    @Serializable(with = BigDecimalStringSerializer::class) val amountInBaseCurrency: BigDecimal
)

@Serializable
data class DailyProjectedBalanceDto(
    val date: String,
    val label: String,
    @Serializable(with = BigDecimalStringSerializer::class) val projectedBalance: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val dayIncome: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val dayExpense: BigDecimal,
    val eventCount: Int
)

@Serializable
data class FinancialCalendarProjectionDto(
    val baseCurrency: String,
    val startDate: String,
    val endDate: String,
    val horizonDays: Int,
    @Serializable(with = BigDecimalStringSerializer::class) val currentLiquidBalance: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val upcomingIncomeTotal: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val upcomingExpenseTotal: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val committedUntilNextIncome: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val safeToSpend: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val dailySafeToSpend: BigDecimal,
    val nextIncomeDate: String? = null,
    val daysUntilNextIncome: Int,
    @Serializable(with = BigDecimalStringSerializer::class) val lowestProjectedBalance: BigDecimal,
    val lowestProjectedDate: String,
    val willDropBelowZero: Boolean,
    val events: List<CalendarProjectionEventDto> = emptyList(),
    val dailyProjection: List<DailyProjectedBalanceDto> = emptyList()
)

@Serializable
data class AntExpenseCategoryDto(
    val categoryName: String,
    val sampleMerchant: String? = null,
    val count: Int,
    @Serializable(with = BigDecimalStringSerializer::class) val totalAmount: BigDecimal
)

@Serializable
data class SmartInsightDto(
    val title: String,
    val detail: String,
    val tone: String
)

@Serializable
data class MonthlyInsightsDto(
    val baseCurrency: String,
    val year: Int,
    val month: Int,
    val monthLabel: String,
    val healthScore: Int,
    val scoreLabel: String,
    @Serializable(with = BigDecimalStringSerializer::class) val currentIncome: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val previousIncome: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val incomeDeltaPct: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val currentExpense: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val previousExpense: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val expenseDeltaPct: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val netSavings: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val savingsRatePct: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val debtToIncomePct: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val antExpenseThreshold: BigDecimal,
    val antExpenseCount: Int,
    @Serializable(with = BigDecimalStringSerializer::class) val antExpenseTotal: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val antExpenseSharePct: BigDecimal,
    val topAntCategories: List<AntExpenseCategoryDto> = emptyList(),
    val insights: List<SmartInsightDto> = emptyList()
)

@Serializable
data class CreatePersonalDebtRequestDto(
    val direction: String,
    val counterpartyName: String,
    val counterpartyPhone: String? = null,
    val concept: String,
    val currency: String = "PEN",
    @Serializable(with = BigDecimalStringSerializer::class) val amount: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val interestRatePct: BigDecimal = BigDecimal.ZERO,
    val interestPeriod: String = "NONE",
    val termCount: Int = 1,
    val termDays: Int? = null,
    val startDate: String? = null,
    val dueDate: String? = null,
    val disbursementAccountId: Long? = null,
    val notes: String? = null
)

@Serializable
data class ExtendPersonalDebtRequestDto(
    val extraPeriods: Int = 1,
    val extraDays: Int? = null,
    @Serializable(with = BigDecimalStringSerializer::class) val interestRatePct: BigDecimal? = null,
    @Serializable(with = BigDecimalStringSerializer::class) val extraInterestAmount: BigDecimal? = null,
    val newDueDate: String? = null,
    val applyOnRemaining: Boolean = false,
    val notes: String? = null
)

@Serializable
data class RecordPersonalDebtPaymentRequestDto(
    @Serializable(with = BigDecimalStringSerializer::class) val amount: BigDecimal,
    val accountId: Long? = null,
    val renewAfterPayment: Boolean = false,
    @Serializable(with = BigDecimalStringSerializer::class) val nextPeriodRatePct: BigDecimal? = null,
    val nextDueDate: String? = null,
    val notes: String? = null
)

@Serializable
data class PersonalDebtPaymentDto(
    val id: Long,
    val accountId: Long? = null,
    val accountName: String? = null,
    val transactionId: Long? = null,
    @Serializable(with = BigDecimalStringSerializer::class) val amount: BigDecimal,
    val currency: String,
    val notes: String? = null,
    val paidAt: String
)

@Serializable
data class PersonalDebtDto(
    val id: Long,
    val direction: String,
    val counterpartyName: String,
    val counterpartyPhone: String? = null,
    val concept: String,
    val currency: String,
    @Serializable(with = BigDecimalStringSerializer::class) val originalAmount: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val interestRatePct: BigDecimal = BigDecimal.ZERO,
    val interestPeriod: String = "NONE",
    val termCount: Int = 1,
    val termDays: Int? = null,
    @Serializable(with = BigDecimalStringSerializer::class) val interestAmount: BigDecimal = BigDecimal.ZERO,
    @Serializable(with = BigDecimalStringSerializer::class) val totalAmount: BigDecimal = originalAmount,
    @Serializable(with = BigDecimalStringSerializer::class) val remainingPrincipal: BigDecimal = originalAmount,
    @Serializable(with = BigDecimalStringSerializer::class) val pendingInterestAmount: BigDecimal = BigDecimal.ZERO,
    @Serializable(with = BigDecimalStringSerializer::class) val nextPeriodInterestPreview: BigDecimal = BigDecimal.ZERO,
    @Serializable(with = BigDecimalStringSerializer::class) val remainingAmount: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val paidAmount: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val progressPercentage: BigDecimal,
    val startDate: String? = null,
    val dueDate: String? = null,
    val daysUntilDue: Long? = null,
    val disbursementAccountId: Long? = null,
    val disbursementAccountName: String? = null,
    val notes: String? = null,
    val status: String,
    val createdAt: String,
    val payments: List<PersonalDebtPaymentDto> = emptyList()
)

@Serializable
data class PersonalDebtsOverviewDto(
    val baseCurrency: String,
    @Serializable(with = BigDecimalStringSerializer::class) val totalReceivable: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val totalPayable: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val netBalance: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val totalExpectedInterestReceivable: BigDecimal = BigDecimal.ZERO,
    @Serializable(with = BigDecimalStringSerializer::class) val totalExpectedInterestPayable: BigDecimal = BigDecimal.ZERO,
    val openReceivableCount: Int,
    val openPayableCount: Int,
    val settledCount: Int,
    val items: List<PersonalDebtDto> = emptyList()
)
