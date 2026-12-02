package com.finanza.unit

import com.finanza.auth.entity.RefreshTokenEntity
import com.finanza.auth.entity.UserDeviceEntity
import com.finanza.auth.repository.RefreshTokenRepository
import com.finanza.auth.repository.UserDeviceRepository
import com.finanza.auth.service.RefreshTokenService
import com.finanza.common.audit.AuditService
import com.finanza.common.exception.ErrorCode
import com.finanza.common.exception.InvalidTokenException
import com.finanza.common.util.HashUtils
import com.finanza.config.FinanzaProperties
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.time.Instant

class RefreshTokenServiceTest {

    private val refreshRepo: RefreshTokenRepository = mockk()
    private val deviceRepo: UserDeviceRepository = mockk()
    private val auditService: AuditService = mockk()
    private val props = FinanzaProperties()
    private val service = RefreshTokenService(refreshRepo, deviceRepo, auditService, props)

    @Test
    fun `should rotate valid refresh token within same family`() {
        val raw = "raw-token-1"
        val hash = HashUtils.sha256Hex(raw)
        val existing = RefreshTokenEntity(
            id = 10L,
            userId = 1L,
            deviceId = 5L,
            tokenHash = hash,
            familyId = "fam-1",
            expiresAt = Instant.now().plusSeconds(3600)
        )

        every { refreshRepo.findByTokenHash(hash) } returns existing
        every { deviceRepo.findByIdAndUserId(5L, 1L) } returns UserDeviceEntity(
            id = 5L,
            userId = 1L,
            deviceIdentifier = "dev-abc",
            deviceName = "Pixel 9"
        )
        every { deviceRepo.save(any()) } answers { firstArg() }
        every { refreshRepo.save(any()) } answers { firstArg() }

        val rotated = service.rotateToken(raw, "127.0.0.1", "FinanzaAndroid")

        assertEquals(1L, rotated.userId)
        assertEquals(5L, rotated.deviceId)
        assertNotEquals(raw, rotated.newRawToken)
        assertEquals("ROTATED", existing.revocationReason)
        verify(exactly = 2) { refreshRepo.save(any()) }
    }

    @Test
    fun `should revoke entire token family and audit when revoked token is reused`() {
        val raw = "reused-token"
        val hash = HashUtils.sha256Hex(raw)
        val revoked = RefreshTokenEntity(
            id = 11L,
            userId = 1L,
            deviceId = 5L,
            tokenHash = hash,
            familyId = "fam-compromised",
            expiresAt = Instant.now().plusSeconds(3600),
            revokedAt = Instant.now().minusSeconds(60),
            revocationReason = "ROTATED"
        )

        every { refreshRepo.findByTokenHash(hash) } returns revoked
        every { refreshRepo.revokeFamily("fam-compromised", any(), "REUSE_DETECTED") } returns 2
        every { auditService.record(1L, "REFRESH_TOKEN", 11L, "TOKEN_REUSE_DETECTED", any(), any(), any(), any()) } just runs

        val ex = assertThrows(InvalidTokenException::class.java) {
            service.rotateToken(raw, "192.168.1.10", "Unknown")
        }

        assertEquals(ErrorCode.TOKEN_REUSE_DETECTED, ex.errorCode)
        verify(exactly = 1) { refreshRepo.revokeFamily("fam-compromised", any(), "REUSE_DETECTED") }
        verify(exactly = 1) {
            auditService.record(1L, "REFRESH_TOKEN", 11L, "TOKEN_REUSE_DETECTED", any(), any(), any(), any())
        }
    }
}
