package com.finanza.report.dto

import com.finanza.account.dto.AccountDto
import com.finanza.category.entity.FlowType
import com.finanza.common.util.ReportPeriod
import com.finanza.savings.dto.SavingsGoalDto
import com.finanza.transaction.dto.TransactionDto
import java.math.BigDecimal
import java.time.LocalDate

data class BalancePointDto(
    val label: String,
    val date: LocalDate,
    val balance: BigDecimal
)

data class CategoryBreakdownItemDto(
    val categoryId: Long?,
    val categoryName: String,
    val colorHex: String,
    val iconName: String,
    val amount: BigDecimal,
    val percentage: BigDecimal,
    val transactionCount: Int
)

data class PeriodComparisonItemDto(
    val label: String,
    val income: BigDecimal,
    val expense: BigDecimal,
    val netBalance: BigDecimal
)

data class DashboardSummaryDto(
    val baseCurrency: String,
    val period: ReportPeriod,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val totalAccountsBalance: BigDecimal,
    val totalSavingsBalance: BigDecimal,
    val totalNetWorth: BigDecimal,
    val totalIncome: BigDecimal,
    val totalExpense: BigDecimal,
    val periodBalance: BigDecimal,
    val balanceEvolution: List<BalancePointDto>,
    val recentTransactions: List<TransactionDto>,
    val expensesByCategory: List<CategoryBreakdownItemDto>,
    val incomeVsExpenseComparison: List<PeriodComparisonItemDto>,
    val accounts: List<AccountDto>,
    val savingsGoals: List<SavingsGoalDto>
)

data class CategoryDistributionDto(
    val baseCurrency: String,
    val flowType: FlowType,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val totalAmount: BigDecimal,
    val items: List<CategoryBreakdownItemDto>
)

data class IncomeExpenseReportDto(
    val baseCurrency: String,
    val granularity: String,
    val year: Int,
    val totalIncome: BigDecimal,
    val totalExpense: BigDecimal,
    val netBalance: BigDecimal,
    val series: List<PeriodComparisonItemDto>
)

data class CashFlowReportDto(
    val baseCurrency: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val totalInflow: BigDecimal,
    val totalOutflow: BigDecimal,
    val netCashFlow: BigDecimal,
    val series: List<PeriodComparisonItemDto>,
    val balanceEvolution: List<BalancePointDto>
)
