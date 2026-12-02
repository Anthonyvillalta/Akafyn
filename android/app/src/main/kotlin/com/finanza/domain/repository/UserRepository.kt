package com.finanza.domain.repository

import com.finanza.core.common.AppResult
import com.finanza.core.datastore.AppThemeMode
import com.finanza.domain.model.UserProfile

interface UserRepository {
    suspend fun getProfile(): AppResult<UserProfile>
    suspend fun updateProfile(
        fullName: String,
        phone: String?,
        defaultCurrency: String?,
        timezone: String?,
        themePreference: AppThemeMode?
    ): AppResult<UserProfile>
    suspend fun changePassword(currentPassword: String, newPassword: String): AppResult<Unit>
}
