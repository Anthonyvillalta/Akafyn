package com.finanza.domain.repository

import com.finanza.core.common.AppResult
import com.finanza.domain.model.FinancialCalendarProjection
import com.finanza.domain.model.MonthlyInsights
import com.finanza.domain.model.PersonalDebtItem
import com.finanza.domain.model.PersonalDebtsOverview
import java.math.BigDecimal

interface InsightsRepository {
    suspend fun getCalendarProjection(days: Int = 30): AppResult<FinancialCalendarProjection>
    suspend fun getMonthlyInsights(year: Int? = null, month: Int? = null): AppResult<MonthlyInsights>
}

interface PersonalDebtRepository {
    suspend fun getOverview(): AppResult<PersonalDebtsOverview>
    suspend fun createDebt(
        direction: String,
        counterpartyName: String,
        counterpartyPhone: String?,
        concept: String,
        currency: String,
        amount: BigDecimal,
        interestRatePct: BigDecimal = BigDecimal.ZERO,
        interestPeriod: String = "NONE",
        termCount: Int = 1,
        termDays: Int? = null,
        startDate: String? = null,
        dueDate: String? = null,
        disbursementAccountId: Long? = null,
        notes: String? = null
    ): AppResult<PersonalDebtItem>
    suspend fun recordPayment(
        debtId: Long,
        amount: BigDecimal,
        accountId: Long?,
        renewAfterPayment: Boolean = false,
        nextPeriodRatePct: BigDecimal? = null,
        nextDueDate: String? = null,
        notes: String? = null
    ): AppResult<PersonalDebtItem>
    suspend fun extendDebt(
        debtId: Long,
        extraPeriods: Int = 1,
        extraDays: Int? = null,
        interestRatePct: BigDecimal? = null,
        extraInterestAmount: BigDecimal? = null,
        newDueDate: String? = null,
        applyOnRemaining: Boolean = false,
        notes: String? = null
    ): AppResult<PersonalDebtItem>
    suspend fun deleteDebt(debtId: Long): AppResult<Unit>
}
