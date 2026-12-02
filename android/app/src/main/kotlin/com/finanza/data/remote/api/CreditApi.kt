package com.finanza.data.remote.api

import com.finanza.core.network.ApiResponseDto
import com.finanza.data.remote.dto.CardPurchaseSimulationDto
import com.finanza.data.remote.dto.CreateCardPurchaseRequestDto
import com.finanza.data.remote.dto.CreateCreditCardRequestDto
import com.finanza.data.remote.dto.CreateLoanRequestDto
import com.finanza.data.remote.dto.CreditCardDto
import com.finanza.data.remote.dto.CreditsOverviewDto
import com.finanza.data.remote.dto.LoanDto
import com.finanza.data.remote.dto.PayCreditCardRequestDto
import com.finanza.data.remote.dto.PayLoanRequestDto
import com.finanza.data.remote.dto.SimulateCardPurchaseRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface CreditApi {
    @GET("credits/overview")
    suspend fun getOverview(): Response<ApiResponseDto<CreditsOverviewDto>>

    @POST("loans")
    suspend fun createLoan(@Body request: CreateLoanRequestDto): Response<ApiResponseDto<LoanDto>>

    @PUT("loans/{id}")
    suspend fun updateLoan(
        @Path("id") id: Long,
        @Body request: CreateLoanRequestDto
    ): Response<ApiResponseDto<LoanDto>>

    @POST("loans/{id}/payments")
    suspend fun payLoan(
        @Path("id") id: Long,
        @Body request: PayLoanRequestDto
    ): Response<ApiResponseDto<LoanDto>>

    @DELETE("loans/{id}")
    suspend fun deleteLoan(@Path("id") id: Long): Response<ApiResponseDto<Unit>>

    @POST("credit-cards")
    suspend fun createCreditCard(@Body request: CreateCreditCardRequestDto): Response<ApiResponseDto<CreditCardDto>>

    @POST("credit-cards/{id}/purchases")
    suspend fun registerCardPurchase(
        @Path("id") id: Long,
        @Body request: CreateCardPurchaseRequestDto
    ): Response<ApiResponseDto<CreditCardDto>>

    @POST("credit-cards/{id}/simulate-purchase")
    suspend fun simulateCardPurchase(
        @Path("id") id: Long,
        @Body request: SimulateCardPurchaseRequestDto
    ): Response<ApiResponseDto<CardPurchaseSimulationDto>>

    @POST("credit-cards/{id}/payments")
    suspend fun payCreditCard(
        @Path("id") id: Long,
        @Body request: PayCreditCardRequestDto
    ): Response<ApiResponseDto<CreditCardDto>>

    @DELETE("credit-cards/{id}")
    suspend fun deleteCreditCard(@Path("id") id: Long): Response<ApiResponseDto<Unit>>
}
