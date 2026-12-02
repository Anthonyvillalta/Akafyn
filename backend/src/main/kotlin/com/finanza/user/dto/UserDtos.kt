package com.finanza.user.dto

import com.finanza.auth.dto.PASSWORD_MESSAGE
import com.finanza.auth.dto.PASSWORD_REGEX
import com.finanza.user.entity.ThemePreference
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.time.Instant

data class UserProfileDto(
    val id: Long,
    val email: String,
    val fullName: String,
    val phone: String?,
    val avatarUrl: String?,
    val defaultCurrency: String,
    val timezone: String,
    val themePreference: ThemePreference,
    val lastLoginAt: Instant?,
    val createdAt: Instant
)

data class UpdateProfileRequest(
    @field:NotBlank(message = "El nombre completo es obligatorio")
    @field:Size(min = 2, max = 120, message = "El nombre completo debe tener entre 2 y 120 caracteres")
    val fullName: String,

    @field:Size(max = 30, message = "El teléfono no puede exceder 30 caracteres")
    val phone: String? = null,

    @field:Size(min = 3, max = 3, message = "La moneda debe tener 3 caracteres ISO-4217")
    val defaultCurrency: String? = null,

    @field:Size(max = 60, message = "La zona horaria no puede exceder 60 caracteres")
    val timezone: String? = null,

    val themePreference: ThemePreference? = null
)

data class ChangePasswordRequest(
    @field:NotBlank(message = "La contraseña actual es obligatoria")
    val currentPassword: String,

    @field:NotBlank(message = "La nueva contraseña es obligatoria")
    @field:Pattern(regexp = PASSWORD_REGEX, message = PASSWORD_MESSAGE)
    val newPassword: String
) {
    override fun toString(): String = "ChangePasswordRequest(masked)"
}
