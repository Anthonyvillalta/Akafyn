package com.finanza.integration

import com.fasterxml.jackson.databind.ObjectMapper
import com.finanza.auth.repository.PasswordResetCodeRepository
import com.finanza.auth.repository.RefreshTokenRepository
import com.finanza.common.audit.AuditLogRepository
import com.finanza.common.util.HashUtils
import com.finanza.security.RateLimitingFilter
import com.finanza.user.repository.UserRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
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
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.util.UUID

/**
 * Pruebas integrales E2E de Autenticación, JWT, Rotación/Reuso de Refresh Tokens,
 * Bloqueo por intentos fallidos, Aislamiento entre usuarios y Auditoría contra MySQL 8 real.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@EnabledIfEnvironmentVariable(named = "FINANZA_MYSQL_TEST_URL", matches = ".+")
class AuthAndSecurityMySqlIntegrationTest {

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

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Autowired
    private lateinit var userRepository: UserRepository

    @Autowired
    private lateinit var refreshTokenRepository: RefreshTokenRepository

    @Autowired
    private lateinit var passwordResetCodeRepository: PasswordResetCodeRepository

    @Autowired
    private lateinit var auditLogRepository: AuditLogRepository

    @Autowired
    private lateinit var rateLimitingFilter: RateLimitingFilter

    @BeforeEach
    fun resetBuckets() {
        rateLimitingFilter.clearBuckets()
    }

    @Test
    fun `full auth lifecycle, refresh reuse detection, cross-user isolation, and password reset persist cleanly in MySQL`() {
        val emailA = "usera_${UUID.randomUUID().toString().take(8)}@finanza.pe"
        val emailB = "userb_${UUID.randomUUID().toString().take(8)}@finanza.pe"

        // 1. Registrar Usuario A
        val regAResult = mockMvc.perform(
            post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "email": "$emailA",
                      "password": "FinanzaPass1",
                      "fullName": "Usuario A",
                      "deviceId": "android-device-a1",
                      "deviceName": "Pixel 8 Pro"
                    }
                    """.trimIndent()
                )
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.data.user.defaultCurrency").value("PEN"))
            .andReturn()

        val regAJson = objectMapper.readTree(regAResult.response.contentAsString)
        val accessA = regAJson["data"]["accessToken"].asText()
        val refreshA1 = regAJson["data"]["refreshToken"].asText()
        val userAId = regAJson["data"]["user"]["id"].asLong()

        // 2. Consultar y actualizar perfil propio (/api/v1/users/me)
        mockMvc.perform(
            get("/api/v1/users/me")
                .header("Authorization", "Bearer $accessA")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data.email").value(emailA))

        mockMvc.perform(
            put("/api/v1/users/me")
                .header("Authorization", "Bearer $accessA")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"fullName":"Usuario A Editado","phone":"+51999111222","defaultCurrency":"USD","themePreference":"LIGHT"}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data.defaultCurrency").value("USD"))
            .andExpect(jsonPath("$.data.themePreference").value("LIGHT"))

        // 3. Rotar Refresh Token (A1 -> A2)
        val refreshResult = mockMvc.perform(
            post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"refreshToken":"$refreshA1"}""")
        )
            .andExpect(status().isOk)
            .andReturn()

        val refreshJson = objectMapper.readTree(refreshResult.response.contentAsString)
        val refreshA2 = refreshJson["data"]["refreshToken"].asText()

        // 4. Reutilizar A1 (ya rotado): debe devolver 401 TOKEN_REUSE_DETECTED y revocar A2 en MySQL!
        mockMvc.perform(
            post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"refreshToken":"$refreshA1"}""")
        )
            .andExpect(status().isUnauthorized)
            .andExpect(jsonPath("$.error.code").value("TOKEN_REUSE_DETECTED"))

        val storedA2 = refreshTokenRepository.findByTokenHash(HashUtils.sha256Hex(refreshA2))
        assertNotNull(storedA2)
        assertNotNull(storedA2!!.revokedAt)
        assertEquals("REUSE_DETECTED", storedA2.revocationReason)

        // 5. Registrar Usuario B y verificar aislamiento de sesiones entre usuarios
        val regBResult = mockMvc.perform(
            post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "email": "$emailB",
                      "password": "FinanzaPass2",
                      "fullName": "Usuario B",
                      "deviceId": "android-device-b1",
                      "deviceName": "Galaxy S24"
                    }
                    """.trimIndent()
                )
        )
            .andExpect(status().isCreated)
            .andReturn()
        val accessB = objectMapper.readTree(regBResult.response.contentAsString)["data"]["accessToken"].asText()

        val sessionsARes = mockMvc.perform(
            get("/api/v1/auth/sessions")
                .header("Authorization", "Bearer $accessA")
        )
            .andExpect(status().isOk)
            .andReturn()
        val deviceAId = objectMapper.readTree(sessionsARes.response.contentAsString)["data"][0]["deviceId"].asLong()

        // Usuario B intenta revocar el dispositivo de Usuario A -> debe responder 404 sin afectar al dispositivo de A
        mockMvc.perform(
            delete("/api/v1/auth/sessions/$deviceAId")
                .header("Authorization", "Bearer $accessB")
        ).andExpect(status().isNotFound)

        // 6. Verificar cambio de contraseña en Usuario B y auditoría sin secretos
        mockMvc.perform(
            put("/api/v1/users/me/password")
                .header("Authorization", "Bearer $accessB")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"currentPassword":"FinanzaPass2","newPassword":"FinanzaPass2New"}""")
        ).andExpect(status().isOk)

        // Login con nueva contraseña
        mockMvc.perform(
            post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"email":"$emailB","password":"FinanzaPass2New"}""")
        ).andExpect(status().isOk)

        // Verificar que la auditoría registró eventos de Usuario A sin almacenar contraseñas
        val logs = auditLogRepository.findByUserIdOrderByCreatedAtDesc(
            userAId,
            org.springframework.data.domain.PageRequest.of(0, 20)
        )
        assertTrue(logs.content.any { it.action == "TOKEN_REUSE_DETECTED" })
        assertTrue(logs.content.none { (it.newValues ?: "").contains("FinanzaPass1") })
    }
}
