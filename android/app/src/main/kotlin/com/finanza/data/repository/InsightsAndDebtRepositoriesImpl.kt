package com.finanza.data.repository

import com.finanza.core.common.AppResult
import com.finanza.core.common.FinancialEventsBus
import com.finanza.core.network.safeApiCall
import com.finanza.data.remote.api.InsightsApi
import com.finanza.data.remote.api.PersonalDebtApi
import com.finanza.data.remote.dto.CreatePersonalDebtRequestDto
import com.finanza.data.remote.dto.ExtendPersonalDebtRequestDto
import com.finanza.data.remote.dto.FinancialCalendarProjectionDto
import com.finanza.data.remote.dto.MonthlyInsightsDto
import com.finanza.data.remote.dto.PersonalDebtDto
import com.finanza.data.remote.dto.PersonalDebtsOverviewDto
import com.finanza.data.remote.dto.RecordPersonalDebtPaymentRequestDto
import com.finanza.domain.model.AntExpenseCategory
import com.finanza.domain.model.CalendarProjectionEvent
import com.finanza.domain.model.DailyProjectedBalance
import com.finanza.domain.model.FinancialCalendarProjection
import com.finanza.domain.model.MonthlyInsights
import com.finanza.domain.model.PersonalDebtItem
import com.finanza.domain.model.PersonalDebtPaymentItem
import com.finanza.domain.model.PersonalDebtsOverview
import com.finanza.domain.model.SmartInsight
import com.finanza.domain.repository.InsightsRepository
import com.finanza.domain.repository.PersonalDebtRepository
import kotlinx.serialization.json.Json
import java.math.BigDecimal
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InsightsRepositoryImpl @Inject constructor(
    private val insightsApi: InsightsApi,
    private val json: Json
) : InsightsRepository {

    override suspend fun getCalendarProjection(days: Int): AppResult<FinancialCalendarProjection> =
        when (val res = safeApiCall(json) { insightsApi.getCalendarProjection(days) }) {
            is AppResult.Success -> AppResult.Success(res.data.toDomain(), res.message)
            is AppResult.Error -> res
        }

    override suspend fun getMonthlyInsights(year: Int?, month: Int?): AppResult<MonthlyInsights> =
        when (val res = safeApiCall(json) { insightsApi.getMonthlyInsights(year, month) }) {
            is AppResult.Success -> AppResult.Success(res.data.toDomain(), res.message)
            is AppResult.Error -> res
        }
}

@Singleton
class PersonalDebtRepositoryImpl @Inject constructor(
    private val personalDebtApi: PersonalDebtApi,
    private val eventsBus: FinancialEventsBus,
    private val json: Json
) : PersonalDebtRepository {

    override suspend fun getOverview(): AppResult<PersonalDebtsOverview> =
        when (val res = safeApiCall(json) { personalDebtApi.getOverview() }) {
            is AppResult.Success -> AppResult.Success(res.data.toDomain(), res.message)
            is AppResult.Error -> res
        }

    override suspend fun createDebt(
        direction: String,
        counterpartyName: String,
        counterpartyPhone: String?,
        concept: String,
        currency: String,
        amount: BigDecimal,
        interestRatePct: BigDecimal,
        interestPeriod: String,
        termCount: Int,
        termDays: Int?,
        startDate: String?,
        dueDate: String?,
        disbursementAccountId: Long?,
        notes: String?
    ): AppResult<PersonalDebtItem> {
        val req = CreatePersonalDebtRequestDto(
            direction = direction,
            counterpartyName = counterpartyName.trim(),
            counterpartyPhone = counterpartyPhone?.trim()?.ifBlank { null },
            concept = concept.trim(),
            currency = currency,
            amount = amount,
            interestRatePct = interestRatePct,
            interestPeriod = interestPeriod,
            termCount = termCount,
            termDays = termDays,
            startDate = startDate?.ifBlank { null },
            dueDate = dueDate?.ifBlank { null },
            disbursementAccountId = disbursementAccountId,
            notes = notes?.trim()?.ifBlank { null }
        )
        return when (val res = safeApiCall(json) { personalDebtApi.createDebt(req) }) {
            is AppResult.Success -> {
                eventsBus.notifyDataChanged()
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }
    }

    override suspend fun recordPayment(
        debtId: Long,
        amount: BigDecimal,
        accountId: Long?,
        renewAfterPayment: Boolean,
        nextPeriodRatePct: BigDecimal?,
        nextDueDate: String?,
        notes: String?
    ): AppResult<PersonalDebtItem> {
        val req = RecordPersonalDebtPaymentRequestDto(
            amount = amount,
            accountId = accountId,
            renewAfterPayment = renewAfterPayment,
            nextPeriodRatePct = nextPeriodRatePct,
            nextDueDate = nextDueDate?.ifBlank { null },
            notes = notes?.trim()?.ifBlank { null }
        )
        return when (val res = safeApiCall(json) { personalDebtApi.recordPayment(debtId, req) }) {
            is AppResult.Success -> {
                eventsBus.notifyDataChanged()
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }
    }

    override suspend fun extendDebt(
        debtId: Long,
        extraPeriods: Int,
        extraDays: Int?,
        interestRatePct: BigDecimal?,
        extraInterestAmount: BigDecimal?,
        newDueDate: String?,
        applyOnRemaining: Boolean,
        notes: String?
    ): AppResult<PersonalDebtItem> {
        val req = ExtendPersonalDebtRequestDto(
            extraPeriods = extraPeriods,
            extraDays = extraDays,
            interestRatePct = interestRatePct,
            extraInterestAmount = extraInterestAmount,
            newDueDate = newDueDate?.ifBlank { null },
            applyOnRemaining = applyOnRemaining,
            notes = notes?.trim()?.ifBlank { null }
        )
        return when (val res = safeApiCall(json) { personalDebtApi.extendDebt(debtId, req) }) {
            is AppResult.Success -> {
                eventsBus.notifyDataChanged()
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }
    }

    override suspend fun deleteDebt(debtId: Long): AppResult<Unit> =
        when (val res = safeApiCall(json) { personalDebtApi.deleteDebt(debtId) }) {
            is AppResult.Success -> {
                eventsBus.notifyDataChanged()
                AppResult.Success(Unit, res.message)
            }
            is AppResult.Error -> res
        }
}

private fun FinancialCalendarProjectionDto.toDomain() = FinancialCalendarProjection(
    baseCurrency = baseCurrency,
    startDate = startDate,
    endDate = endDate,
    horizonDays = horizonDays,
    currentLiquidBalance = currentLiquidBalance,
    upcomingIncomeTotal = upcomingIncomeTotal,
    upcomingExpenseTotal = upcomingExpenseTotal,
    committedUntilNextIncome = committedUntilNextIncome,
    safeToSpend = safeToSpend,
    dailySafeToSpend = dailySafeToSpend,
    nextIncomeDate = nextIncomeDate,
    daysUntilNextIncome = daysUntilNextIncome,
    lowestProjectedBalance = lowestProjectedBalance,
    lowestProjectedDate = lowestProjectedDate,
    willDropBelowZero = willDropBelowZero,
    events = events.map {
        CalendarProjectionEvent(
            source = it.source,
            sourceId = it.sourceId,
            date = it.date,
            title = it.title,
            subtitle = it.subtitle,
            direction = it.direction,
            amount = it.amount,
            currency = it.currency,
            amountInBaseCurrency = it.amountInBaseCurrency
        )
    },
    dailyProjection = dailyProjection.map {
        DailyProjectedBalance(
            date = it.date,
            label = it.label,
            projectedBalance = it.projectedBalance,
            dayIncome = it.dayIncome,
            dayExpense = it.dayExpense,
            eventCount = it.eventCount
        )
    }
)

private fun MonthlyInsightsDto.toDomain() = MonthlyInsights(
    baseCurrency = baseCurrency,
    year = year,
    month = month,
    monthLabel = monthLabel,
    healthScore = healthScore,
    scoreLabel = scoreLabel,
    currentIncome = currentIncome,
    previousIncome = previousIncome,
    incomeDeltaPct = incomeDeltaPct,
    currentExpense = currentExpense,
    previousExpense = previousExpense,
    expenseDeltaPct = expenseDeltaPct,
    netSavings = netSavings,
    savingsRatePct = savingsRatePct,
    debtToIncomePct = debtToIncomePct,
    antExpenseThreshold = antExpenseThreshold,
    antExpenseCount = antExpenseCount,
    antExpenseTotal = antExpenseTotal,
    antExpenseSharePct = antExpenseSharePct,
    topAntCategories = topAntCategories.map {
        AntExpenseCategory(it.categoryName, it.sampleMerchant, it.count, it.totalAmount)
    },
    insights = insights.map { SmartInsight(it.title, it.detail, it.tone) }
)

private fun PersonalDebtDto.toDomain() = PersonalDebtItem(
    id = id,
    direction = direction,
    counterpartyName = counterpartyName,
    counterpartyPhone = counterpartyPhone,
    concept = concept,
    currency = currency,
    originalAmount = originalAmount,
    interestRatePct = interestRatePct,
    interestPeriod = interestPeriod,
    termCount = termCount,
    termDays = termDays,
    interestAmount = interestAmount,
    totalAmount = totalAmount,
    remainingPrincipal = remainingPrincipal,
    pendingInterestAmount = pendingInterestAmount,
    nextPeriodInterestPreview = nextPeriodInterestPreview,
    remainingAmount = remainingAmount,
    paidAmount = paidAmount,
    progressPercentage = progressPercentage,
    startDate = startDate,
    dueDate = dueDate,
    daysUntilDue = daysUntilDue,
    disbursementAccountId = disbursementAccountId,
    disbursementAccountName = disbursementAccountName,
    notes = notes,
    status = status,
    createdAt = createdAt,
    payments = payments.map {
        PersonalDebtPaymentItem(
            id = it.id,
            accountId = it.accountId,
            accountName = it.accountName,
            transactionId = it.transactionId,
            amount = it.amount,
            currency = it.currency,
            notes = it.notes,
            paidAt = it.paidAt
        )
    }
)

private fun PersonalDebtsOverviewDto.toDomain() = PersonalDebtsOverview(
    baseCurrency = baseCurrency,
    totalReceivable = totalReceivable,
    totalPayable = totalPayable,
    netBalance = netBalance,
    totalExpectedInterestReceivable = totalExpectedInterestReceivable,
    totalExpectedInterestPayable = totalExpectedInterestPayable,
    openReceivableCount = openReceivableCount,
    openPayableCount = openPayableCount,
    settledCount = settledCount,
    items = items.map { it.toDomain() }
)
