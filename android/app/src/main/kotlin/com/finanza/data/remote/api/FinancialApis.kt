package com.finanza.data.remote.api

import com.finanza.core.network.ApiResponseDto
import com.finanza.core.network.PageResponseDto
import com.finanza.data.remote.dto.AccountDto
import com.finanza.data.remote.dto.AccountsSummaryDto
import com.finanza.data.remote.dto.AlertCheckResultDto
import com.finanza.data.remote.dto.BudgetDto
import com.finanza.data.remote.dto.CashFlowReportDto
import com.finanza.data.remote.dto.CategoryDistributionDto
import com.finanza.data.remote.dto.CategoryDto
import com.finanza.data.remote.dto.CreateAccountRequestDto
import com.finanza.data.remote.dto.CreateBudgetRequestDto
import com.finanza.data.remote.dto.CreateCategoryRequestDto
import com.finanza.data.remote.dto.CreateRecurringRequestDto
import com.finanza.data.remote.dto.CreateSavingsGoalRequestDto
import com.finanza.data.remote.dto.CreateTransactionRequestDto
import com.finanza.data.remote.dto.CreateTransferRequestDto
import com.finanza.data.remote.dto.DashboardSummaryDto
import com.finanza.data.remote.dto.ExchangeRateDto
import com.finanza.data.remote.dto.ExecuteRecurringRequestDto
import com.finanza.data.remote.dto.IncomeExpenseReportDto
import com.finanza.data.remote.dto.NotificationDto
import com.finanza.data.remote.dto.NotificationPreferenceDto
import com.finanza.data.remote.dto.PaymentMethodDto
import com.finanza.data.remote.dto.RecurringTransactionDto
import com.finanza.data.remote.dto.SavingsContributionDto
import com.finanza.data.remote.dto.SavingsGoalDto
import com.finanza.data.remote.dto.SavingsMovementRequestDto
import com.finanza.data.remote.dto.TransactionDto
import com.finanza.data.remote.dto.TransferDto
import com.finanza.data.remote.dto.UnreadCountDto
import com.finanza.data.remote.dto.UpdateAccountRequestDto
import com.finanza.data.remote.dto.UpdateNotificationPreferencesRequestDto
import com.finanza.data.remote.dto.UpdateRecurringRequestDto
import com.finanza.data.remote.dto.UpdateTransactionRequestDto
import com.finanza.data.remote.dto.VoidReasonRequestDto
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

interface AccountApi {
    @GET("accounts")
    suspend fun listAccounts(@Query("includeInactive") includeInactive: Boolean = false): Response<ApiResponseDto<AccountsSummaryDto>>

    @POST("accounts")
    suspend fun createAccount(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: CreateAccountRequestDto
    ): Response<ApiResponseDto<AccountDto>>

    @PUT("accounts/{id}")
    suspend fun updateAccount(@Path("id") id: Long, @Body request: UpdateAccountRequestDto): Response<ApiResponseDto<AccountDto>>

    @DELETE("accounts/{id}")
    suspend fun deactivateAccount(@Path("id") id: Long): Response<ApiResponseDto<AccountDto>>

    @PATCH("accounts/{id}/activate")
    suspend fun activateAccount(@Path("id") id: Long): Response<ApiResponseDto<AccountDto>>
}

interface CategoryApi {
    @GET("categories")
    suspend fun listCategories(
        @Query("flowType") flowType: String? = null,
        @Query("includeInactive") includeInactive: Boolean = false
    ): Response<ApiResponseDto<List<CategoryDto>>>

    @POST("categories")
    suspend fun createCategory(@Body request: CreateCategoryRequestDto): Response<ApiResponseDto<CategoryDto>>

    @DELETE("categories/{id}")
    suspend fun deactivateCategory(@Path("id") id: Long): Response<ApiResponseDto<Unit>>
}

interface CatalogApi {
    @GET("catalogs/payment-methods")
    suspend fun getPaymentMethods(): Response<ApiResponseDto<List<PaymentMethodDto>>>

    @GET("currencies/exchange-rates")
    suspend fun getExchangeRates(): Response<ApiResponseDto<List<ExchangeRateDto>>>
}

interface TransactionApi {
    @GET("transactions")
    suspend fun listTransactions(
        @Query("accountId") accountId: Long? = null,
        @Query("categoryId") categoryId: Long? = null,
        @Query("types") types: List<String>? = null,
        @Query("status") status: String? = null,
        @Query("from") from: String? = null,
        @Query("to") to: String? = null,
        @Query("search") search: String? = null,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20,
        @Query("sortBy") sortBy: String = "transactionDate",
        @Query("sortDir") sortDir: String = "DESC"
    ): Response<ApiResponseDto<PageResponseDto<TransactionDto>>>

    @POST("transactions")
    suspend fun createTransaction(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: CreateTransactionRequestDto
    ): Response<ApiResponseDto<TransactionDto>>

    @GET("transactions/{id}")
    suspend fun getTransaction(@Path("id") id: Long): Response<ApiResponseDto<TransactionDto>>

    @PUT("transactions/{id}")
    suspend fun updateTransaction(
        @Path("id") id: Long,
        @Body request: UpdateTransactionRequestDto
    ): Response<ApiResponseDto<TransactionDto>>

    @POST("transactions/{id}/void")
    suspend fun voidTransaction(
        @Path("id") id: Long,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: VoidReasonRequestDto
    ): Response<ApiResponseDto<TransactionDto>>

    @Multipart
    @POST("transactions/{id}/receipt")
    suspend fun uploadReceipt(
        @Path("id") id: Long,
        @Part file: MultipartBody.Part
    ): Response<ApiResponseDto<TransactionDto>>
}

interface TransferApi {
    @POST("transfers")
    suspend fun createTransfer(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: CreateTransferRequestDto
    ): Response<ApiResponseDto<TransferDto>>

    @GET("transfers")
    suspend fun listTransfers(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20
    ): Response<ApiResponseDto<PageResponseDto<TransferDto>>>

    @POST("transfers/{id}/void")
    suspend fun voidTransfer(
        @Path("id") id: Long,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: VoidReasonRequestDto
    ): Response<ApiResponseDto<TransferDto>>
}

interface BudgetApi {
    @GET("budgets")
    suspend fun listActive(): Response<ApiResponseDto<List<BudgetDto>>>

    @GET("budgets/history")
    suspend fun listHistory(): Response<ApiResponseDto<List<BudgetDto>>>

    @POST("budgets")
    suspend fun create(@Body request: CreateBudgetRequestDto): Response<ApiResponseDto<BudgetDto>>

    @DELETE("budgets/{id}")
    suspend fun archive(@Path("id") id: Long): Response<ApiResponseDto<Unit>>
}

interface SavingsApi {
    @GET("savings-goals")
    suspend fun listGoals(): Response<ApiResponseDto<List<SavingsGoalDto>>>

    @POST("savings-goals")
    suspend fun createGoal(@Body request: CreateSavingsGoalRequestDto): Response<ApiResponseDto<SavingsGoalDto>>

    @POST("savings-goals/{id}/contributions")
    suspend fun contribute(
        @Path("id") goalId: Long,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: SavingsMovementRequestDto
    ): Response<ApiResponseDto<SavingsGoalDto>>

    @POST("savings-goals/{id}/withdrawals")
    suspend fun withdraw(
        @Path("id") goalId: Long,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: SavingsMovementRequestDto
    ): Response<ApiResponseDto<SavingsGoalDto>>

    @PATCH("savings-goals/{id}/complete")
    suspend fun complete(@Path("id") goalId: Long): Response<ApiResponseDto<SavingsGoalDto>>

    @GET("savings-goals/{id}/contributions")
    suspend fun listContributions(
        @Path("id") goalId: Long,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20
    ): Response<ApiResponseDto<PageResponseDto<SavingsContributionDto>>>
}

interface RecurringApi {
    @GET("recurring-transactions")
    suspend fun list(): Response<ApiResponseDto<List<RecurringTransactionDto>>>

    @POST("recurring-transactions")
    suspend fun create(@Body request: CreateRecurringRequestDto): Response<ApiResponseDto<RecurringTransactionDto>>

    @PUT("recurring-transactions/{id}")
    suspend fun update(@Path("id") id: Long, @Body request: UpdateRecurringRequestDto): Response<ApiResponseDto<RecurringTransactionDto>>

    @PATCH("recurring-transactions/{id}/pause")
    suspend fun pause(@Path("id") id: Long): Response<ApiResponseDto<RecurringTransactionDto>>

    @PATCH("recurring-transactions/{id}/resume")
    suspend fun resume(@Path("id") id: Long): Response<ApiResponseDto<RecurringTransactionDto>>

    @POST("recurring-transactions/{id}/execute-now")
    suspend fun executeNow(
        @Path("id") id: Long,
        @Body request: ExecuteRecurringRequestDto = ExecuteRecurringRequestDto()
    ): Response<ApiResponseDto<RecurringTransactionDto>>
}

interface ReportApi {
    @GET("reports/dashboard")
    suspend fun getDashboard(
        @Query("period") period: String,
        @Query("startDate") startDate: String? = null,
        @Query("endDate") endDate: String? = null
    ): Response<ApiResponseDto<DashboardSummaryDto>>

    @GET("reports/income-expenses")
    suspend fun getIncomeExpenses(
        @Query("year") year: Int,
        @Query("granularity") granularity: String
    ): Response<ApiResponseDto<IncomeExpenseReportDto>>

    @GET("reports/categories")
    suspend fun getCategoryDistribution(
        @Query("flowType") flowType: String,
        @Query("period") period: String,
        @Query("startDate") startDate: String? = null,
        @Query("endDate") endDate: String? = null
    ): Response<ApiResponseDto<CategoryDistributionDto>>

    @GET("reports/cash-flow")
    suspend fun getCashFlow(
        @Query("period") period: String,
        @Query("startDate") startDate: String? = null,
        @Query("endDate") endDate: String? = null
    ): Response<ApiResponseDto<CashFlowReportDto>>

    @Streaming
    @GET("reports/export/pdf")
    suspend fun exportPdf(
        @Query("period") period: String,
        @Query("startDate") startDate: String? = null,
        @Query("endDate") endDate: String? = null
    ): Response<ResponseBody>

    @Streaming
    @GET("reports/export/excel")
    suspend fun exportExcel(
        @Query("period") period: String,
        @Query("startDate") startDate: String? = null,
        @Query("endDate") endDate: String? = null
    ): Response<ResponseBody>
}

interface NotificationApi {
    @GET("notifications")
    suspend fun list(
        @Query("unreadOnly") unreadOnly: Boolean = false,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 30
    ): Response<ApiResponseDto<PageResponseDto<NotificationDto>>>

    @GET("notifications/unread-count")
    suspend fun unreadCount(): Response<ApiResponseDto<UnreadCountDto>>

    @PATCH("notifications/{id}/read")
    suspend fun markAsRead(@Path("id") id: Long): Response<ApiResponseDto<NotificationDto>>

    @PATCH("notifications/read-all")
    suspend fun markAllRead(): Response<ApiResponseDto<Map<String, Int>>>

    @GET("notifications/preferences")
    suspend fun getPreferences(): Response<ApiResponseDto<NotificationPreferenceDto>>

    @PUT("notifications/preferences")
    suspend fun updatePreferences(@Body request: UpdateNotificationPreferencesRequestDto): Response<ApiResponseDto<NotificationPreferenceDto>>

    @POST("notifications/check-alerts")
    suspend fun checkAlertsNow(): Response<ApiResponseDto<AlertCheckResultDto>>
}
