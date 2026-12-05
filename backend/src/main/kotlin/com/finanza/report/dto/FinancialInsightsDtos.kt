package com.finanza.report.dto

import java.math.BigDecimal
import java.time.LocalDate

enum class CalendarEventSource {
    RECURRING,
    LOAN,
    CREDIT_CARD,
    PERSONAL_DEBT
}

enum class CalendarEventDirection {
    INCOME,
    EXPENSE
}

data class CalendarProjectionEventDto(
    val source: CalendarEventSource,
    val sourceId: Long,
    val date: LocalDate,
    val title: String,
    val subtitle: String,
    val direction: CalendarEventDirection,
    val amount: BigDecimal,
    val currency: String,
    val amountInBaseCurrency: BigDecimal
)

data class DailyProjectedBalanceDto(
    val date: LocalDate,
    val label: String,
    val projectedBalance: BigDecimal,
    val dayIncome: BigDecimal,
    val dayExpense: BigDecimal,
    val eventCount: Int
)

data class FinancialCalendarProjectionDto(
    val baseCurrency: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val horizonDays: Int,
    val currentLiquidBalance: BigDecimal,
    val upcomingIncomeTotal: BigDecimal,
    val upcomingExpenseTotal: BigDecimal,
    val committedUntilNextIncome: BigDecimal,
    val safeToSpend: BigDecimal,
    val dailySafeToSpend: BigDecimal,
    val nextIncomeDate: LocalDate?,
    val daysUntilNextIncome: Int,
    val lowestProjectedBalance: BigDecimal,
    val lowestProjectedDate: LocalDate,
    val willDropBelowZero: Boolean,
    val events: List<CalendarProjectionEventDto>,
    val dailyProjection: List<DailyProjectedBalanceDto>
)

data class AntExpenseCategoryDto(
    val categoryName: String,
    val sampleMerchant: String?,
    val count: Int,
    val totalAmount: BigDecimal
)

data class SmartInsightDto(
    val title: String,
    val detail: String,
    val tone: String // POSITIVE, WARNING, INFO
)

data class MonthlyInsightsDto(
    val baseCurrency: String,
    val year: Int,
    val month: Int,
    val monthLabel: String,
    val healthScore: Int,
    val scoreLabel: String,
    val currentIncome: BigDecimal,
    val previousIncome: BigDecimal,
    val incomeDeltaPct: BigDecimal,
    val currentExpense: BigDecimal,
    val previousExpense: BigDecimal,
    val expenseDeltaPct: BigDecimal,
    val netSavings: BigDecimal,
    val savingsRatePct: BigDecimal,
    val debtToIncomePct: BigDecimal,
    val antExpenseThreshold: BigDecimal,
    val antExpenseCount: Int,
    val antExpenseTotal: BigDecimal,
    val antExpenseSharePct: BigDecimal,
    val topAntCategories: List<AntExpenseCategoryDto>,
    val insights: List<SmartInsightDto>
)
