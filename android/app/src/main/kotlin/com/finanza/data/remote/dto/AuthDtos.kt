package com.finanza.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class RegisterRequestDto(
    val email: String,
    val password: String,
    val fullName: String,
    val phone: String? = null,
    val defaultCurrency: String = "PEN",
    val deviceId: String? = null,
    val deviceName: String? = null,
    val platform: String = "ANDROID",
    val appVersion: String? = null
)

@Serializable
data class LoginRequestDto(
    val email: String,
    val password: String,
    val deviceId: String? = null,
    val deviceName: String? = null,
    val platform: String = "ANDROID",
    val appVersion: String? = null
)

@Serializable
data class RefreshTokenRequestDto(
    val refreshToken: String
)

@Serializable
data class LogoutRequestDto(
    val refreshToken: String? = null
)

@Serializable
data class ForgotPasswordRequestDto(
    val email: String
)

@Serializable
data class VerifyResetCodeRequestDto(
    val email: String,
    val code: String
)

@Serializable
data class ResetPasswordRequestDto(
    val email: String,
    val code: String,
    val newPassword: String
)

@Serializable
data class AuthUserSummaryDto(
    val id: Long,
    val email: String,
    val fullName: String,
    val defaultCurrency: String,
    val timezone: String,
    val themePreference: String = "DARK"
)

@Serializable
data class AuthResponseDto(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String = "Bearer",
    val expiresInSeconds: Long,
    val user: AuthUserSummaryDto
)

@Serializable
data class UserSessionDto(
    val deviceId: Long,
    val deviceIdentifier: String,
    val deviceName: String,
    val platform: String,
    val appVersion: String? = null,
    val lastIpAddress: String? = null,
    val lastSeenAt: String,
    val currentSession: Boolean
)

@Serializable
data class UserProfileDto(
    val id: Long,
    val email: String,
    val fullName: String,
    val phone: String? = null,
    val avatarUrl: String? = null,
    val defaultCurrency: String,
    val timezone: String,
    val themePreference: String = "DARK",
    val lastLoginAt: String? = null,
    val createdAt: String
)

@Serializable
data class UpdateProfileRequestDto(
    val fullName: String,
    val phone: String? = null,
    val defaultCurrency: String? = null,
    val timezone: String? = null,
    val themePreference: String? = null
)

@Serializable
data class ChangePasswordRequestDto(
    val currentPassword: String,
    val newPassword: String
)
