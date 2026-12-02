package com.finanza.data.mapper

import com.finanza.core.datastore.AppThemeMode
import com.finanza.data.remote.dto.AuthResponseDto
import com.finanza.data.remote.dto.AuthUserSummaryDto
import com.finanza.data.remote.dto.UserProfileDto
import com.finanza.data.remote.dto.UserSessionDto
import com.finanza.domain.model.AuthSession
import com.finanza.domain.model.AuthUser
import com.finanza.domain.model.UserProfile
import com.finanza.domain.model.UserSessionDevice

fun AuthUserSummaryDto.toDomain(): AuthUser = AuthUser(
    id = id,
    email = email,
    fullName = fullName,
    defaultCurrency = defaultCurrency,
    timezone = timezone,
    themePreference = runCatching { AppThemeMode.valueOf(themePreference) }.getOrDefault(AppThemeMode.DARK)
)

fun AuthResponseDto.toDomain(): AuthSession = AuthSession(
    accessToken = accessToken,
    refreshToken = refreshToken,
    expiresInSeconds = expiresInSeconds,
    user = user.toDomain()
)

fun UserProfileDto.toDomain(): UserProfile = UserProfile(
    id = id,
    email = email,
    fullName = fullName,
    phone = phone,
    avatarUrl = avatarUrl,
    defaultCurrency = defaultCurrency,
    timezone = timezone,
    themePreference = runCatching { AppThemeMode.valueOf(themePreference) }.getOrDefault(AppThemeMode.DARK),
    lastLoginAt = lastLoginAt,
    createdAt = createdAt
)

fun UserSessionDto.toDomain(): UserSessionDevice = UserSessionDevice(
    deviceId = deviceId,
    deviceIdentifier = deviceIdentifier,
    deviceName = deviceName,
    platform = platform,
    appVersion = appVersion,
    lastIpAddress = lastIpAddress,
    lastSeenAt = lastSeenAt,
    currentSession = currentSession
)
