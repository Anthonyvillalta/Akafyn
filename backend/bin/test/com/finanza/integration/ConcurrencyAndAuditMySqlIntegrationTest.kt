package com.finanza.integration

import com.fasterxml.jackson.databind.ObjectMapper
import com.finanza.security.RateLimitingFilter
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.mock.web.MockMultipartFile
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.util.UUID

/**
 * Suite integral E2E adicional contra MySQL 8 real para cobertura Fase 8:
 * - Anulación bilateral de transferencias entre cuentas (TRANSFER_OUT + TRANSFER_IN -> REVERSAL)
 * - Edición atómica de movimientos cambiando cuenta de origen y monto
 * - Carga/descarga segura de comprobantes (MIME whitelist + aislamiento IDOR)
 * - Retiros de objetivos de ahorro, cierre de meta y trazabilidad en /api/v1/audit-logs
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@EnabledIfEnvironmentVariable(named = "FINANZA_MYSQL_TEST_URL", matches = ".+")
class ConcurrencyAndAuditMySqlIntegrationTest {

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
    @Autowired private lateinit var rateLimitingFilter: RateLimitingFilter

    @BeforeEach
    fun setup() {
        rateLimitingFilter.clearBuckets()
    }

    @Test
    fun `transfer void, transaction edit across accounts, receipts and audit isolation`() {
        val emailA = "qa_a_${UUID.randomUUID().toString().take(8)}@finanza.pe"
        val emailB = "qa_b_${UUID.randomUUID().toString().take(8)}@finanza.pe"
        val tokenA = registerUser(emailA, "QA Usuario A")
        val tokenB = registerUser(emailB, "QA Usuario B")

        val acc1 = createAccount(tokenA, "Cuenta Principal", "BANK", "PEN", "1000.00")
        val acc2 = createAccount(tokenA, "Billetera Yape", "DIGITAL_WALLET", "PEN", "200.00")

        // 1. Transferencia de S/ 300 -> acc1 = 700, acc2 = 500 -> luego anulación bilateral -> acc1 = 1000, acc2 = 200
        val transferRes = mockMvc.perform(
            post("/api/v1/transfers")
                .header("Authorization", "Bearer $tokenA")
                .header("Idempotency-Key", "qa-tr-${UUID.randomUUID()}")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"sourceAccountId":$acc1,"destinationAccountId":$acc2,"amount":300,"description":"Pase temporal"}""")
        ).andExpect(status().isCreated).andReturn()
        val transferId = objectMapper.readTree(transferRes.response.contentAsString)["data"]["id"].asLong()

        mockMvc.perform(get("/api/v1/accounts/$acc1").header("Authorization", "Bearer $tokenA"))
            .andExpect(jsonPath("$.data.currentBalance").value("700.0000"))
        mockMvc.perform(get("/api/v1/accounts/$acc2").header("Authorization", "Bearer $tokenA"))
            .andExpect(jsonPath("$.data.currentBalance").value("500.0000"))

        mockMvc.perform(
            post("/api/v1/transfers/$transferId/void")
                .header("Authorization", "Bearer $tokenA")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"reason":"Error en monto ingresado"}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data.status").value("VOIDED"))

        mockMvc.perform(get("/api/v1/accounts/$acc1").header("Authorization", "Bearer $tokenA"))
            .andExpect(jsonPath("$.data.currentBalance").value("1000.0000"))
        mockMvc.perform(get("/api/v1/accounts/$acc2").header("Authorization", "Bearer $tokenA"))
            .andExpect(jsonPath("$.data.currentBalance").value("200.0000"))

        // 2. Crear gasto S/ 120 en acc1 (acc1 = 880) y luego editar moviéndolo a acc2 por S/ 80 (acc1 = 1000, acc2 = 120)
        val txRes = mockMvc.perform(
            post("/api/v1/transactions")
                .header("Authorization", "Bearer $tokenA")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"kind":"EXPENSE","accountId":$acc1,"categoryId":7,"amount":120,"description":"Compra inicial"}""")
        ).andExpect(status().isCreated).andReturn()
        val txId = objectMapper.readTree(txRes.response.contentAsString)["data"]["id"].asLong()

        mockMvc.perform(
            put("/api/v1/transactions/$txId")
                .header("Authorization", "Bearer $tokenA")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"accountId":$acc2,"categoryId":7,"amount":80,"description":"Compra corregida en Yape"}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data.amount").value("80.0000"))
            .andExpect(jsonPath("$.data.accountId").value(acc2))

        mockMvc.perform(get("/api/v1/accounts/$acc1").header("Authorization", "Bearer $tokenA"))
            .andExpect(jsonPath("$.data.currentBalance").value("1000.0000"))
        mockMvc.perform(get("/api/v1/accounts/$acc2").header("Authorization", "Bearer $tokenA"))
            .andExpect(jsonPath("$.data.currentBalance").value("120.0000"))

        // 3. Rechazar gasto sin saldo suficiente (120 disponibles vs 500 intento) -> 422 INSUFFICIENT_BALANCE
        mockMvc.perform(
            post("/api/v1/transactions")
                .header("Authorization", "Bearer $tokenA")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"kind":"EXPENSE","accountId":$acc2,"categoryId":7,"amount":500,"description":"Sobregiro"}""")
        )
            .andExpect(status().isUnprocessableEntity)
            .andExpect(jsonPath("$.error.code").value("INSUFFICIENT_BALANCE"))

        // 4. Comprobante multipart: rechazar archivo no permitido y validar descarga + bloqueo IDOR
        val badFile = MockMultipartFile("file", "payload.exe", "application/x-msdownload", "MZ".toByteArray())
        mockMvc.perform(
            multipart("/api/v1/transactions/$txId/receipt").file(badFile)
                .header("Authorization", "Bearer $tokenA")
        ).andExpect(status().isUnprocessableEntity)

        val pngBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x01, 0x02)
        val validPng = MockMultipartFile("file", "boleta.png", "image/png", pngBytes)
        mockMvc.perform(
            multipart("/api/v1/transactions/$txId/receipt").file(validPng)
                .header("Authorization", "Bearer $tokenA")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data.hasReceipt").value(true))

        val downloadedBytes = mockMvc.perform(
            get("/api/v1/transactions/$txId/receipt").header("Authorization", "Bearer $tokenA")
        ).andExpect(status().isOk).andReturn().response.contentAsByteArray
        assertArrayEquals(pngBytes, downloadedBytes)

        // Usuario B no puede descargar comprobante ajeno
        mockMvc.perform(
            get("/api/v1/transactions/$txId/receipt").header("Authorization", "Bearer $tokenB")
        ).andExpect(status().isNotFound)

        // 5. Ahorro: aporte S/ 200 desde acc1 (acc1 = 800, meta = 200) -> retiro S/ 50 (acc1 = 850, meta = 150) -> completar meta
        val goalRes = mockMvc.perform(
            post("/api/v1/savings-goals")
                .header("Authorization", "Bearer $tokenA")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"name":"Laptop Nueva","targetAmount":200,"linkedAccountId":$acc1}""")
        ).andExpect(status().isCreated).andReturn()
        val goalId = objectMapper.readTree(goalRes.response.contentAsString)["data"]["id"].asLong()

        mockMvc.perform(
            post("/api/v1/savings-goals/$goalId/contributions")
                .header("Authorization", "Bearer $tokenA")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"accountId":$acc1,"amount":200}""")
        ).andExpect(status().isCreated)

        mockMvc.perform(
            post("/api/v1/savings-goals/$goalId/withdrawals")
                .header("Authorization", "Bearer $tokenA")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"accountId":$acc1,"amount":50,"notes":"Ajuste"}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data.currentAmount").value("150.0000"))

        mockMvc.perform(get("/api/v1/accounts/$acc1").header("Authorization", "Bearer $tokenA"))
            .andExpect(jsonPath("$.data.currentBalance").value("850.0000"))

        // 6. Auditoría aislada por usuario: Usuario A tiene múltiples registros; Usuario B solo sus propios eventos de registro
        val auditARes = mockMvc.perform(get("/api/v1/audit-logs?size=50").header("Authorization", "Bearer $tokenA"))
            .andExpect(status().isOk).andReturn()
        val auditActionsA = objectMapper.readTree(auditARes.response.contentAsString)["data"]["content"]
            .map { it["action"].asText() }
        assertTrue(
            auditActionsA.containsAll(
                listOf(
                    "EXPENSE_CREATED",
                    "TRANSACTION_UPDATED",
                    "RECEIPT_ATTACHED",
                    "TRANSFER_CONFIRMED",
                    "TRANSFER_VOIDED",
                    "SAVINGS_CONTRIBUTION",
                    "SAVINGS_WITHDRAWAL"
                )
            )
        )

        val auditBRes = mockMvc.perform(get("/api/v1/audit-logs?size=50").header("Authorization", "Bearer $tokenB"))
            .andExpect(status().isOk).andReturn()
        val auditItemsB = objectMapper.readTree(auditBRes.response.contentAsString)["data"]["content"]
        assertFalse(
            auditItemsB.any {
                val id = it["entityId"].asLong()
                val entity = it["entityName"].asText()
                (entity == "TRANSACTION" && id == txId) ||
                    (entity == "TRANSFER" && id == transferId) ||
                    (entity == "SAVINGS_GOAL" && id == goalId)
            }
        )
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
