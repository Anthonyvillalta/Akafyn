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
        dueDate: String?,
        notes: String?
    ): AppResult<PersonalDebtItem>
    suspend fun recordPayment(
        debtId: Long,
        amount: BigDecimal,
        accountId: Long?,
        notes: String?
    ): AppResult<PersonalDebtItem>
    suspend fun deleteDebt(debtId: Long): AppResult<Unit>
}
