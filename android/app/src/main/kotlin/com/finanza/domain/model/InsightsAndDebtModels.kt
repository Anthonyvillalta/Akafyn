package com.finanza.domain.model

import java.math.BigDecimal

data class CalendarProjectionEvent(
    val source: String,
    val sourceId: Long,
    val date: String,
    val title: String,
    val subtitle: String,
    val direction: String,
    val amount: BigDecimal,
    val currency: String,
    val amountInBaseCurrency: BigDecimal
)

data class DailyProjectedBalance(
    val date: String,
    val label: String,
    val projectedBalance: BigDecimal,
    val dayIncome: BigDecimal,
    val dayExpense: BigDecimal,
    val eventCount: Int
)

data class FinancialCalendarProjection(
    val baseCurrency: String,
    val startDate: String,
    val endDate: String,
    val horizonDays: Int,
    val currentLiquidBalance: BigDecimal,
    val upcomingIncomeTotal: BigDecimal,
    val upcomingExpenseTotal: BigDecimal,
    val committedUntilNextIncome: BigDecimal,
    val safeToSpend: BigDecimal,
    val dailySafeToSpend: BigDecimal,
    val nextIncomeDate: String?,
    val daysUntilNextIncome: Int,
    val lowestProjectedBalance: BigDecimal,
    val lowestProjectedDate: String,
    val willDropBelowZero: Boolean,
    val events: List<CalendarProjectionEvent>,
    val dailyProjection: List<DailyProjectedBalance>
)

data class AntExpenseCategory(
    val categoryName: String,
    val sampleMerchant: String?,
    val count: Int,
    val totalAmount: BigDecimal
)

data class SmartInsight(
    val title: String,
    val detail: String,
    val tone: String
)

data class MonthlyInsights(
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
    val topAntCategories: List<AntExpenseCategory>,
    val insights: List<SmartInsight>
)

data class PersonalDebtPaymentItem(
    val id: Long,
    val accountId: Long?,
    val accountName: String?,
    val transactionId: Long?,
    val amount: BigDecimal,
    val currency: String,
    val notes: String?,
    val paidAt: String
)

data class PersonalDebtItem(
    val id: Long,
    val direction: String, // RECEIVABLE / PAYABLE
    val counterpartyName: String,
    val counterpartyPhone: String?,
    val concept: String,
    val currency: String,
    val originalAmount: BigDecimal,
    val interestRatePct: BigDecimal = BigDecimal.ZERO,
    val interestPeriod: String = "NONE", // NONE, FIXED, DAILY, WEEKLY, BIWEEKLY, MONTHLY
    val termCount: Int = 1,
    val termDays: Int? = null,
    val interestAmount: BigDecimal = BigDecimal.ZERO,
    val totalAmount: BigDecimal = originalAmount,
    val remainingPrincipal: BigDecimal = originalAmount,
    val pendingInterestAmount: BigDecimal = BigDecimal.ZERO,
    val nextPeriodInterestPreview: BigDecimal = BigDecimal.ZERO,
    val remainingAmount: BigDecimal,
    val paidAmount: BigDecimal,
    val progressPercentage: BigDecimal,
    val startDate: String? = null,
    val dueDate: String?,
    val daysUntilDue: Long? = null,
    val disbursementAccountId: Long? = null,
    val disbursementAccountName: String? = null,
    val notes: String?,
    val status: String, // OPEN / SETTLED
    val createdAt: String,
    val payments: List<PersonalDebtPaymentItem>
)

data class PersonalDebtsOverview(
    val baseCurrency: String,
    val totalReceivable: BigDecimal,
    val totalPayable: BigDecimal,
    val netBalance: BigDecimal,
    val totalExpectedInterestReceivable: BigDecimal = BigDecimal.ZERO,
    val totalExpectedInterestPayable: BigDecimal = BigDecimal.ZERO,
    val openReceivableCount: Int,
    val openPayableCount: Int,
    val settledCount: Int,
    val items: List<PersonalDebtItem>
)
