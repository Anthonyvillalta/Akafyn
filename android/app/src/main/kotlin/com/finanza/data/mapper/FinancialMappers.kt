package com.finanza.data.mapper

import com.finanza.core.database.entity.AccountRoomEntity
import com.finanza.core.database.entity.BudgetRoomEntity
import com.finanza.core.database.entity.CategoryRoomEntity
import com.finanza.core.database.entity.NotificationRoomEntity
import com.finanza.core.database.entity.SavingsGoalRoomEntity
import com.finanza.core.database.entity.TransactionRoomEntity
import com.finanza.data.remote.dto.AccountDto
import com.finanza.data.remote.dto.AccountsSummaryDto
import com.finanza.data.remote.dto.AlertCheckResultDto
import com.finanza.data.remote.dto.BalancePointDto
import com.finanza.data.remote.dto.BudgetDto
import com.finanza.data.remote.dto.CashFlowReportDto
import com.finanza.data.remote.dto.CategoryBreakdownItemDto
import com.finanza.data.remote.dto.CategoryDistributionDto
import com.finanza.data.remote.dto.CategoryDto
import com.finanza.data.remote.dto.DashboardSummaryDto
import com.finanza.data.remote.dto.ExchangeRateDto
import com.finanza.data.remote.dto.IncomeExpenseReportDto
import com.finanza.data.remote.dto.NotificationDto
import com.finanza.data.remote.dto.NotificationPreferenceDto
import com.finanza.data.remote.dto.PaymentMethodDto
import com.finanza.data.remote.dto.PeriodComparisonItemDto
import com.finanza.data.remote.dto.RecurringTransactionDto
import com.finanza.data.remote.dto.SavingsContributionDto
import com.finanza.data.remote.dto.SavingsGoalDto
import com.finanza.data.remote.dto.TransactionDto
import com.finanza.data.remote.dto.TransferDto
import com.finanza.domain.model.Account
import com.finanza.domain.model.AccountsSummary
import com.finanza.domain.model.AlertCheckResult
import com.finanza.domain.model.BalancePoint
import com.finanza.domain.model.BudgetItem
import com.finanza.domain.model.CashFlowReport
import com.finanza.domain.model.Category
import com.finanza.domain.model.CategoryBreakdown
import com.finanza.domain.model.CategoryDistribution
import com.finanza.domain.model.DashboardSummary
import com.finanza.domain.model.ExchangeRate
import com.finanza.domain.model.IncomeExpenseReport
import com.finanza.domain.model.NotificationItem
import com.finanza.domain.model.NotificationPreferences
import com.finanza.domain.model.PaymentMethod
import com.finanza.domain.model.PeriodComparison
import com.finanza.domain.model.RecurringItem
import com.finanza.domain.model.SavingsContribution
import com.finanza.domain.model.SavingsGoal
import com.finanza.domain.model.TransactionItem
import com.finanza.domain.model.TransferItem

fun AccountDto.toDomain() = Account(
    id = id,
    name = name,
    accountType = accountType,
    institutionName = institutionName,
    currency = currency,
    initialBalance = initialBalance,
    currentBalance = currentBalance,
    allowNegative = allowNegative,
    colorHex = colorHex,
    iconName = iconName,
    status = status
)

fun AccountDto.toRoom() = AccountRoomEntity(
    id = id,
    name = name,
    accountType = accountType,
    institutionName = institutionName,
    currency = currency,
    initialBalance = initialBalance,
    currentBalance = currentBalance,
    allowNegative = allowNegative,
    colorHex = colorHex,
    iconName = iconName,
    status = status,
    updatedAt = updatedAt
)

fun AccountsSummaryDto.toDomain() = AccountsSummary(
    baseCurrency = baseCurrency,
    totalBalanceInBaseCurrency = totalBalanceInBaseCurrency,
    accounts = accounts.map { it.toDomain() }
)

fun CategoryDto.toDomain() = Category(id, name, flowType, iconName, colorHex, isSystem, active)
fun CategoryDto.toRoom() = CategoryRoomEntity(id, name, flowType, iconName, colorHex, isSystem, active)

fun PaymentMethodDto.toDomain() = PaymentMethod(id, code, name)
fun ExchangeRateDto.toDomain() = ExchangeRate(id, baseCurrency, targetCurrency, rate, source)

fun TransactionDto.toDomain() = TransactionItem(
    id = id,
    referenceCode = referenceCode,
    typeCode = typeCode,
    typeName = typeName,
    balanceSign = balanceSign,
    accountId = accountId,
    accountName = accountName,
    categoryId = categoryId,
    categoryName = categoryName,
    categoryColorHex = categoryColorHex,
    paymentMethodId = paymentMethodId,
    paymentMethodName = paymentMethodName,
    transferId = transferId,
    amount = amount,
    currency = currency,
    baseAmount = baseAmount,
    description = description,
    sourceOrMerchant = sourceOrMerchant,
    notes = notes,
    hasReceipt = hasReceipt,
    transactionDate = transactionDate,
    status = status,
    voidReason = voidReason
)

fun TransactionDto.toRoom() = TransactionRoomEntity(
    id = id,
    referenceCode = referenceCode,
    typeCode = typeCode,
    typeName = typeName,
    balanceSign = balanceSign,
    accountId = accountId,
    accountName = accountName,
    categoryId = categoryId,
    categoryName = categoryName,
    categoryColorHex = categoryColorHex,
    categoryIconName = categoryIconName,
    paymentMethodId = paymentMethodId,
    paymentMethodName = paymentMethodName,
    amount = amount,
    currency = currency,
    baseAmount = baseAmount,
    description = description,
    sourceOrMerchant = sourceOrMerchant,
    notes = notes,
    hasReceipt = hasReceipt,
    transactionDate = transactionDate,
    status = status
)

fun TransferDto.toDomain() = TransferItem(
    id = id,
    transferGroupId = transferGroupId,
    sourceAccountId = sourceAccountId,
    sourceAccountName = sourceAccountName,
    destinationAccountId = destinationAccountId,
    destinationAccountName = destinationAccountName,
    sourceAmount = sourceAmount,
    sourceCurrency = sourceCurrency,
    destinationAmount = destinationAmount,
    destinationCurrency = destinationCurrency,
    exchangeRate = exchangeRate,
    description = description,
    transferDate = transferDate,
    status = status
)

fun BudgetDto.toDomain() = BudgetItem(
    id = id,
    name = name,
    categoryId = categoryId,
    categoryName = categoryName,
    periodType = periodType,
    budgetedAmount = budgetedAmount,
    spentAmount = spentAmount,
    remainingAmount = remainingAmount,
    percentageUsed = percentageUsed,
    alertLevel = alertLevel,
    currency = currency,
    startDate = startDate,
    endDate = endDate,
    status = status
)

fun BudgetDto.toRoom() = BudgetRoomEntity(
    id = id,
    name = name,
    categoryId = categoryId,
    categoryName = categoryName,
    periodType = periodType,
    budgetedAmount = budgetedAmount,
    spentAmount = spentAmount,
    remainingAmount = remainingAmount,
    percentageUsed = percentageUsed,
    alertLevel = alertLevel,
    currency = currency,
    startDate = startDate,
    endDate = endDate,
    status = status
)

fun SavingsGoalDto.toDomain() = SavingsGoal(
    id = id,
    name = name,
    linkedAccountId = linkedAccountId,
    linkedAccountName = linkedAccountName,
    targetAmount = targetAmount,
    currentAmount = currentAmount,
    remainingAmount = remainingAmount,
    progressPercentage = progressPercentage,
    currency = currency,
    targetDate = targetDate,
    colorHex = colorHex,
    status = status
)

fun SavingsGoalDto.toRoom() = SavingsGoalRoomEntity(
    id = id,
    name = name,
    linkedAccountId = linkedAccountId,
    linkedAccountName = linkedAccountName,
    targetAmount = targetAmount,
    currentAmount = currentAmount,
    remainingAmount = remainingAmount,
    progressPercentage = progressPercentage,
    currency = currency,
    targetDate = targetDate,
    iconName = iconName,
    colorHex = colorHex,
    status = status
)

fun SavingsContributionDto.toDomain() = SavingsContribution(
    id = id,
    accountName = accountName,
    movementKind = movementKind,
    amount = amount,
    notes = notes,
    contributedAt = contributedAt
)

fun RecurringTransactionDto.toDomain() = RecurringItem(
    id = id,
    kind = kind,
    accountId = accountId,
    accountName = accountName,
    categoryId = categoryId,
    categoryName = categoryName,
    title = title,
    amount = amount,
    currency = currency,
    frequency = frequency,
    intervalValue = intervalValue,
    startDate = startDate,
    endDate = endDate,
    nextExecutionDate = nextExecutionDate,
    active = active,
    completed = completed,
    secondAmount = secondAmount,
    nextExecutionAmount = nextExecutionAmount ?: amount,
    monthlyTotalAmount = monthlyTotalAmount ?: if (frequency == "SEMI_MONTHLY" || frequency == "SEMI_ANNUAL") amount.add(secondAmount ?: amount) else amount,
    firstDayOfMonth = firstDayOfMonth,
    firstMonthOfYear = firstMonthOfYear,
    secondDayOfMonth = secondDayOfMonth,
    secondMonthOfYear = secondMonthOfYear,
    endOfMonth = endOfMonth,
    firstSplitPercentage = firstSplitPercentage
)

fun BalancePointDto.toDomain() = BalancePoint(label, date, balance)
fun CategoryBreakdownItemDto.toDomain() = CategoryBreakdown(categoryId, categoryName, colorHex, amount, percentage, transactionCount)
fun PeriodComparisonItemDto.toDomain() = PeriodComparison(label, income, expense, netBalance)

fun DashboardSummaryDto.toDomain() = DashboardSummary(
    baseCurrency = baseCurrency,
    period = period,
    startDate = startDate,
    endDate = endDate,
    totalAccountsBalance = totalAccountsBalance,
    totalSavingsBalance = totalSavingsBalance,
    totalNetWorth = totalNetWorth,
    totalIncome = totalIncome,
    totalExpense = totalExpense,
    periodBalance = periodBalance,
    balanceEvolution = balanceEvolution.map { it.toDomain() },
    recentTransactions = recentTransactions.map { it.toDomain() },
    expensesByCategory = expensesByCategory.map { it.toDomain() },
    incomeVsExpenseComparison = incomeVsExpenseComparison.map { it.toDomain() },
    accounts = accounts.map { it.toDomain() },
    savingsGoals = savingsGoals.map { it.toDomain() }
)

fun IncomeExpenseReportDto.toDomain() = IncomeExpenseReport(
    baseCurrency = baseCurrency,
    granularity = granularity,
    year = year,
    totalIncome = totalIncome,
    totalExpense = totalExpense,
    netBalance = netBalance,
    series = series.map { it.toDomain() }
)

fun CategoryDistributionDto.toDomain() = CategoryDistribution(
    baseCurrency = baseCurrency,
    flowType = flowType,
    totalAmount = totalAmount,
    items = items.map { it.toDomain() }
)

fun CashFlowReportDto.toDomain() = CashFlowReport(
    baseCurrency = baseCurrency,
    totalInflow = totalInflow,
    totalOutflow = totalOutflow,
    netCashFlow = netCashFlow,
    series = series.map { it.toDomain() },
    balanceEvolution = balanceEvolution.map { it.toDomain() }
)

fun NotificationDto.toDomain() = NotificationItem(id, notificationType, title, body, isRead, createdAt)
fun NotificationDto.toRoom() = NotificationRoomEntity(id, notificationType, title, body, referenceEntity, referenceId, isRead, createdAt)

fun NotificationPreferenceDto.toDomain() = NotificationPreferences(
    budgetAlertsEnabled = budgetAlertsEnabled,
    savingsAlertsEnabled = savingsAlertsEnabled,
    recurringRemindersEnabled = recurringRemindersEnabled,
    weeklySummaryEnabled = weeklySummaryEnabled,
    monthlySummaryEnabled = monthlySummaryEnabled,
    emailNotificationsEnabled = emailNotificationsEnabled,
    pushNotificationsEnabled = pushNotificationsEnabled,
    recurringReminderDaysBefore = recurringReminderDaysBefore,
    negativeBalanceAlertsEnabled = negativeBalanceAlertsEnabled,
    creditPaymentAlertsEnabled = creditPaymentAlertsEnabled
)

fun AlertCheckResultDto.toDomain() = AlertCheckResult(
    generatedCount = generatedCount,
    unreadCount = unreadCount,
    unreadNotifications = unreadNotifications.map { it.toDomain() }
)
