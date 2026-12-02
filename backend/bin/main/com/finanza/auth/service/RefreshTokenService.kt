package com.finanza.auth.service

import com.finanza.auth.entity.RefreshTokenEntity
import com.finanza.auth.repository.RefreshTokenRepository
import com.finanza.auth.repository.UserDeviceRepository
import com.finanza.common.audit.AuditService
import com.finanza.common.exception.ErrorCode
import com.finanza.common.exception.InvalidTokenException
import com.finanza.common.util.HashUtils
import com.finanza.config.FinanzaProperties
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

data class IssuedRefreshToken(
    val rawToken: String,
    val entity: RefreshTokenEntity
)

data class RotatedRefreshToken(
    val userId: Long,
    val deviceId: Long?,
    val newRawToken: String
)

/**
 * Emisión, rotación y detección de reutilización de Refresh Tokens.
 * Usa `noRollbackFor` para persistir la revocación de familia cuando se detecta robo/reutilización de token.
 */
@Service
class RefreshTokenService(
    private val refreshTokenRepository: RefreshTokenRepository,
    private val userDeviceRepository: UserDeviceRepository,
    private val auditService: AuditService,
    private val properties: FinanzaProperties
) {

    @Transactional
    fun issueNewToken(userId: Long, deviceId: Long?, familyId: String = UUID.randomUUID().toString()): IssuedRefreshToken {
        val rawToken = "${UUID.randomUUID()}.${UUID.randomUUID()}"
        val hash = HashUtils.sha256Hex(rawToken)
        val now = Instant.now()
        val expiresAt = now.plusSeconds(properties.security.jwt.refreshExpirationSeconds)

        val saved = refreshTokenRepository.save(
            RefreshTokenEntity(
                userId = userId,
                deviceId = deviceId,
                tokenHash = hash,
                familyId = familyId,
                expiresAt = expiresAt,
                createdAt = now
            )
        )
        return IssuedRefreshToken(rawToken = rawToken, entity = saved)
    }

    @Transactional(noRollbackFor = [InvalidTokenException::class])
    fun rotateToken(rawRefreshToken: String, ipAddress: String?, userAgent: String?): RotatedRefreshToken {
        val tokenHash = HashUtils.sha256Hex(rawRefreshToken.trim())
        val existing = refreshTokenRepository.findByTokenHash(tokenHash)
            ?: throw InvalidTokenException("Refresh token inválido")

        val now = Instant.now()

        if (existing.revokedAt != null) {
            // Detección de reuso: revoca toda la familia de tokens inmediatamente y audita evento de seguridad.
            refreshTokenRepository.revokeFamily(existing.familyId, now, "REUSE_DETECTED")
            auditService.record(
                userId = existing.userId,
                entityName = "REFRESH_TOKEN",
                entityId = requireNotNull(existing.id),
                action = "TOKEN_REUSE_DETECTED",
                newValues = mapOf("familyId" to existing.familyId),
                ipAddress = ipAddress,
                userAgent = userAgent
            )
            throw InvalidTokenException(
                "Se detectó reutilización de token. Por seguridad todas las sesiones de esta familia fueron cerradas.",
                ErrorCode.TOKEN_REUSE_DETECTED
            )
        }

        if (existing.expiresAt.isBefore(now)) {
            existing.revokedAt = now
            existing.revocationReason = "EXPIRED"
            refreshTokenRepository.save(existing)
            throw InvalidTokenException("El refresh token ha expirado")
        }

        val devId = existing.deviceId
        if (devId != null) {
            val device = userDeviceRepository.findByIdAndUserId(devId, existing.userId)
            if (device == null || device.revokedAt != null) {
                existing.revokedAt = now
                existing.revocationReason = "DEVICE_REVOKED"
                refreshTokenRepository.save(existing)
                throw InvalidTokenException("La sesión de este dispositivo fue revocada")
            }
            device.lastSeenAt = now
            if (!ipAddress.isNullOrBlank()) device.lastIpAddress = ipAddress.take(45)
            device.updatedAt = now
            userDeviceRepository.save(device)
        }

        val nextIssued = issueNewToken(
            userId = existing.userId,
            deviceId = existing.deviceId,
            familyId = existing.familyId
        )

        existing.revokedAt = now
        existing.revocationReason = "ROTATED"
        existing.replacedByHash = nextIssued.entity.tokenHash
        refreshTokenRepository.save(existing)

        return RotatedRefreshToken(
            userId = existing.userId,
            deviceId = existing.deviceId,
            newRawToken = nextIssued.rawToken
        )
    }

    @Transactional
    fun revokeByRawToken(rawRefreshToken: String, userId: Long, reason: String = "LOGOUT") {
        val hash = HashUtils.sha256Hex(rawRefreshToken.trim())
        val existing = refreshTokenRepository.findByTokenHash(hash) ?: return
        if (existing.userId == userId && existing.revokedAt == null) {
            existing.revokedAt = Instant.now()
            existing.revocationReason = reason
            refreshTokenRepository.save(existing)
        }
    }

    @Transactional
    fun revokeAllForUser(userId: Long, reason: String): Int =
        refreshTokenRepository.revokeAllForUser(userId, Instant.now(), reason)

    @Transactional
    fun revokeAllForDevice(userId: Long, deviceId: Long, reason: String): Int =
        refreshTokenRepository.revokeAllForDevice(userId, deviceId, Instant.now(), reason)
}
