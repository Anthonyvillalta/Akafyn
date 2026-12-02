package com.finanza.auth.service

import com.finanza.auth.entity.PasswordResetCodeEntity
import com.finanza.auth.repository.PasswordResetCodeRepository
import com.finanza.common.audit.AuditService
import com.finanza.common.exception.BusinessRuleException
import com.finanza.common.util.HashUtils
import com.finanza.notification.service.MailNotificationService
import com.finanza.user.entity.UserStatus
import com.finanza.user.repository.UserRepository
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant

/**
 * Servicio de recuperación y restablecimiento de contraseña mediante código OTP enviado al correo.
 */
@Service
class PasswordResetService(
    private val userRepository: UserRepository,
    private val passwordResetCodeRepository: PasswordResetCodeRepository,
    private val refreshTokenService: RefreshTokenService,
    private val mailNotificationService: MailNotificationService,
    private val passwordEncoder: PasswordEncoder,
    private val auditService: AuditService
) {

    companion object {
        private val CODE_TTL: Duration = Duration.ofMinutes(15)
        private const val MAX_ATTEMPTS = 5
    }

    @Transactional
    fun requestPasswordReset(email: String, ipAddress: String?, userAgent: String?) {
        val user = userRepository.findByEmailIgnoreCase(email.trim()) ?: return
        if (user.status == UserStatus.DISABLED) return

        val userId = requireNotNull(user.id)
        val now = Instant.now()

        passwordResetCodeRepository.revokeActiveCodesForUser(userId, now)

        val rawOtp = HashUtils.generateNumericOtp(6)
        val codeHash = HashUtils.sha256Hex(rawOtp)

        val saved = passwordResetCodeRepository.save(
            PasswordResetCodeEntity(
                userId = userId,
                codeHash = codeHash,
                expiresAt = now.plus(CODE_TTL),
                createdAt = now
            )
        )

        auditService.record(
            userId = userId,
            entityName = "PASSWORD_RESET",
            entityId = requireNotNull(saved.id),
            action = "RESET_CODE_REQUESTED",
            ipAddress = ipAddress,
            userAgent = userAgent
        )

        mailNotificationService.sendPasswordResetCode(
            recipientEmail = user.email,
            fullName = user.fullName,
            otpCode = rawOtp
        )
    }

    @Transactional(noRollbackFor = [BusinessRuleException::class])
    fun verifyCode(email: String, code: String) {
        val user = userRepository.findByEmailIgnoreCase(email.trim())
            ?: throw BusinessRuleException("Código inválido o expirado")
        validateOtpEntity(requireNotNull(user.id), code)
    }

    @Transactional(noRollbackFor = [BusinessRuleException::class])
    fun resetPassword(
        email: String,
        code: String,
        newPassword: String,
        ipAddress: String?,
        userAgent: String?
    ) {
        val user = userRepository.findByEmailIgnoreCase(email.trim())
            ?: throw BusinessRuleException("Código inválido o expirado")

        val userId = requireNotNull(user.id)
        val resetEntity = validateOtpEntity(userId, code)
        val now = Instant.now()

        user.passwordHash = passwordEncoder.encode(newPassword)
        user.failedLoginAttempts = 0
        user.lockedUntil = null
        if (user.status == UserStatus.LOCKED) {
            user.status = UserStatus.ACTIVE
        }
        user.updatedAt = now
        userRepository.save(user)

        resetEntity.usedAt = now
        passwordResetCodeRepository.save(resetEntity)

        refreshTokenService.revokeAllForUser(userId, "PASSWORD_RESET")

        auditService.record(
            userId = userId,
            entityName = "USER",
            entityId = userId,
            action = "PASSWORD_RESET_COMPLETED",
            ipAddress = ipAddress,
            userAgent = userAgent
        )
    }

    private fun validateOtpEntity(userId: Long, rawCode: String): PasswordResetCodeEntity {
        val now = Instant.now()
        val entry = passwordResetCodeRepository
            .findTopByUserIdAndUsedAtIsNullAndRevokedAtIsNullOrderByCreatedAtDesc(userId)
            ?: throw BusinessRuleException("Código inválido o expirado")

        if (entry.expiresAt.isBefore(now)) {
            entry.revokedAt = now
            passwordResetCodeRepository.save(entry)
            throw BusinessRuleException("El código de verificación ha expirado")
        }

        val incomingHash = HashUtils.sha256Hex(rawCode.trim())
        if (entry.codeHash != incomingHash) {
            entry.attempts += 1
            if (entry.attempts >= MAX_ATTEMPTS) {
                entry.revokedAt = now
            }
            passwordResetCodeRepository.save(entry)
            throw BusinessRuleException("Código de verificación incorrecto")
        }

        return entry
    }
}
