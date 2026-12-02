package com.finanza.data.repository

import android.content.Context
import android.net.Uri
import com.finanza.core.common.AppResult
import com.finanza.core.common.FinancialEventsBus
import com.finanza.core.database.FinanzaDatabase
import com.finanza.core.network.safeApiCall
import com.finanza.data.mapper.toDomain
import com.finanza.data.mapper.toRoom
import com.finanza.data.remote.api.AccountApi
import com.finanza.data.remote.api.BudgetApi
import com.finanza.data.remote.api.CatalogApi
import com.finanza.data.remote.api.CategoryApi
import com.finanza.data.remote.api.NotificationApi
import com.finanza.data.remote.api.RecurringApi
import com.finanza.data.remote.api.ReportApi
import com.finanza.data.remote.api.SavingsApi
import com.finanza.data.remote.api.TransactionApi
import com.finanza.data.remote.api.TransferApi
import com.finanza.data.remote.dto.CreateAccountRequestDto
import com.finanza.data.remote.dto.CreateBudgetRequestDto
import com.finanza.data.remote.dto.CreateCategoryRequestDto
import com.finanza.data.remote.dto.CreateRecurringRequestDto
import com.finanza.data.remote.dto.CreateSavingsGoalRequestDto
import com.finanza.data.remote.dto.CreateTransactionRequestDto
import com.finanza.data.remote.dto.CreateTransferRequestDto
import com.finanza.data.remote.dto.ExecuteRecurringRequestDto
import com.finanza.data.remote.dto.SavingsMovementRequestDto
import com.finanza.data.remote.dto.UpdateAccountRequestDto
import com.finanza.data.remote.dto.UpdateNotificationPreferencesRequestDto
import com.finanza.data.remote.dto.UpdateRecurringRequestDto
import com.finanza.data.remote.dto.VoidReasonRequestDto
import com.finanza.domain.model.Account
import com.finanza.domain.model.AccountsSummary
import com.finanza.domain.model.AlertCheckResult
import com.finanza.domain.model.BudgetItem
import com.finanza.domain.model.CashFlowReport
import com.finanza.domain.model.Category
import com.finanza.domain.model.CategoryDistribution
import com.finanza.domain.model.DashboardSummary
import com.finanza.domain.model.ExchangeRate
import com.finanza.domain.model.IncomeExpenseReport
import com.finanza.domain.model.NotificationItem
import com.finanza.domain.model.NotificationPreferences
import com.finanza.domain.model.PagedData
import com.finanza.domain.model.PaymentMethod
import com.finanza.domain.model.RecurringItem
import com.finanza.domain.model.ReportPeriodOption
import com.finanza.domain.model.SavingsContribution
import com.finanza.domain.model.SavingsGoal
import com.finanza.domain.model.TransactionItem
import com.finanza.domain.model.TransferItem
import com.finanza.domain.repository.AccountRepository
import com.finanza.domain.repository.BudgetRepository
import com.finanza.domain.repository.CategoryRepository
import com.finanza.domain.repository.NotificationRepository
import com.finanza.domain.repository.RecurringRepository
import com.finanza.domain.repository.ReportRepository
import com.finanza.domain.repository.SavingsRepository
import com.finanza.domain.repository.TransactionRepository
import com.finanza.domain.repository.TransferRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import java.io.File
import java.math.BigDecimal
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AccountRepositoryImpl @Inject constructor(
    private val accountApi: AccountApi,
    private val database: FinanzaDatabase,
    private val eventsBus: FinancialEventsBus,
    private val json: Json
) : AccountRepository {

    override suspend fun listAccounts(includeInactive: Boolean): AppResult<AccountsSummary> =
        when (val res = safeApiCall(json) { accountApi.listAccounts(includeInactive) }) {
            is AppResult.Success -> {
                database.accountDao().upsertAll(res.data.accounts.map { it.toRoom() })
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }

    override suspend fun createAccount(
        name: String,
        accountType: String,
        institutionName: String?,
        currency: String,
        initialBalance: BigDecimal,
        allowNegative: Boolean,
        colorHex: String
    ): AppResult<Account> {
        val req = CreateAccountRequestDto(name, accountType, institutionName, currency, initialBalance, allowNegative, colorHex)
        return when (val res = safeApiCall(json) { accountApi.createAccount(UUID.randomUUID().toString(), req) }) {
            is AppResult.Success -> {
                database.accountDao().upsertAll(listOf(res.data.toRoom()))
                eventsBus.notifyDataChanged()
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }
    }

    override suspend fun updateAccount(
        id: Long,
        name: String,
        accountType: String,
        institutionName: String?,
        allowNegative: Boolean,
        colorHex: String
    ): AppResult<Account> {
        val req = UpdateAccountRequestDto(name, accountType, institutionName, allowNegative, colorHex)
        return when (val res = safeApiCall(json) { accountApi.updateAccount(id, req) }) {
            is AppResult.Success -> {
                database.accountDao().upsertAll(listOf(res.data.toRoom()))
                eventsBus.notifyDataChanged()
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }
    }

    override suspend fun deactivateAccount(id: Long): AppResult<Account> =
        when (val res = safeApiCall(json) { accountApi.deactivateAccount(id) }) {
            is AppResult.Success -> {
                database.accountDao().upsertAll(listOf(res.data.toRoom()))
                eventsBus.notifyDataChanged()
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }

    override suspend fun activateAccount(id: Long): AppResult<Account> =
        when (val res = safeApiCall(json) { accountApi.activateAccount(id) }) {
            is AppResult.Success -> {
                database.accountDao().upsertAll(listOf(res.data.toRoom()))
                eventsBus.notifyDataChanged()
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }
}

@Singleton
class CategoryRepositoryImpl @Inject constructor(
    private val categoryApi: CategoryApi,
    private val catalogApi: CatalogApi,
    private val database: FinanzaDatabase,
    private val eventsBus: FinancialEventsBus,
    private val json: Json
) : CategoryRepository {

    override suspend fun listCategories(flowType: String?, includeInactive: Boolean): AppResult<List<Category>> =
        when (val res = safeApiCall(json) { categoryApi.listCategories(flowType, includeInactive) }) {
            is AppResult.Success -> {
                database.categoryDao().upsertAll(res.data.map { it.toRoom() })
                AppResult.Success(res.data.map { it.toDomain() }, res.message)
            }
            is AppResult.Error -> res
        }

    override suspend fun createCategory(name: String, flowType: String, colorHex: String): AppResult<Category> =
        when (val res = safeApiCall(json) { categoryApi.createCategory(CreateCategoryRequestDto(name, flowType, colorHex = colorHex)) }) {
            is AppResult.Success -> {
                database.categoryDao().upsertAll(listOf(res.data.toRoom()))
                eventsBus.notifyDataChanged()
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }

    override suspend fun deactivateCategory(id: Long): AppResult<Unit> =
        safeApiCall(json) { categoryApi.deactivateCategory(id) }.also {
            if (it is AppResult.Success) eventsBus.notifyDataChanged()
        }

    override suspend fun getPaymentMethods(): AppResult<List<PaymentMethod>> =
        when (val res = safeApiCall(json) { catalogApi.getPaymentMethods() }) {
            is AppResult.Success -> AppResult.Success(res.data.map { it.toDomain() }, res.message)
            is AppResult.Error -> res
        }

    override suspend fun getExchangeRates(): AppResult<List<ExchangeRate>> =
        when (val res = safeApiCall(json) { catalogApi.getExchangeRates() }) {
            is AppResult.Success -> AppResult.Success(res.data.map { it.toDomain() }, res.message)
            is AppResult.Error -> res
        }
}

@Singleton
class TransactionRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val transactionApi: TransactionApi,
    private val database: FinanzaDatabase,
    private val eventsBus: FinancialEventsBus,
    private val json: Json
) : TransactionRepository {

    override suspend fun listTransactions(
        accountId: Long?,
        categoryId: Long?,
        types: List<String>?,
        status: String?,
        search: String?,
        page: Int,
        size: Int
    ): AppResult<PagedData<TransactionItem>> =
        when (val res = safeApiCall(json) {
            transactionApi.listTransactions(accountId, categoryId, types, status, search = search, page = page, size = size)
        }) {
            is AppResult.Success -> {
                if (page == 0 && search.isNullOrBlank()) {
                    database.transactionDao().upsertAll(res.data.content.map { it.toRoom() })
                }
                AppResult.Success(
                    PagedData(
                        items = res.data.content.map { it.toDomain() },
                        page = res.data.page,
                        totalPages = res.data.totalPages,
                        totalElements = res.data.totalElements,
                        hasNext = res.data.hasNext
                    ),
                    res.message
                )
            }
            is AppResult.Error -> res
        }

    override suspend fun getTransaction(id: Long): AppResult<TransactionItem> =
        when (val res = safeApiCall(json) { transactionApi.getTransaction(id) }) {
            is AppResult.Success -> AppResult.Success(res.data.toDomain(), res.message)
            is AppResult.Error -> res
        }

    override suspend fun createTransaction(
        kind: String,
        accountId: Long,
        categoryId: Long,
        paymentMethodId: Short?,
        amount: BigDecimal,
        description: String,
        sourceOrMerchant: String?,
        notes: String?,
        transactionDateIso: String?
    ): AppResult<TransactionItem> {
        val req = CreateTransactionRequestDto(
            kind = kind,
            accountId = accountId,
            categoryId = categoryId,
            paymentMethodId = paymentMethodId,
            amount = amount,
            description = description,
            sourceOrMerchant = sourceOrMerchant,
            notes = notes,
            transactionDate = transactionDateIso
        )
        return when (val res = safeApiCall(json) {
            transactionApi.createTransaction(UUID.randomUUID().toString(), req)
        }) {
            is AppResult.Success -> {
                database.transactionDao().upsertAll(listOf(res.data.toRoom()))
                eventsBus.notifyDataChanged()
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }
    }

    override suspend fun voidTransaction(id: Long, reason: String): AppResult<TransactionItem> =
        when (val res = safeApiCall(json) {
            transactionApi.voidTransaction(id, UUID.randomUUID().toString(), VoidReasonRequestDto(reason))
        }) {
            is AppResult.Success -> {
                database.transactionDao().upsertAll(listOf(res.data.toRoom()))
                eventsBus.notifyDataChanged()
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }

    override suspend fun uploadReceipt(id: Long, fileUri: Uri): AppResult<TransactionItem> {
        val mime = context.contentResolver.getType(fileUri) ?: "image/jpeg"
        val bytes = withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(fileUri)?.use { it.readBytes() }
        } ?: return AppResult.Error("No se pudo leer el archivo seleccionado")

        val reqBody = bytes.toRequestBody(mime.toMediaTypeOrNull())
        val ext = when {
            mime.contains("pdf") -> "pdf"
            mime.contains("png") -> "png"
            mime.contains("webp") -> "webp"
            else -> "jpg"
        }
        val part = MultipartBody.Part.createFormData("file", "comprobante.$ext", reqBody)
        return when (val res = safeApiCall(json) { transactionApi.uploadReceipt(id, part) }) {
            is AppResult.Success -> {
                eventsBus.notifyDataChanged()
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }
    }
}

@Singleton
class TransferRepositoryImpl @Inject constructor(
    private val transferApi: TransferApi,
    private val eventsBus: FinancialEventsBus,
    private val json: Json
) : TransferRepository {

    override suspend fun executeTransfer(
        sourceAccountId: Long,
        destinationAccountId: Long,
        amount: BigDecimal,
        exchangeRate: BigDecimal?,
        description: String?
    ): AppResult<TransferItem> {
        val req = CreateTransferRequestDto(sourceAccountId, destinationAccountId, amount, exchangeRate, description)
        return when (val res = safeApiCall(json) {
            transferApi.createTransfer(UUID.randomUUID().toString(), req)
        }) {
            is AppResult.Success -> {
                eventsBus.notifyDataChanged()
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }
    }

    override suspend fun listTransfers(page: Int, size: Int): AppResult<PagedData<TransferItem>> =
        when (val res = safeApiCall(json) { transferApi.listTransfers(page, size) }) {
            is AppResult.Success -> AppResult.Success(
                PagedData(
                    items = res.data.content.map { it.toDomain() },
                    page = res.data.page,
                    totalPages = res.data.totalPages,
                    totalElements = res.data.totalElements,
                    hasNext = res.data.hasNext
                ),
                res.message
            )
            is AppResult.Error -> res
        }

    override suspend fun voidTransfer(id: Long, reason: String): AppResult<TransferItem> =
        when (val res = safeApiCall(json) {
            transferApi.voidTransfer(id, UUID.randomUUID().toString(), VoidReasonRequestDto(reason))
        }) {
            is AppResult.Success -> {
                eventsBus.notifyDataChanged()
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }
}

@Singleton
class BudgetRepositoryImpl @Inject constructor(
    private val budgetApi: BudgetApi,
    private val database: FinanzaDatabase,
    private val eventsBus: FinancialEventsBus,
    private val json: Json
) : BudgetRepository {

    override suspend fun listActive(): AppResult<List<BudgetItem>> =
        when (val res = safeApiCall(json) { budgetApi.listActive() }) {
            is AppResult.Success -> {
                database.budgetDao().upsertAll(res.data.map { it.toRoom() })
                AppResult.Success(res.data.map { it.toDomain() }, res.message)
            }
            is AppResult.Error -> res
        }

    override suspend fun listHistory(): AppResult<List<BudgetItem>> =
        when (val res = safeApiCall(json) { budgetApi.listHistory() }) {
            is AppResult.Success -> AppResult.Success(res.data.map { it.toDomain() }, res.message)
            is AppResult.Error -> res
        }

    override suspend fun createBudget(
        name: String,
        categoryId: Long?,
        periodType: String,
        amount: BigDecimal,
        currency: String?,
        startDate: String,
        endDate: String
    ): AppResult<BudgetItem> {
        val req = CreateBudgetRequestDto(name, categoryId, periodType, amount, currency, startDate, endDate)
        return when (val res = safeApiCall(json) { budgetApi.create(req) }) {
            is AppResult.Success -> {
                eventsBus.notifyDataChanged()
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }
    }

    override suspend fun archiveBudget(id: Long): AppResult<Unit> =
        safeApiCall(json) { budgetApi.archive(id) }.also {
            if (it is AppResult.Success) eventsBus.notifyDataChanged()
        }
}

@Singleton
class SavingsRepositoryImpl @Inject constructor(
    private val savingsApi: SavingsApi,
    private val database: FinanzaDatabase,
    private val eventsBus: FinancialEventsBus,
    private val json: Json
) : SavingsRepository {

    override suspend fun listGoals(): AppResult<List<SavingsGoal>> =
        when (val res = safeApiCall(json) { savingsApi.listGoals() }) {
            is AppResult.Success -> {
                database.savingsGoalDao().upsertAll(res.data.map { it.toRoom() })
                AppResult.Success(res.data.map { it.toDomain() }, res.message)
            }
            is AppResult.Error -> res
        }

    override suspend fun createGoal(
        name: String,
        targetAmount: BigDecimal,
        linkedAccountId: Long?,
        targetDate: String?,
        colorHex: String
    ): AppResult<SavingsGoal> {
        val req = CreateSavingsGoalRequestDto(name, targetAmount, linkedAccountId, targetDate = targetDate, colorHex = colorHex)
        return when (val res = safeApiCall(json) { savingsApi.createGoal(req) }) {
            is AppResult.Success -> {
                eventsBus.notifyDataChanged()
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }
    }

    override suspend fun contribute(goalId: Long, accountId: Long?, amount: BigDecimal, notes: String?): AppResult<SavingsGoal> =
        when (val res = safeApiCall(json) {
            savingsApi.contribute(goalId, UUID.randomUUID().toString(), SavingsMovementRequestDto(accountId, amount, notes))
        }) {
            is AppResult.Success -> {
                eventsBus.notifyDataChanged()
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }

    override suspend fun withdraw(goalId: Long, accountId: Long?, amount: BigDecimal, notes: String?): AppResult<SavingsGoal> =
        when (val res = safeApiCall(json) {
            savingsApi.withdraw(goalId, UUID.randomUUID().toString(), SavingsMovementRequestDto(accountId, amount, notes))
        }) {
            is AppResult.Success -> {
                eventsBus.notifyDataChanged()
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }

    override suspend fun markCompleted(goalId: Long): AppResult<SavingsGoal> =
        when (val res = safeApiCall(json) { savingsApi.complete(goalId) }) {
            is AppResult.Success -> {
                eventsBus.notifyDataChanged()
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }

    override suspend fun listContributions(goalId: Long): AppResult<PagedData<SavingsContribution>> =
        when (val res = safeApiCall(json) { savingsApi.listContributions(goalId) }) {
            is AppResult.Success -> AppResult.Success(
                PagedData(
                    items = res.data.content.map { it.toDomain() },
                    page = res.data.page,
                    totalPages = res.data.totalPages,
                    totalElements = res.data.totalElements,
                    hasNext = res.data.hasNext
                ),
                res.message
            )
            is AppResult.Error -> res
        }
}

@Singleton
class RecurringRepositoryImpl @Inject constructor(
    private val recurringApi: RecurringApi,
    private val eventsBus: FinancialEventsBus,
    private val json: Json
) : RecurringRepository {

    override suspend fun list(): AppResult<List<RecurringItem>> =
        when (val res = safeApiCall(json) { recurringApi.list() }) {
            is AppResult.Success -> AppResult.Success(res.data.map { it.toDomain() }, res.message)
            is AppResult.Error -> res
        }

    override suspend fun create(
        kind: String,
        accountId: Long,
        categoryId: Long,
        paymentMethodId: Short?,
        title: String,
        amount: BigDecimal,
        frequency: String,
        intervalValue: Int,
        startDate: String,
        endDate: String?,
        secondAmount: BigDecimal?,
        firstDayOfMonth: Int?,
        firstMonthOfYear: Int?,
        secondDayOfMonth: Int?,
        secondMonthOfYear: Int?,
        endOfMonth: Boolean,
        firstSplitPercentage: BigDecimal?
    ): AppResult<RecurringItem> {
        val req = CreateRecurringRequestDto(
            kind = kind,
            accountId = accountId,
            categoryId = categoryId,
            paymentMethodId = paymentMethodId,
            title = title,
            amount = amount,
            secondAmount = secondAmount,
            frequency = frequency,
            intervalValue = intervalValue,
            firstDayOfMonth = firstDayOfMonth,
            firstMonthOfYear = firstMonthOfYear,
            secondDayOfMonth = secondDayOfMonth,
            secondMonthOfYear = secondMonthOfYear,
            endOfMonth = endOfMonth,
            firstSplitPercentage = firstSplitPercentage,
            startDate = startDate,
            endDate = endDate
        )
        return when (val res = safeApiCall(json) { recurringApi.create(req) }) {
            is AppResult.Success -> {
                eventsBus.notifyDataChanged()
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }
    }

    override suspend fun update(
        id: Long,
        accountId: Long,
        categoryId: Long,
        paymentMethodId: Short?,
        title: String,
        amount: BigDecimal,
        frequency: String,
        intervalValue: Int,
        endDate: String?,
        secondAmount: BigDecimal?,
        firstDayOfMonth: Int?,
        firstMonthOfYear: Int?,
        secondDayOfMonth: Int?,
        secondMonthOfYear: Int?,
        endOfMonth: Boolean,
        firstSplitPercentage: BigDecimal?,
        startDate: String?
    ): AppResult<RecurringItem> {
        val req = UpdateRecurringRequestDto(
            accountId = accountId,
            categoryId = categoryId,
            paymentMethodId = paymentMethodId,
            title = title,
            amount = amount,
            secondAmount = secondAmount,
            frequency = frequency,
            intervalValue = intervalValue,
            firstDayOfMonth = firstDayOfMonth,
            firstMonthOfYear = firstMonthOfYear,
            secondDayOfMonth = secondDayOfMonth,
            secondMonthOfYear = secondMonthOfYear,
            endOfMonth = endOfMonth,
            firstSplitPercentage = firstSplitPercentage,
            startDate = startDate,
            endDate = endDate
        )
        return when (val res = safeApiCall(json) { recurringApi.update(id, req) }) {
            is AppResult.Success -> {
                eventsBus.notifyDataChanged()
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }
    }

    override suspend fun pause(id: Long): AppResult<RecurringItem> =
        when (val res = safeApiCall(json) { recurringApi.pause(id) }) {
            is AppResult.Success -> AppResult.Success(res.data.toDomain(), res.message)
            is AppResult.Error -> res
        }

    override suspend fun resume(id: Long): AppResult<RecurringItem> =
        when (val res = safeApiCall(json) { recurringApi.resume(id) }) {
            is AppResult.Success -> AppResult.Success(res.data.toDomain(), res.message)
            is AppResult.Error -> res
        }

    override suspend fun executeNow(
        id: Long,
        amount: BigDecimal?,
        accountId: Long?,
        paymentMethodId: Short?,
        notes: String?
    ): AppResult<RecurringItem> =
        when (
            val res = safeApiCall(json) {
                recurringApi.executeNow(
                    id = id,
                    request = ExecuteRecurringRequestDto(
                        amount = amount,
                        accountId = accountId,
                        paymentMethodId = paymentMethodId,
                        notes = notes
                    )
                )
            }
        ) {
            is AppResult.Success -> {
                eventsBus.notifyDataChanged()
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }
}

@Singleton
class ReportRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val reportApi: ReportApi,
    private val json: Json
) : ReportRepository {

    override suspend fun getDashboard(
        period: ReportPeriodOption,
        startDate: String?,
        endDate: String?
    ): AppResult<DashboardSummary> =
        when (val res = safeApiCall(json) { reportApi.getDashboard(period.apiValue, startDate, endDate) }) {
            is AppResult.Success -> AppResult.Success(res.data.toDomain(), res.message)
            is AppResult.Error -> res
        }

    override suspend fun getIncomeExpenses(year: Int, granularity: String): AppResult<IncomeExpenseReport> =
        when (val res = safeApiCall(json) { reportApi.getIncomeExpenses(year, granularity) }) {
            is AppResult.Success -> AppResult.Success(res.data.toDomain(), res.message)
            is AppResult.Error -> res
        }

    override suspend fun getCategoryDistribution(
        flowType: String,
        period: ReportPeriodOption,
        startDate: String?,
        endDate: String?
    ): AppResult<CategoryDistribution> =
        when (val res = safeApiCall(json) {
            reportApi.getCategoryDistribution(flowType, period.apiValue, startDate, endDate)
        }) {
            is AppResult.Success -> AppResult.Success(res.data.toDomain(), res.message)
            is AppResult.Error -> res
        }

    override suspend fun getCashFlow(
        period: ReportPeriodOption,
        startDate: String?,
        endDate: String?
    ): AppResult<CashFlowReport> =
        when (val res = safeApiCall(json) { reportApi.getCashFlow(period.apiValue, startDate, endDate) }) {
            is AppResult.Success -> AppResult.Success(res.data.toDomain(), res.message)
            is AppResult.Error -> res
        }

    override suspend fun exportPdf(period: ReportPeriodOption, startDate: String?, endDate: String?): AppResult<File> =
        downloadBinary("finanza_reporte_${System.currentTimeMillis()}.pdf") {
            reportApi.exportPdf(period.apiValue, startDate, endDate)
        }

    override suspend fun exportExcel(period: ReportPeriodOption, startDate: String?, endDate: String?): AppResult<File> =
        downloadBinary("finanza_reporte_${System.currentTimeMillis()}.xlsx") {
            reportApi.exportExcel(period.apiValue, startDate, endDate)
        }

    private suspend fun downloadBinary(fileName: String, call: suspend () -> Response<ResponseBody>): AppResult<File> {
        return try {
            val response = call()
            val body = response.body()
            if (!response.isSuccessful || body == null) {
                return AppResult.Error("No se pudo exportar el reporte (${response.code()})")
            }
            val file = withContext(Dispatchers.IO) {
                val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
                val target = File(reportsDir, fileName)
                body.byteStream().use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                target
            }
            AppResult.Success(file, "Reporte generado")
        } catch (ex: Exception) {
            AppResult.Error(ex.message ?: "Error al descargar el reporte")
        }
    }
}

@Singleton
class NotificationRepositoryImpl @Inject constructor(
    private val notificationApi: NotificationApi,
    private val database: FinanzaDatabase,
    private val json: Json
) : NotificationRepository {

    override suspend fun listNotifications(unreadOnly: Boolean): AppResult<PagedData<NotificationItem>> =
        when (val res = safeApiCall(json) { notificationApi.list(unreadOnly) }) {
            is AppResult.Success -> {
                database.notificationDao().upsertAll(res.data.content.map { it.toRoom() })
                AppResult.Success(
                    PagedData(
                        items = res.data.content.map { it.toDomain() },
                        page = res.data.page,
                        totalPages = res.data.totalPages,
                        totalElements = res.data.totalElements,
                        hasNext = res.data.hasNext
                    ),
                    res.message
                )
            }
            is AppResult.Error -> res
        }

    override suspend fun getUnreadCount(): AppResult<Long> =
        when (val res = safeApiCall(json) { notificationApi.unreadCount() }) {
            is AppResult.Success -> AppResult.Success(res.data.unreadCount, res.message)
            is AppResult.Error -> res
        }

    override suspend fun markAsRead(id: Long): AppResult<NotificationItem> =
        when (val res = safeApiCall(json) { notificationApi.markAsRead(id) }) {
            is AppResult.Success -> AppResult.Success(res.data.toDomain(), res.message)
            is AppResult.Error -> res
        }

    override suspend fun markAllRead(): AppResult<Unit> =
        when (val res = safeApiCall(json) { notificationApi.markAllRead() }) {
            is AppResult.Success -> AppResult.Success(Unit, res.message)
            is AppResult.Error -> res
        }

    override suspend fun getPreferences(): AppResult<NotificationPreferences> =
        when (val res = safeApiCall(json) { notificationApi.getPreferences() }) {
            is AppResult.Success -> AppResult.Success(res.data.toDomain(), res.message)
            is AppResult.Error -> res
        }

    override suspend fun updatePreferences(prefs: NotificationPreferences): AppResult<NotificationPreferences> {
        val req = UpdateNotificationPreferencesRequestDto(
            budgetAlertsEnabled = prefs.budgetAlertsEnabled,
            savingsAlertsEnabled = prefs.savingsAlertsEnabled,
            negativeBalanceAlertsEnabled = prefs.negativeBalanceAlertsEnabled,
            recurringRemindersEnabled = prefs.recurringRemindersEnabled,
            creditPaymentAlertsEnabled = prefs.creditPaymentAlertsEnabled,
            weeklySummaryEnabled = prefs.weeklySummaryEnabled,
            monthlySummaryEnabled = prefs.monthlySummaryEnabled,
            emailNotificationsEnabled = prefs.emailNotificationsEnabled,
            pushNotificationsEnabled = prefs.pushNotificationsEnabled,
            recurringReminderDaysBefore = prefs.recurringReminderDaysBefore
        )
        return when (val res = safeApiCall(json) { notificationApi.updatePreferences(req) }) {
            is AppResult.Success -> AppResult.Success(res.data.toDomain(), res.message)
            is AppResult.Error -> res
        }
    }

    override suspend fun checkAlertsNow(): AppResult<AlertCheckResult> =
        when (val res = safeApiCall(json) { notificationApi.checkAlertsNow() }) {
            is AppResult.Success -> {
                if (res.data.unreadNotifications.isNotEmpty()) {
                    database.notificationDao().upsertAll(res.data.unreadNotifications.map { it.toRoom() })
                }
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }
}
