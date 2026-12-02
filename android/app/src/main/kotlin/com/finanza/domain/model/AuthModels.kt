package com.finanza.domain.model

import com.finanza.core.datastore.AppThemeMode

data class AuthUser(
    val id: Long,
    val email: String,
    val fullName: String,
    val defaultCurrency: String,
    val timezone: String,
    val themePreference: AppThemeMode
)

data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val expiresInSeconds: Long,
    val user: AuthUser
)

data class UserProfile(
    val id: Long,
    val email: String,
    val fullName: String,
    val phone: String?,
    val avatarUrl: String?,
    val defaultCurrency: String,
    val timezone: String,
    val themePreference: AppThemeMode,
    val lastLoginAt: String?,
    val createdAt: String
)

data class UserSessionDevice(
    val deviceId: Long,
    val deviceIdentifier: String,
    val deviceName: String,
    val platform: String,
    val appVersion: String?,
    val lastIpAddress: String?,
    val lastSeenAt: String,
    val currentSession: Boolean
)
