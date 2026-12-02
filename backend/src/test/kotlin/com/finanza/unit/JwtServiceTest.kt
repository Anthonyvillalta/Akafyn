package com.finanza.unit

import com.finanza.common.exception.InvalidTokenException
import com.finanza.config.FinanzaProperties
import com.finanza.security.JwtService
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class JwtServiceTest {

    private fun buildProperties(expirationSeconds: Long = 900L): FinanzaProperties = FinanzaProperties(
        security = FinanzaProperties.SecurityProps(
            jwt = FinanzaProperties.JwtProps(
                secret = "FinanzaUnitTestSecretKey2026MustBeAtLeast32Bytes!",
                issuer = "finanza-api",
                accessExpirationSeconds = expirationSeconds,
                refreshExpirationSeconds = 3600L
            )
        )
    )

    @Test
    fun `should generate and parse valid access token with userId and deviceId`() {
        val service = JwtService(buildProperties())
        val token = service.generateAccessToken(userId = 42L, email = "ana@finanza.pe", deviceId = 7L)

        val parsed = service.parseAccessToken(token)
        assertEquals(42L, parsed.userId)
        assertEquals("ana@finanza.pe", parsed.email)
        assertEquals(7L, parsed.deviceId)
    }

    @Test
    fun `should reject tampered JWT token`() {
        val service = JwtService(buildProperties())
        val token = service.generateAccessToken(userId = 42L, email = "ana@finanza.pe", deviceId = null)
        val tampered = token.dropLast(4) + "abcd"

        assertThrows(InvalidTokenException::class.java) {
            service.parseAccessToken(tampered)
        }
    }

    @Test
    fun `should reject expired JWT token`() {
        val service = JwtService(buildProperties(expirationSeconds = -10L))
        val expiredToken = service.generateAccessToken(userId = 42L, email = "ana@finanza.pe", deviceId = null)

        assertThrows(InvalidTokenException::class.java) {
            service.parseAccessToken(expiredToken)
        }
    }
}
