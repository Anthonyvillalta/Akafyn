package com.finanza.auth.dto

import com.finanza.user.entity.ThemePreference
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.time.Instant

const val PASSWORD_REGEX = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,72}$"
const val PASSWORD_MESSAGE = "La contraseña debe tener entre 8 y 72 caracteres e incluir mayúscula, minúscula y número"

data class RegisterRequest(
    @field:NotBlank(message = "El correo electrónico es obligatorio")
    @field:Email(message = "El formato del correo electrónico es inválido")
    @field:Size(max = 180, message = "El correo no puede exceder 180 caracteres")
    val email: String,

    @field:NotBlank(message = "La contraseña es obligatoria")
    @field:Pattern(regexp = PASSWORD_REGEX, message = PASSWORD_MESSAGE)
    val password: String,

    @field:NotBlank(message = "El nombre completo es obligatorio")
    @field:Size(min = 2, max = 120, message = "El nombre completo debe tener entre 2 y 120 caracteres")
    val fullName: String,

    @field:Size(max = 30, message = "El teléfono no puede exceder 30 caracteres")
    val phone: String? = null,

    @field:Size(min = 3, max = 3, message = "La moneda predeterminada debe tener 3 caracteres")
    val defaultCurrency: String? = "PEN",

    @field:Size(max = 128)
    val deviceId: String? = null,

    @field:Size(max = 120)
    val deviceName: String? = null,

    @field:Size(max = 30)
    val platform: String? = "ANDROID",

    @field:Size(max = 30)
    val appVersion: String? = null
) {
    override fun toString(): String = "RegisterRequest(email='***', fullName='$fullName')"
}

data class LoginRequest(
    @field:NotBlank(message = "El correo electrónico es obligatorio")
    @field:Email(message = "El formato del correo electrónico es inválido")
    val email: String,

    @field:NotBlank(message = "La contraseña es obligatoria")
    val password: String,

    @field:Size(max = 128)
    val deviceId: String? = null,

    @field:Size(max = 120)
    val deviceName: String? = null,

    @field:Size(max = 30)
    val platform: String? = "ANDROID",

    @field:Size(max = 30)
    val appVersion: String? = null
) {
    override fun toString(): String = "LoginRequest(email='***')"
}

data class RefreshTokenRequest(
    @field:NotBlank(message = "El refresh token es obligatorio")
    val refreshToken: String
) {
    override fun toString(): String = "RefreshTokenRequest(refreshToken='***')"
}

data class LogoutRequest(
    val refreshToken: String? = null
) {
    override fun toString(): String = "LogoutRequest(refreshToken='***')"
}

data class ForgotPasswordRequest(
    @field:NotBlank(message = "El correo electrónico es obligatorio")
    @field:Email(message = "El formato del correo electrónico es inválido")
    val email: String
)

data class VerifyResetCodeRequest(
    @field:NotBlank(message = "El correo electrónico es obligatorio")
    @field:Email(message = "El formato del correo electrónico es inválido")
    val email: String,

    @field:NotBlank(message = "El código de verificación es obligatorio")
    @field:Pattern(regexp = "^\\d{6}$", message = "El código debe tener exactamente 6 dígitos")
    val code: String
) {
    override fun toString(): String = "VerifyResetCodeRequest(email='***')"
}

data class ResetPasswordRequest(
    @field:NotBlank(message = "El correo electrónico es obligatorio")
    @field:Email(message = "El formato del correo electrónico es inválido")
    val email: String,

    @field:NotBlank(message = "El código de verificación es obligatorio")
    @field:Pattern(regexp = "^\\d{6}$", message = "El código debe tener exactamente 6 dígitos")
    val code: String,

    @field:NotBlank(message = "La nueva contraseña es obligatoria")
    @field:Pattern(regexp = PASSWORD_REGEX, message = PASSWORD_MESSAGE)
    val newPassword: String
) {
    override fun toString(): String = "ResetPasswordRequest(email='***')"
}

data class AuthUserSummary(
    val id: Long,
    val email: String,
    val fullName: String,
    val defaultCurrency: String,
    val timezone: String,
    val themePreference: ThemePreference
)

data class AuthResponse(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String = "Bearer",
    val expiresInSeconds: Long,
    val user: AuthUserSummary
) {
    override fun toString(): String = "AuthResponse(userId=${user.id}, expiresInSeconds=$expiresInSeconds)"
}

data class UserSessionDto(
    val deviceId: Long,
    val deviceIdentifier: String,
    val deviceName: String,
    val platform: String,
    val appVersion: String?,
    val lastIpAddress: String?,
    val lastSeenAt: Instant,
    val currentSession: Boolean
)
