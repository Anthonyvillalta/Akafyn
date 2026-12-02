package com.finanza.auth.service

import com.finanza.auth.dto.AuthResponse
import com.finanza.auth.dto.AuthUserSummary
import com.finanza.auth.dto.LoginRequest
import com.finanza.auth.dto.RefreshTokenRequest
import com.finanza.auth.dto.RegisterRequest
import com.finanza.auth.dto.UserSessionDto
import com.finanza.auth.entity.UserDeviceEntity
import com.finanza.auth.repository.UserDeviceRepository
import com.finanza.common.audit.AuditService
import com.finanza.common.exception.AccountLockedException
import com.finanza.common.exception.DuplicateResourceException
import com.finanza.common.exception.InvalidCredentialsException
import com.finanza.common.exception.InvalidTokenException
import com.finanza.common.exception.ResourceNotFoundException
import com.finanza.common.util.MoneyUtils
import com.finanza.config.FinanzaProperties
import com.finanza.notification.entity.NotificationPreferenceEntity
import com.finanza.notification.repository.NotificationPreferenceRepository
import com.finanza.security.JwtService
import com.finanza.user.entity.UserEntity
import com.finanza.user.entity.UserStatus
import com.finanza.user.repository.UserRepository
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant

/**
 * Servicio central de autenticación, registro, rotación de sesiones y gestión de dispositivos.
 */
@Service
class AuthService(
    private val userRepository: UserRepository,
    private val userDeviceRepository: UserDeviceRepository,
    private val notificationPreferenceRepository: NotificationPreferenceRepository,
    private val refreshTokenService: RefreshTokenService,
    private val jwtService: JwtService,
    private val passwordEncoder: PasswordEncoder,
    private val auditService: AuditService,
    private val properties: FinanzaProperties
) {

    companion object {
        private const val MAX_FAILED_ATTEMPTS = 5
        private val LOCK_DURATION: Duration = Duration.ofMinutes(15)
    }

    @Transactional
    fun register(request: RegisterRequest, ipAddress: String?, userAgent: String?): AuthResponse {
        val normalizedEmail = request.email.trim().lowercase()
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw DuplicateResourceException(
                "Ya existe una cuenta registrada con este correo electrónico",
                fieldErrors = mapOf("email" to "Correo ya registrado")
            )
        }

        val currency = MoneyUtils.normalizeCurrency(request.defaultCurrency ?: properties.defaults.currency)
        val now = Instant.now()

        val savedUser = userRepository.save(
            UserEntity(
                email = normalizedEmail,
                passwordHash = passwordEncoder.encode(request.password),
                fullName = request.fullName.trim(),
                phone = request.phone?.trim()?.ifBlank { null },
                defaultCurrency = currency,
                timezone = properties.defaults.timezone,
                lastLoginAt = now,
                createdAt = now,
                updatedAt = now
            )
        )

        val userId = requireNotNull(savedUser.id)
        notificationPreferenceRepository.save(NotificationPreferenceEntity(userId = userId))

        val device = upsertDevice(
            userId = userId,
            deviceIdentifier = request.deviceId,
            deviceName = request.deviceName,
            platform = request.platform,
            appVersion = request.appVersion,
            ipAddress = ipAddress
        )

        val deviceId = device?.id
        val accessToken = jwtService.generateAccessToken(userId, savedUser.email, deviceId)
        val refreshToken = refreshTokenService.issueNewToken(userId, deviceId)

        auditService.record(
            userId = userId,
            entityName = "USER",
            entityId = userId,
            action = "USER_REGISTERED",
            newValues = mapOf("email" to savedUser.email, "defaultCurrency" to savedUser.defaultCurrency),
            ipAddress = ipAddress,
            userAgent = userAgent
        )

        return buildAuthResponse(savedUser, accessToken, refreshToken.rawToken)
    }

    @Transactional(noRollbackFor = [InvalidCredentialsException::class, AccountLockedException::class])
    fun login(request: LoginRequest, ipAddress: String?, userAgent: String?): AuthResponse {
        val normalizedEmail = request.email.trim().lowercase()
        val user = userRepository.findByEmailIgnoreCase(normalizedEmail)
            ?: throw InvalidCredentialsException()

        val now = Instant.now()
        if (user.status == UserStatus.DISABLED) {
            throw InvalidCredentialsException("La cuenta se encuentra deshabilitada")
        }

        if (user.lockedUntil != null && user.lockedUntil!!.isAfter(now)) {
            throw AccountLockedException()
        }

        if (!passwordEncoder.matches(request.password, user.passwordHash)) {
            user.failedLoginAttempts += 1
            if (user.failedLoginAttempts >= MAX_FAILED_ATTEMPTS) {
                user.lockedUntil = now.plus(LOCK_DURATION)
                user.status = UserStatus.LOCKED
                userRepository.save(user)
                auditService.record(
                    userId = user.id,
                    entityName = "USER",
                    entityId = requireNotNull(user.id),
                    action = "ACCOUNT_LOCKED",
                    ipAddress = ipAddress,
                    userAgent = userAgent
                )
                throw AccountLockedException()
            }
            user.updatedAt = now
            userRepository.save(user)
            throw InvalidCredentialsException()
        }

        user.failedLoginAttempts = 0
        user.lockedUntil = null
        if (user.status == UserStatus.LOCKED) {
            user.status = UserStatus.ACTIVE
        }
        user.lastLoginAt = now
        user.updatedAt = now
        userRepository.save(user)

        val userId = requireNotNull(user.id)
        val device = upsertDevice(
            userId = userId,
            deviceIdentifier = request.deviceId,
            deviceName = request.deviceName,
            platform = request.platform,
            appVersion = request.appVersion,
            ipAddress = ipAddress
        )

        val deviceId = device?.id
        val accessToken = jwtService.generateAccessToken(userId, user.email, deviceId)
        val refreshToken = refreshTokenService.issueNewToken(userId, deviceId)

        auditService.record(
            userId = userId,
            entityName = "USER",
            entityId = userId,
            action = "USER_LOGIN",
            newValues = mapOf("deviceId" to deviceId),
            ipAddress = ipAddress,
            userAgent = userAgent
        )

        return buildAuthResponse(user, accessToken, refreshToken.rawToken)
    }

    @Transactional(noRollbackFor = [InvalidTokenException::class])
    fun refresh(request: RefreshTokenRequest, ipAddress: String?, userAgent: String?): AuthResponse {
        val rotated = refreshTokenService.rotateToken(request.refreshToken, ipAddress, userAgent)
        val user = userRepository.findById(rotated.userId).orElseThrow {
            InvalidTokenException("Usuario no encontrado para el token")
        }
        if (user.status != UserStatus.ACTIVE) {
            throw InvalidTokenException("La cuenta no se encuentra activa")
        }
        val accessToken = jwtService.generateAccessToken(
            userId = requireNotNull(user.id),
            email = user.email,
            deviceId = rotated.deviceId
        )
        return buildAuthResponse(user, accessToken, rotated.newRawToken)
    }

    @Transactional
    fun logout(userId: Long, refreshToken: String?, deviceId: Long?, ipAddress: String?, userAgent: String?) {
        if (!refreshToken.isNullOrBlank()) {
            refreshTokenService.revokeByRawToken(refreshToken, userId, "LOGOUT")
        } else if (deviceId != null) {
            refreshTokenService.revokeAllForDevice(userId, deviceId, "LOGOUT_DEVICE")
        }
        auditService.record(
            userId = userId,
            entityName = "SESSION",
            entityId = deviceId ?: userId,
            action = "LOGOUT",
            ipAddress = ipAddress,
            userAgent = userAgent
        )
    }

    @Transactional
    fun logoutAll(userId: Long, ipAddress: String?, userAgent: String?) {
        refreshTokenService.revokeAllForUser(userId, "LOGOUT_ALL")
        auditService.record(
            userId = userId,
            entityName = "USER",
            entityId = userId,
            action = "LOGOUT_ALL",
            ipAddress = ipAddress,
            userAgent = userAgent
        )
    }

    @Transactional(readOnly = true)
    fun listSessions(userId: Long, currentDeviceId: Long?): List<UserSessionDto> =
        userDeviceRepository.findByUserIdAndRevokedAtIsNullOrderByLastSeenAtDesc(userId).map { device ->
            val id = requireNotNull(device.id)
            UserSessionDto(
                deviceId = id,
                deviceIdentifier = device.deviceIdentifier,
                deviceName = device.deviceName,
                platform = device.platform,
                appVersion = device.appVersion,
                lastIpAddress = device.lastIpAddress,
                lastSeenAt = device.lastSeenAt,
                currentSession = currentDeviceId != null && currentDeviceId == id
            )
        }

    @Transactional
    fun revokeSession(userId: Long, deviceId: Long, ipAddress: String?, userAgent: String?) {
        val device = userDeviceRepository.findByIdAndUserId(deviceId, userId)
            ?: throw ResourceNotFoundException("La sesión del dispositivo no existe")
        val now = Instant.now()
        device.revokedAt = now
        device.trusted = false
        device.updatedAt = now
        userDeviceRepository.save(device)

        refreshTokenService.revokeAllForDevice(userId, deviceId, "SESSION_REVOKED_BY_USER")

        auditService.record(
            userId = userId,
            entityName = "USER_DEVICE",
            entityId = deviceId,
            action = "DEVICE_SESSION_REVOKED",
            ipAddress = ipAddress,
            userAgent = userAgent
        )
    }

    private fun upsertDevice(
        userId: Long,
        deviceIdentifier: String?,
        deviceName: String?,
        platform: String?,
        appVersion: String?,
        ipAddress: String?
    ): UserDeviceEntity? {
        val cleanIdentifier = deviceIdentifier?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val now = Instant.now()
        val existing = userDeviceRepository.findByUserIdAndDeviceIdentifier(userId, cleanIdentifier)
        val cleanName = deviceName?.trim()?.ifBlank { "Dispositivo Android" } ?: "Dispositivo Android"
        val cleanPlatform = platform?.trim()?.ifBlank { "ANDROID" }?.uppercase() ?: "ANDROID"

        return if (existing != null) {
            existing.deviceName = cleanName
            existing.platform = cleanPlatform
            existing.appVersion = appVersion?.trim()?.ifBlank { null }
            existing.lastIpAddress = ipAddress?.take(45)
            existing.lastSeenAt = now
            existing.revokedAt = null
            existing.trusted = true
            existing.updatedAt = now
            userDeviceRepository.save(existing)
        } else {
            userDeviceRepository.save(
                UserDeviceEntity(
                    userId = userId,
                    deviceIdentifier = cleanIdentifier.take(128),
                    deviceName = cleanName.take(120),
                    platform = cleanPlatform.take(30),
                    appVersion = appVersion?.trim()?.take(30),
                    lastIpAddress = ipAddress?.take(45),
                    lastSeenAt = now,
                    trusted = true,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
    }

    private fun buildAuthResponse(user: UserEntity, accessToken: String, refreshToken: String): AuthResponse =
        AuthResponse(
            accessToken = accessToken,
            refreshToken = refreshToken,
            expiresInSeconds = jwtService.accessExpirationSeconds(),
            user = AuthUserSummary(
                id = requireNotNull(user.id),
                email = user.email,
                fullName = user.fullName,
                defaultCurrency = user.defaultCurrency,
                timezone = user.timezone,
                themePreference = user.themePreference
            )
        )
}
