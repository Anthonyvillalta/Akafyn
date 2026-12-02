package com.finanza.user.service

import com.finanza.auth.service.RefreshTokenService
import com.finanza.common.audit.AuditService
import com.finanza.common.exception.BusinessRuleException
import com.finanza.common.exception.InvalidCredentialsException
import com.finanza.common.exception.ResourceNotFoundException
import com.finanza.common.util.MoneyUtils
import com.finanza.user.dto.ChangePasswordRequest
import com.finanza.user.dto.UpdateProfileRequest
import com.finanza.user.dto.UserProfileDto
import com.finanza.user.entity.UserEntity
import com.finanza.user.repository.UserRepository
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.ZoneId

/**
 * Servicio de gestión de perfil y credenciales del usuario autenticado.
 */
@Service
class UserService(
    private val userRepository: UserRepository,
    private val refreshTokenService: RefreshTokenService,
    private val passwordEncoder: PasswordEncoder,
    private val auditService: AuditService
) {

    @Transactional(readOnly = true)
    fun getProfile(userId: Long): UserProfileDto {
        val user = userRepository.findById(userId).orElseThrow {
            ResourceNotFoundException("Usuario no encontrado")
        }
        return user.toDto()
    }

    @Transactional
    fun updateProfile(
        userId: Long,
        request: UpdateProfileRequest,
        ipAddress: String?,
        userAgent: String?
    ): UserProfileDto {
        val user = userRepository.findById(userId).orElseThrow {
            ResourceNotFoundException("Usuario no encontrado")
        }

        val oldSnapshot = mapOf(
            "fullName" to user.fullName,
            "phone" to user.phone,
            "defaultCurrency" to user.defaultCurrency,
            "timezone" to user.timezone,
            "themePreference" to user.themePreference.name
        )

        user.fullName = request.fullName.trim()
        user.phone = request.phone?.trim()?.ifBlank { null }

        if (!request.defaultCurrency.isNullOrBlank()) {
            user.defaultCurrency = MoneyUtils.normalizeCurrency(request.defaultCurrency)
        }

        if (!request.timezone.isNullOrBlank()) {
            val tz = request.timezone.trim()
            runCatching { ZoneId.of(tz) }.getOrElse {
                throw BusinessRuleException(
                    "Zona horaria inválida: $tz",
                    fieldErrors = mapOf("timezone" to "Zona horaria IANA inválida")
                )
            }
            user.timezone = tz
        }

        if (request.themePreference != null) {
            user.themePreference = request.themePreference
        }

        user.updatedAt = Instant.now()
        val saved = userRepository.save(user)

        auditService.record(
            userId = userId,
            entityName = "USER",
            entityId = userId,
            action = "PROFILE_UPDATED",
            oldValues = oldSnapshot,
            newValues = mapOf(
                "fullName" to saved.fullName,
                "phone" to saved.phone,
                "defaultCurrency" to saved.defaultCurrency,
                "timezone" to saved.timezone,
                "themePreference" to saved.themePreference.name
            ),
            ipAddress = ipAddress,
            userAgent = userAgent
        )

        return saved.toDto()
    }

    @Transactional
    fun changePassword(
        userId: Long,
        request: ChangePasswordRequest,
        ipAddress: String?,
        userAgent: String?
    ) {
        val user = userRepository.findById(userId).orElseThrow {
            ResourceNotFoundException("Usuario no encontrado")
        }

        if (!passwordEncoder.matches(request.currentPassword, user.passwordHash)) {
            throw InvalidCredentialsException("La contraseña actual es incorrecta")
        }

        if (passwordEncoder.matches(request.newPassword, user.passwordHash)) {
            throw BusinessRuleException(
                "La nueva contraseña debe ser diferente a la actual",
                fieldErrors = mapOf("newPassword" to "Debe ser distinta a la contraseña actual")
            )
        }

        user.passwordHash = passwordEncoder.encode(request.newPassword)
        user.updatedAt = Instant.now()
        userRepository.save(user)

        // Revoca refresh tokens activos tras cambio de contraseña para forzar reautenticación segura
        refreshTokenService.revokeAllForUser(userId, "PASSWORD_CHANGED")

        auditService.record(
            userId = userId,
            entityName = "USER",
            entityId = userId,
            action = "PASSWORD_CHANGED",
            ipAddress = ipAddress,
            userAgent = userAgent
        )
    }

    private fun UserEntity.toDto(): UserProfileDto = UserProfileDto(
        id = requireNotNull(id),
        email = email,
        fullName = fullName,
        phone = phone,
        avatarUrl = avatarUrl,
        defaultCurrency = defaultCurrency,
        timezone = timezone,
        themePreference = themePreference,
        lastLoginAt = lastLoginAt,
        createdAt = createdAt
    )
}
