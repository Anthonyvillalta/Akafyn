package com.finanza.integration

import com.fasterxml.jackson.databind.ObjectMapper
import com.finanza.recurring.service.RecurringTransactionService
import com.finanza.security.RateLimitingFilter
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.io.ByteArrayInputStream
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

/**
 * Suite E2E contra MySQL 8 real que valida todas las reglas contables y de seguridad:
 * saldos reales, idempotencia, presupuestos y alertas sin duplicados, transferencias excluidas
 * de ingresos/gastos, objetivos de ahorro sin duplicación de patrimonio, anulación con reversos,
 * recurrencias sin doble ejecución, aislamiento entre usuarios y exportación PDF/Excel.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@EnabledIfEnvironmentVariable(named = "FINANZA_MYSQL_TEST_URL", matches = ".+")
class FinancialModulesMySqlIntegrationTest {

    companion object {
        @JvmStatic
        @DynamicPropertySource
        fun registerDatasource(registry: DynamicPropertyRegistry) {
            val url = System.getenv("FINANZA_MYSQL_TEST_URL")
            if (!url.isNullOrBlank()) {
                registry.add("spring.datasource.url") { url }
                registry.add("spring.datasource.username") { System.getenv("FINANZA_MYSQL_TEST_USER") ?: "root" }
                registry.add("spring.datasource.password") { System.getenv("FINANZA_MYSQL_TEST_PASSWORD") ?: "" }
            }
        }
    }

    @Autowired private lateinit var mockMvc: MockMvc
    @Autowired private lateinit var objectMapper: ObjectMapper
    @Autowired private lateinit var recurringService: RecurringTransactionService
    @Autowired private lateinit var rateLimitingFilter: RateLimitingFilter

    @BeforeEach
    fun clearBuckets() {
        rateLimitingFilter.clearBuckets()
    }

    @Test
    fun `complete financial accounting, security isolation, recurring dedup and PDF Excel exports`() {
        val tokenA = registerUser("fin_a_${UUID.randomUUID().toString().take(8)}@finanza.pe", "Usuario Finanzas A")
        val tokenB = registerUser("fin_b_${UUID.randomUUID().toString().take(8)}@finanza.pe", "Usuario Finanzas B")

        // 1. Crear cuentas de Usuario A: BCP PEN (1000), Yape PEN (200), USD (100)
        val bcpId = createAccount(tokenA, "Cuenta BCP", "BANK", "PEN", "1000.00")
        val yapeId = createAccount(tokenA, "Yape", "DIGITAL_WALLET", "PEN", "200.00")
        val usdId = createAccount(tokenA, "Cuenta Dólares", "SAVINGS", "USD", "100.00")

        // 2. Registrar ingreso S/ 2000 en BCP (Sueldo = id 1) -> BCP = 3000.00
        mockMvc.perform(
            post("/api/v1/transactions")
                .header("Authorization", "Bearer $tokenA")
                .header("Idempotency-Key", "tx-inc-1-${UUID.randomUUID()}")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"kind":"INCOME","accountId":$bcpId,"categoryId":1,"amount":2000,"description":"Sueldo Noviembre"}""")
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.data.amount").value("2000.0000"))

        // 3. Crear presupuesto mensual S/ 500 en Alimentación (id 7)
        val today = LocalDate.now()
        val start = today.withDayOfMonth(1)
        val end = today.withDayOfMonth(today.lengthOfMonth())
        val budgetRes = mockMvc.perform(
            post("/api/v1/budgets")
                .header("Authorization", "Bearer $tokenA")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"name":"Comida Mes","categoryId":7,"periodType":"MONTHLY","budgetedAmount":500,"startDate":"$start","endDate":"$end"}""")
        )
            .andExpect(status().isCreated)
            .andReturn()
        val budgetId = objectMapper.readTree(budgetRes.response.contentAsString)["data"]["id"].asLong()

        // 4. Registrar gasto S/ 300 con Idempotency-Key + Replay idempotente + Conflicto
        val idempKey = "tx-exp-${UUID.randomUUID()}"
        val expPayload1 = """{"kind":"EXPENSE","accountId":$bcpId,"categoryId":7,"amount":300,"description":"Supermercado"}"""
        val exp1Res = mockMvc.perform(
            post("/api/v1/transactions")
                .header("Authorization", "Bearer $tokenA")
                .header("Idempotency-Key", idempKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(expPayload1)
        )
            .andExpect(status().isCreated)
            .andReturn()
        val exp1Id = objectMapper.readTree(exp1Res.response.contentAsString)["data"]["id"].asLong()

        // Replay exacto: mismo ID y NO vuelve a descontar
        val exp1Replay = mockMvc.perform(
            post("/api/v1/transactions")
                .header("Authorization", "Bearer $tokenA")
                .header("Idempotency-Key", idempKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(expPayload1)
        )
            .andExpect(status().isCreated)
            .andReturn()
        assertEquals(exp1Id, objectMapper.readTree(exp1Replay.response.contentAsString)["data"]["id"].asLong())

        // Misma Idempotency-Key con monto distinto -> 409 IDEMPOTENCY_CONFLICT
        mockMvc.perform(
            post("/api/v1/transactions")
                .header("Authorization", "Bearer $tokenA")
                .header("Idempotency-Key", idempKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"kind":"EXPENSE","accountId":$bcpId,"categoryId":7,"amount":999,"description":"Supermercado"}""")
        )
            .andExpect(status().isConflict)
            .andExpect(jsonPath("$.error.code").value("IDEMPOTENCY_CONFLICT"))

        // 5. Segundo gasto S/ 250 -> supera 100% (550/500 = 110%), dispara alertas 50, 80, 100 y EXCEEDED
        val exp2Res = mockMvc.perform(
            post("/api/v1/transactions")
                .header("Authorization", "Bearer $tokenA")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"kind":"EXPENSE","accountId":$bcpId,"categoryId":7,"amount":250,"description":"Cena"}""")
        )
            .andExpect(status().isCreated)
            .andReturn()
        val exp2Id = objectMapper.readTree(exp2Res.response.contentAsString)["data"]["id"].asLong()

        mockMvc.perform(get("/api/v1/budgets/$budgetId").header("Authorization", "Bearer $tokenA"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data.spentAmount").value("550.0000"))
            .andExpect(jsonPath("$.data.alertLevel").value("EXCEEDED"))

        val notifsRes = mockMvc.perform(get("/api/v1/notifications").header("Authorization", "Bearer $tokenA"))
            .andExpect(status().isOk)
            .andReturn()
        val notifTypes = objectMapper.readTree(notifsRes.response.contentAsString)["data"]["content"]
            .map { it["notificationType"].asText() }
        assertTrue(notifTypes.containsAll(listOf("BUDGET_50", "BUDGET_80", "BUDGET_100", "BUDGET_EXCEEDED")))

        // 6. Transferencia BCP -> Yape por S/ 500 + Transferencia multi-moneda USD 50 -> Yape PEN (rate 3.80 = 190)
        // Saldos esperados antes de ahorro: BCP = 3000 - 300 - 250 - 500 = 1950; Yape = 200 + 500 + 190 = 890; USD = 50
        mockMvc.perform(
            post("/api/v1/transfers")
                .header("Authorization", "Bearer $tokenA")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"sourceAccountId":$bcpId,"destinationAccountId":$yapeId,"amount":500,"description":"Recarga Yape"}""")
        ).andExpect(status().isCreated)

        mockMvc.perform(
            post("/api/v1/transfers")
                .header("Authorization", "Bearer $tokenA")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"sourceAccountId":$usdId,"destinationAccountId":$yapeId,"amount":50,"exchangeRate":3.80,"description":"Cambio USD a PEN"}""")
        ).andExpect(status().isCreated)

        // 7. Objetivo de ahorro S/ 1000 + aporte S/ 400 desde BCP -> BCP = 1550, Goal = 400
        val goalRes = mockMvc.perform(
            post("/api/v1/savings-goals")
                .header("Authorization", "Bearer $tokenA")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"name":"Fondo Emergencia","targetAmount":1000,"linkedAccountId":$bcpId}""")
        ).andExpect(status().isCreated).andReturn()
        val goalId = objectMapper.readTree(goalRes.response.contentAsString)["data"]["id"].asLong()

        mockMvc.perform(
            post("/api/v1/savings-goals/$goalId/contributions")
                .header("Authorization", "Bearer $tokenA")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"accountId":$bcpId,"amount":400,"notes":"Aporte mensual"}""")
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.data.currentAmount").value("400.0000"))
            .andExpect(jsonPath("$.data.progressPercentage").value("40.00"))

        // Verificar saldos de cuentas
        mockMvc.perform(get("/api/v1/accounts/$bcpId").header("Authorization", "Bearer $tokenA"))
            .andExpect(jsonPath("$.data.currentBalance").value("1550.0000"))
        mockMvc.perform(get("/api/v1/accounts/$yapeId").header("Authorization", "Bearer $tokenA"))
            .andExpect(jsonPath("$.data.currentBalance").value("890.0000"))
        mockMvc.perform(get("/api/v1/accounts/$usdId").header("Authorization", "Bearer $tokenA"))
            .andExpect(jsonPath("$.data.currentBalance").value("50.0000"))

        // Verificar Dashboard: totalIncome = 2000, totalExpense = 550 (excluye transferencias y ahorro),
        // totalAccountsBalance = 1550 + 890 + (50 * 3.75 = 187.50) = 2627.50, totalSavings = 400, netWorth = 3027.50
        val dashBeforeVoid = mockMvc.perform(
            get("/api/v1/reports/dashboard?period=THIS_MONTH").header("Authorization", "Bearer $tokenA")
        ).andExpect(status().isOk).andReturn()
        val dashJson = objectMapper.readTree(dashBeforeVoid.response.contentAsString)["data"]
        assertEquals(0, BigDecimal("2000.0000").compareTo(BigDecimal(dashJson["totalIncome"].asText())))
        assertEquals(0, BigDecimal("550.0000").compareTo(BigDecimal(dashJson["totalExpense"].asText())))
        assertEquals(0, BigDecimal("2627.5000").compareTo(BigDecimal(dashJson["totalAccountsBalance"].asText())))
        assertEquals(0, BigDecimal("400.0000").compareTo(BigDecimal(dashJson["totalSavingsBalance"].asText())))
        assertEquals(0, BigDecimal("3027.5000").compareTo(BigDecimal(dashJson["totalNetWorth"].asText())))

        // 8. Anular gasto exp2 (S/ 250) -> BCP vuelve a 1800, totalExpense baja a 300
        mockMvc.perform(
            post("/api/v1/transactions/$exp2Id/void")
                .header("Authorization", "Bearer $tokenA")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"reason":"Cobro duplicado en comercio"}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data.status").value("VOIDED"))

        mockMvc.perform(get("/api/v1/accounts/$bcpId").header("Authorization", "Bearer $tokenA"))
            .andExpect(jsonPath("$.data.currentBalance").value("1800.0000"))

        val dashAfterVoid = mockMvc.perform(
            get("/api/v1/reports/dashboard?period=THIS_MONTH").header("Authorization", "Bearer $tokenA")
        ).andExpect(status().isOk).andReturn()
        assertEquals("300.0000", objectMapper.readTree(dashAfterVoid.response.contentAsString)["data"]["totalExpense"].asText())

        // 9. Gasto recurrente sin doble ejecución en la misma fecha programada
        val recRes = mockMvc.perform(
            post("/api/v1/recurring-transactions")
                .header("Authorization", "Bearer $tokenA")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"kind":"EXPENSE","accountId":$bcpId,"categoryId":16,"title":"Netflix","amount":45,"frequency":"MONTHLY","intervalValue":1,"startDate":"$today"}""")
        ).andExpect(status().isCreated).andReturn()
        val recId = objectMapper.readTree(recRes.response.contentAsString)["data"]["id"].asLong()

        mockMvc.perform(post("/api/v1/recurring-transactions/$recId/execute-now").header("Authorization", "Bearer $tokenA"))
            .andExpect(status().isOk)
        // Intentar ejecutar el mismo slot programado nuevamente debe retornar false sin duplicar movimiento
        val secondAttempt = recurringService.executeSingleSlot(recId, today)
        assertEquals(false, secondAttempt)
        mockMvc.perform(get("/api/v1/accounts/$bcpId").header("Authorization", "Bearer $tokenA"))
            .andExpect(jsonPath("$.data.currentBalance").value("1755.0000"))

        // 9b. Sueldo recurrente quincenal con 2 montos distintos (día 14: 1200, fin de mes: 1590)
        val salaryRecRes = mockMvc.perform(
            post("/api/v1/recurring-transactions")
                .header("Authorization", "Bearer $tokenA")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"kind":"INCOME","accountId":$bcpId,"categoryId":1,"title":"Sueldo","amount":1200,"secondAmount":1590,"frequency":"SEMI_MONTHLY","intervalValue":1,"firstDayOfMonth":14,"endOfMonth":true,"startDate":"2026-12-01"}""")
        ).andExpect(status().isCreated)
            .andExpect(jsonPath("$.data.nextExecutionDate").value("2026-12-14"))
            .andExpect(jsonPath("$.data.nextExecutionAmount").value("1200.0000"))
            .andExpect(jsonPath("$.data.monthlyTotalAmount").value("2790.0000"))
            .andReturn()
        val salaryRecId = objectMapper.readTree(salaryRecRes.response.contentAsString)["data"]["id"].asLong()

        // Ejecutar 1ra quincena (Dic 14 -> +1200 -> siguiente Dic 31 con 1590)
        mockMvc.perform(post("/api/v1/recurring-transactions/$salaryRecId/execute-now").header("Authorization", "Bearer $tokenA"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data.nextExecutionDate").value("2026-12-31"))
            .andExpect(jsonPath("$.data.nextExecutionAmount").value("1590.0000"))

        // Ejecutar 2da quincena (Dic 31 -> +1590 -> siguiente Ene 14 con 1200)
        mockMvc.perform(post("/api/v1/recurring-transactions/$salaryRecId/execute-now").header("Authorization", "Bearer $tokenA"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data.nextExecutionDate").value("2027-01-14"))
            .andExpect(jsonPath("$.data.nextExecutionAmount").value("1200.0000"))

        // Saldo BCP debe subir 1755 + 1200 + 1590 = 4545.0000
        mockMvc.perform(get("/api/v1/accounts/$bcpId").header("Authorization", "Bearer $tokenA"))
            .andExpect(jsonPath("$.data.currentBalance").value("4545.0000"))

        // 10. Aislamiento estricto entre Usuario B y recursos de Usuario A
        mockMvc.perform(get("/api/v1/accounts/$bcpId").header("Authorization", "Bearer $tokenB"))
            .andExpect(status().isNotFound)
        mockMvc.perform(
            post("/api/v1/transactions")
                .header("Authorization", "Bearer $tokenB")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"kind":"EXPENSE","accountId":$bcpId,"categoryId":7,"amount":50,"description":"Intento IDOR"}""")
        ).andExpect(status().isNotFound)
        mockMvc.perform(
            post("/api/v1/transfers")
                .header("Authorization", "Bearer $tokenB")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"sourceAccountId":$bcpId,"destinationAccountId":$yapeId,"amount":100}""")
        ).andExpect(status().isNotFound)

        // 11. Exportación PDF y Excel reales
        val pdfBytes = mockMvc.perform(get("/api/v1/reports/export/pdf?period=THIS_MONTH").header("Authorization", "Bearer $tokenA"))
            .andExpect(status().isOk)
            .andReturn().response.contentAsByteArray
        assertTrue(pdfBytes.size > 500)
        assertEquals("%PDF-", String(pdfBytes.copyOfRange(0, 5)))

        val xlsxBytes = mockMvc.perform(get("/api/v1/reports/export/excel?period=THIS_MONTH").header("Authorization", "Bearer $tokenA"))
            .andExpect(status().isOk)
            .andReturn().response.contentAsByteArray
        XSSFWorkbook(ByteArrayInputStream(xlsxBytes)).use { wb ->
            assertEquals(4, wb.numberOfSheets)
            assertEquals("Resumen", wb.getSheetName(0))
            assertEquals("Movimientos", wb.getSheetName(3))
        }
    }

    private fun registerUser(email: String, name: String): String {
        val res = mockMvc.perform(
            post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"email":"$email","password":"FinanzaPass1","fullName":"$name"}""")
        ).andExpect(status().isCreated).andReturn()
        return objectMapper.readTree(res.response.contentAsString)["data"]["accessToken"].asText()
    }

    private fun createAccount(token: String, name: String, type: String, currency: String, initialBalance: String): Long {
        val res = mockMvc.perform(
            post("/api/v1/accounts")
                .header("Authorization", "Bearer $token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"name":"$name","accountType":"$type","currency":"$currency","initialBalance":$initialBalance}""")
        ).andExpect(status().isCreated).andReturn()
        return objectMapper.readTree(res.response.contentAsString)["data"]["id"].asLong()
    }
}
