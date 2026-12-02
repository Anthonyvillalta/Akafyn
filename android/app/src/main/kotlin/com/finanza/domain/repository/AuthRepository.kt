package com.finanza.domain.repository

import com.finanza.core.common.AppResult
import com.finanza.domain.model.AuthSession
import com.finanza.domain.model.UserSessionDevice

interface AuthRepository {
    suspend fun login(email: String, password: String): AppResult<AuthSession>
    suspend fun register(
        email: String,
        password: String,
        fullName: String,
        phone: String?,
        defaultCurrency: String
    ): AppResult<AuthSession>
    suspend fun logout(): AppResult<Unit>
    suspend fun logoutAll(): AppResult<Unit>
    suspend fun forgotPassword(email: String): AppResult<Unit>
    suspend fun verifyResetCode(email: String, code: String): AppResult<Unit>
    suspend fun resetPassword(email: String, code: String, newPassword: String): AppResult<Unit>
    suspend fun getActiveSessions(): AppResult<List<UserSessionDevice>>
    suspend fun revokeSession(deviceId: Long): AppResult<Unit>
}
