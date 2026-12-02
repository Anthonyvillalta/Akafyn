package com.finanza.data.repository

import com.finanza.core.common.AppResult
import com.finanza.core.network.safeApiCall
import com.finanza.data.remote.api.BudgetApi
import com.finanza.data.remote.api.ReportApi
import com.finanza.data.remote.api.TransactionApi
import com.finanza.data.remote.api.TransferApi
import com.finanza.data.remote.dto.CreateTransferRequestDto
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.math.BigDecimal

class FinancialNetworkContractTest {

    private lateinit var server: MockWebServer
    private lateinit var retrofit: Retrofit
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    @Before
    fun setup() {
        server = MockWebServer()
        server.start()
        retrofit = Retrofit.Builder()
            .baseUrl(server.url("/api/v1/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `should deserialize DashboardSummaryDto with exact BigDecimal precision`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "success": true,
                      "message": "OK",
                      "data": {
                        "baseCurrency": "PEN",
                        "period": "THIS_MONTH",
                        "startDate": "2026-11-01",
                        "endDate": "2026-11-30",
                        "totalAccountsBalance": "4520.7500",
                        "totalSavingsBalance": "1200.0000",
                        "totalNetWorth": "5720.7500",
                        "totalIncome": "6000.0000",
                        "totalExpense": "1479.2500",
                        "periodBalance": "4520.7500",
                        "balanceEvolution": [
                          { "label": "01 Nov", "date": "2026-11-01", "balance": "1000.0000" }
                        ],
                        "recentTransactions": [
                          {
                            "id": 11,
                            "referenceCode": "TX-11",
                            "typeCode": "EXPENSE",
                            "typeName": "Gasto",
                            "balanceSign": -1,
                            "accountId": 1,
                            "accountName": "BCP",
                            "categoryId": 2,
                            "categoryName": "Alimentación",
                            "categoryColorHex": "#FF6B00",
                            "amount": "45.90",
                            "currency": "PEN",
                            "exchangeRateToBase": "1.000000",
                            "baseAmount": "45.9000",
                            "description": "Menú",
                            "hasReceipt": false,
                            "transactionDate": "2026-11-17T12:30:00Z",
                            "status": "CONFIRMED",
                            "createdAt": "2026-11-17T12:30:00Z"
                          }
                        ],
                        "expensesByCategory": [],
                        "incomeVsExpenseComparison": [],
                        "accounts": [],
                        "savingsGoals": []
                      }
                    }
                    """.trimIndent()
                )
        )

        val api = retrofit.create(ReportApi::class.java)
        val result = safeApiCall(json) { api.getDashboard("THIS_MONTH") }
        assertTrue(result is AppResult.Success)
        val data = (result as AppResult.Success).data
        assertEquals(BigDecimal("5720.7500"), data.totalNetWorth)
        assertEquals(1, data.recentTransactions.size)
        assertEquals(BigDecimal("45.90"), data.recentTransactions.first().amount)
    }

    @Test
    fun `should deserialize TransferDto, BudgetDto list and Unit okMessage envelope`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "success": true,
                  "message": "Transferencia completada",
                  "data": {
                    "id": 22,
                    "transferGroupId": "GRP-22",
                    "sourceAccountId": 1,
                    "sourceAccountName": "BCP PEN",
                    "destinationAccountId": 2,
                    "destinationAccountName": "BBVA USD",
                    "sourceAmount": "370.0000",
                    "sourceCurrency": "PEN",
                    "destinationAmount": "100.0000",
                    "destinationCurrency": "USD",
                    "exchangeRate": "0.270270",
                    "description": "Ahorro USD",
                    "transferDate": "2026-11-17T15:00:00Z",
                    "status": "COMPLETED",
                    "createdAt": "2026-11-17T15:00:00Z"
                  }
                }
                """.trimIndent()
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "success": true,
                  "message": "OK",
                  "data": [
                    {
                      "id": 3,
                      "name": "Mercado Mensual",
                      "categoryId": 1,
                      "categoryName": "Alimentación",
                      "periodType": "MONTHLY",
                      "budgetedAmount": "800.0000",
                      "spentAmount": "640.0000",
                      "remainingAmount": "160.0000",
                      "percentageUsed": "80.00",
                      "alertLevel": "WARNING_80",
                      "currency": "PEN",
                      "startDate": "2026-11-01",
                      "endDate": "2026-11-30",
                      "status": "ACTIVE",
                      "createdAt": "2026-11-01T00:00:00Z"
                    }
                  ]
                }
                """.trimIndent()
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "success": true,
                  "message": "Presupuesto archivado",
                  "data": {}
                }
                """.trimIndent()
            )
        )

        val transferApi = retrofit.create(TransferApi::class.java)
        val budgetApi = retrofit.create(BudgetApi::class.java)

        val transferRes = safeApiCall(json) {
            transferApi.createTransfer("idem-1", CreateTransferRequestDto(1L, 2L, BigDecimal("370.00")))
        }
        assertTrue(transferRes is AppResult.Success)
        assertEquals(BigDecimal("100.0000"), (transferRes as AppResult.Success).data.destinationAmount)

        val budgetsRes = safeApiCall(json) { budgetApi.listActive() }
        assertTrue(budgetsRes is AppResult.Success)
        val budget = (budgetsRes as AppResult.Success).data.first()
        assertEquals("WARNING_80", budget.alertLevel)
        assertEquals(BigDecimal("80.00"), budget.percentageUsed)

        val archiveRes = safeApiCall(json) { budgetApi.archive(3L) }
        assertTrue(archiveRes is AppResult.Success)
    }

    @Test
    fun `should map 422 insufficient balance error code and message from TransactionApi`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(422).setBody(
                """
                {
                  "success": false,
                  "message": "Saldo insuficiente en la cuenta seleccionada",
                  "data": null,
                  "error": {
                    "code": "INSUFFICIENT_BALANCE",
                    "details": [],
                    "fieldErrors": {}
                  }
                }
                """.trimIndent()
            )
        )

        val txApi = retrofit.create(TransactionApi::class.java)
        val res = safeApiCall(json) { txApi.getTransaction(999L) }
        assertTrue(res is AppResult.Error)
        val err = res as AppResult.Error
        assertEquals("INSUFFICIENT_BALANCE", err.errorCode)
        assertEquals(422, err.httpStatus)
    }
}
