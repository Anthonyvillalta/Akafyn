package com.finanza.data.remote.api

import com.finanza.core.network.ApiResponseDto
import com.finanza.data.remote.dto.CreatePersonalDebtRequestDto
import com.finanza.data.remote.dto.ExtendPersonalDebtRequestDto
import com.finanza.data.remote.dto.FinancialCalendarProjectionDto
import com.finanza.data.remote.dto.MonthlyInsightsDto
import com.finanza.data.remote.dto.PersonalDebtDto
import com.finanza.data.remote.dto.PersonalDebtsOverviewDto
import com.finanza.data.remote.dto.RecordPersonalDebtPaymentRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface InsightsApi {
    @GET("reports/calendar-projection")
    suspend fun getCalendarProjection(
        @Query("days") days: Int = 30
    ): Response<ApiResponseDto<FinancialCalendarProjectionDto>>

    @GET("reports/monthly-insights")
    suspend fun getMonthlyInsights(
        @Query("year") year: Int? = null,
        @Query("month") month: Int? = null
    ): Response<ApiResponseDto<MonthlyInsightsDto>>
}

interface PersonalDebtApi {
    @GET("personal-debts")
    suspend fun getOverview(): Response<ApiResponseDto<PersonalDebtsOverviewDto>>

    @POST("personal-debts")
    suspend fun createDebt(
        @Body request: CreatePersonalDebtRequestDto
    ): Response<ApiResponseDto<PersonalDebtDto>>

    @POST("personal-debts/{id}/payments")
    suspend fun recordPayment(
        @Path("id") id: Long,
        @Body request: RecordPersonalDebtPaymentRequestDto
    ): Response<ApiResponseDto<PersonalDebtDto>>

    @POST("personal-debts/{id}/extend")
    suspend fun extendDebt(
        @Path("id") id: Long,
        @Body request: ExtendPersonalDebtRequestDto
    ): Response<ApiResponseDto<PersonalDebtDto>>

    @DELETE("personal-debts/{id}")
    suspend fun deleteDebt(@Path("id") id: Long): Response<ApiResponseDto<Unit>>
}
