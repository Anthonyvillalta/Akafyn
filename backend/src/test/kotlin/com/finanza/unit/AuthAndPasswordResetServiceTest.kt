package com.finanza.unit

import com.finanza.auth.dto.LoginRequest
import com.finanza.auth.dto.RegisterRequest
import com.finanza.auth.entity.PasswordResetCodeEntity
import com.finanza.auth.entity.RefreshTokenEntity
import com.finanza.auth.repository.PasswordResetCodeRepository
import com.finanza.auth.repository.UserDeviceRepository
import com.finanza.auth.service.AuthService
import com.finanza.auth.service.IssuedRefreshToken
import com.finanza.auth.service.PasswordResetService
import com.finanza.auth.service.RefreshTokenService
import com.finanza.common.audit.AuditService
import com.finanza.common.exception.AccountLockedException
import com.finanza.common.exception.BusinessRuleException
import com.finanza.common.exception.DuplicateResourceException
import com.finanza.common.exception.InvalidCredentialsException
import com.finanza.common.util.HashUtils
import com.finanza.config.FinanzaProperties
import com.finanza.notification.repository.NotificationPreferenceRepository
import com.finanza.notification.service.MailNotificationService
import com.finanza.security.JwtService
import com.finanza.user.entity.UserEntity
import com.finanza.user.entity.UserStatus
import com.finanza.user.repository.UserRepository
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import java.time.Instant

class AuthAndPasswordResetServiceTest {

    private val userRepo: UserRepository = mockk()
    private val deviceRepo: UserDeviceRepository = mockk()
    private val notifPrefRepo: NotificationPreferenceRepository = mockk()
    private val refreshTokenService: RefreshTokenService = mockk()
    private val resetCodeRepo: PasswordResetCodeRepository = mockk()
    private val mailService: MailNotificationService = mockk()
    private val auditService: AuditService = mockk()
    private val encoder = BCryptPasswordEncoder(4)
    private val props = FinanzaProperties(
        security = FinanzaProperties.SecurityProps(
            jwt = FinanzaProperties.JwtProps(secret = "FinanzaUnitTestSecretKey2026MustBeAtLeast32Bytes!")
        )
    )
    private val jwtService = JwtService(props)

    private val authService = AuthService(
        userRepo,
        deviceRepo,
        notifPrefRepo,
        refreshTokenService,
        jwtService,
        encoder,
        auditService,
        props
    )

    private val resetService = PasswordResetService(
        userRepo,
        resetCodeRepo,
        refreshTokenService,
        mailService,
        encoder,
        auditService
    )

    @Test
    fun `register should hash password with BCrypt, create notification preferences, and reject duplicate email`() {
        every { userRepo.existsByEmailIgnoreCase("carlos@finanza.pe") } returns false
        every { userRepo.save(any()) } answers {
            val u = firstArg<UserEntity>()
            UserEntity(
                id = 100L,
                email = u.email,
                passwordHash = u.passwordHash,
                fullName = u.fullName,
                defaultCurrency = u.defaultCurrency,
                timezone = u.timezone
            )
        }
        every { notifPrefRepo.save(any()) } answers { firstArg() }
        every { refreshTokenService.issueNewToken(100L, null, any()) } returns IssuedRefreshToken(
            "raw-rt",
            RefreshTokenEntity(id = 1L, userId = 100L, tokenHash = "h", familyId = "f", expiresAt = Instant.now().plusSeconds(60))
        )
        every { auditService.record(any(), any(), any(), any(), any(), any(), any(), any()) } just runs

        val res = authService.register(
            RegisterRequest(email = "Carlos@finanza.pe", password = "Password123", fullName = "Carlos Pérez"),
            "127.0.0.1",
            "Test"
        )

        assertEquals("carlos@finanza.pe", res.user.email)
        assertEquals("PEN", res.user.defaultCurrency)
        assertTrue(res.accessToken.isNotBlank())
        verify(exactly = 1) { notifPrefRepo.save(any()) }

        every { userRepo.existsByEmailIgnoreCase("carlos@finanza.pe") } returns true
        assertThrows(DuplicateResourceException::class.java) {
            authService.register(
                RegisterRequest(email = "carlos@finanza.pe", password = "Password123", fullName = "Carlos Pérez"),
                null,
                null
            )
        }
    }

    @Test
    fun `login should lock user account after 5 consecutive failed password attempts`() {
        val user = UserEntity(
            id = 5L,
            email = "luis@finanza.pe",
            passwordHash = encoder.encode("CorrectPass1"),
            fullName = "Luis",
            failedLoginAttempts = 4
        )
        every { userRepo.findByEmailIgnoreCase("luis@finanza.pe") } returns user
        every { userRepo.save(any()) } answers { firstArg() }
        every { auditService.record(any(), any(), any(), any(), any(), any(), any(), any()) } just runs

        assertThrows(AccountLockedException::class.java) {
            authService.login(LoginRequest("luis@finanza.pe", "WrongPass1"), "127.0.0.1", "Test")
        }

        assertEquals(UserStatus.LOCKED, user.status)
        assertNotNull(user.lockedUntil)
        verify(exactly = 1) { auditService.record(5L, "USER", 5L, "ACCOUNT_LOCKED", any(), any(), any(), any()) }
    }

    @Test
    fun `password reset should revoke active OTP after 5 wrong attempts and reset password on valid OTP`() {
        val user = UserEntity(
            id = 8L,
            email = "maria@finanza.pe",
            passwordHash = encoder.encode("OldPass123"),
            fullName = "María"
        )
        val otpEntry = PasswordResetCodeEntity(
            id = 20L,
            userId = 8L,
            codeHash = HashUtils.sha256Hex("654321"),
            expiresAt = Instant.now().plusSeconds(600),
            attempts = 4
        )

        every { userRepo.findByEmailIgnoreCase("maria@finanza.pe") } returns user
        every { resetCodeRepo.findTopByUserIdAndUsedAtIsNullAndRevokedAtIsNullOrderByCreatedAtDesc(8L) } returns otpEntry
        every { resetCodeRepo.save(any()) } answers { firstArg() }

        assertThrows(BusinessRuleException::class.java) {
            resetService.verifyCode("maria@finanza.pe", "000000")
        }
        assertEquals(5, otpEntry.attempts)
        assertNotNull(otpEntry.revokedAt)

        val freshOtp = PasswordResetCodeEntity(
            id = 21L,
            userId = 8L,
            codeHash = HashUtils.sha256Hex("123456"),
            expiresAt = Instant.now().plusSeconds(600),
            attempts = 0
        )
        every { resetCodeRepo.findTopByUserIdAndUsedAtIsNullAndRevokedAtIsNullOrderByCreatedAtDesc(8L) } returns freshOtp
        every { userRepo.save(any()) } answers { firstArg() }
        every { refreshTokenService.revokeAllForUser(8L, "PASSWORD_RESET") } returns 2
        every { auditService.record(any(), any(), any(), any(), any(), any(), any(), any()) } just runs

        resetService.resetPassword("maria@finanza.pe", "123456", "NewPass999", "127.0.0.1", "Test")

        assertTrue(encoder.matches("NewPass999", user.passwordHash))
        assertNotNull(freshOtp.usedAt)
        verify(exactly = 1) { refreshTokenService.revokeAllForUser(8L, "PASSWORD_RESET") }
    }

    @Test
    fun `login should fail with InvalidCredentialsException when user does not exist`() {
        every { userRepo.findByEmailIgnoreCase("missing@finanza.pe") } returns null
        assertThrows(InvalidCredentialsException::class.java) {
            authService.login(LoginRequest("missing@finanza.pe", "SomePass1"), null, null)
        }
    }
}
