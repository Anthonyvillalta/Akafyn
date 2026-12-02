package com.finanza.data.repository

import android.os.Build
import com.finanza.BuildConfig
import com.finanza.core.common.AppResult
import com.finanza.core.database.FinanzaDatabase
import com.finanza.core.datastore.AppThemeMode
import com.finanza.core.datastore.UserPreferencesDataStore
import com.finanza.core.network.safeApiCall
import com.finanza.core.security.SessionManager
import com.finanza.core.security.SessionModel
import com.finanza.data.mapper.toDomain
import com.finanza.data.remote.api.AuthApi
import com.finanza.data.remote.api.UserApi
import com.finanza.data.remote.dto.ChangePasswordRequestDto
import com.finanza.data.remote.dto.ForgotPasswordRequestDto
import com.finanza.data.remote.dto.LoginRequestDto
import com.finanza.data.remote.dto.LogoutRequestDto
import com.finanza.data.remote.dto.RegisterRequestDto
import com.finanza.data.remote.dto.ResetPasswordRequestDto
import com.finanza.data.remote.dto.UpdateProfileRequestDto
import com.finanza.data.remote.dto.VerifyResetCodeRequestDto
import com.finanza.domain.model.AuthSession
import com.finanza.domain.model.UserProfile
import com.finanza.domain.model.UserSessionDevice
import com.finanza.domain.repository.AuthRepository
import com.finanza.domain.repository.UserRepository
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val authApi: AuthApi,
    private val sessionManager: SessionManager,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val database: FinanzaDatabase,
    private val json: Json
) : AuthRepository {

    override suspend fun login(email: String, password: String): AppResult<AuthSession> {
        val deviceId = sessionManager.getOrCreateDeviceId()
        val request = LoginRequestDto(
            email = email,
            password = password,
            deviceId = deviceId,
            deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".take(120),
            platform = "ANDROID",
            appVersion = BuildConfig.VERSION_NAME
        )
        val result = safeApiCall(json) { authApi.login(request) }
        return when (result) {
            is AppResult.Success -> {
                val domain = result.data.toDomain()
                persistSession(domain, deviceId)
                AppResult.Success(domain, result.message)
            }
            is AppResult.Error -> result
        }
    }

    override suspend fun register(
        email: String,
        password: String,
        fullName: String,
        phone: String?,
        defaultCurrency: String
    ): AppResult<AuthSession> {
        val deviceId = sessionManager.getOrCreateDeviceId()
        val request = RegisterRequestDto(
            email = email,
            password = password,
            fullName = fullName,
            phone = phone,
            defaultCurrency = defaultCurrency,
            deviceId = deviceId,
            deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".take(120),
            platform = "ANDROID",
            appVersion = BuildConfig.VERSION_NAME
        )
        val result = safeApiCall(json) { authApi.register(request) }
        return when (result) {
            is AppResult.Success -> {
                val domain = result.data.toDomain()
                persistSession(domain, deviceId)
                AppResult.Success(domain, result.message)
            }
            is AppResult.Error -> result
        }
    }

    override suspend fun logout(): AppResult<Unit> {
        val current = sessionManager.currentSession()
        runCatching {
            authApi.logout(LogoutRequestDto(refreshToken = current.refreshToken.ifBlank { null }))
        }
        sessionManager.clearSession()
        database.clearAllUserCaches()
        return AppResult.Success(Unit, "Sesión cerrada correctamente")
    }

    override suspend fun logoutAll(): AppResult<Unit> {
        runCatching { authApi.logoutAll() }
        sessionManager.clearSession()
        database.clearAllUserCaches()
        return AppResult.Success(Unit, "Todas las sesiones fueron cerradas")
    }

    override suspend fun forgotPassword(email: String): AppResult<Unit> =
        safeApiCall(json) { authApi.forgotPassword(ForgotPasswordRequestDto(email)) }

    override suspend fun verifyResetCode(email: String, code: String): AppResult<Unit> =
        safeApiCall(json) { authApi.verifyResetCode(VerifyResetCodeRequestDto(email, code)) }

    override suspend fun resetPassword(email: String, code: String, newPassword: String): AppResult<Unit> =
        safeApiCall(json) { authApi.resetPassword(ResetPasswordRequestDto(email, code, newPassword)) }

    override suspend fun getActiveSessions(): AppResult<List<UserSessionDevice>> =
        when (val res = safeApiCall(json) { authApi.getSessions() }) {
            is AppResult.Success -> AppResult.Success(res.data.map { it.toDomain() }, res.message)
            is AppResult.Error -> res
        }

    override suspend fun revokeSession(deviceId: Long): AppResult<Unit> =
        safeApiCall(json) { authApi.revokeSession(deviceId) }

    private suspend fun persistSession(session: AuthSession, deviceId: String) {
        val previous = sessionManager.currentSession()
        if (previous.userId != 0L && previous.userId != session.user.id) {
            database.clearAllUserCaches()
        }
        sessionManager.saveSession(
            SessionModel(
                accessToken = session.accessToken,
                refreshToken = session.refreshToken,
                userId = session.user.id,
                email = session.user.email,
                fullName = session.user.fullName,
                defaultCurrency = session.user.defaultCurrency,
                timezone = session.user.timezone,
                deviceIdentifier = deviceId
            )
        )
        preferencesDataStore.setDefaultCurrency(session.user.defaultCurrency)
    }
}

@Singleton
class UserRepositoryImpl @Inject constructor(
    private val userApi: UserApi,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val sessionManager: SessionManager,
    private val json: Json
) : UserRepository {

    override suspend fun getProfile(): AppResult<UserProfile> =
        when (val res = safeApiCall(json) { userApi.getProfile() }) {
            is AppResult.Success -> AppResult.Success(res.data.toDomain(), res.message)
            is AppResult.Error -> res
        }

    override suspend fun updateProfile(
        fullName: String,
        phone: String?,
        defaultCurrency: String?,
        timezone: String?,
        themePreference: AppThemeMode?
    ): AppResult<UserProfile> {
        val req = UpdateProfileRequestDto(
            fullName = fullName,
            phone = phone,
            defaultCurrency = defaultCurrency,
            timezone = timezone,
            themePreference = themePreference?.name
        )
        return when (val res = safeApiCall(json) { userApi.updateProfile(req) }) {
            is AppResult.Success -> {
                val profile = res.data.toDomain()
                preferencesDataStore.setThemeMode(profile.themePreference)
                preferencesDataStore.setDefaultCurrency(profile.defaultCurrency)
                val current = sessionManager.currentSession()
                if (current.isAuthenticated) {
                    sessionManager.saveSession(
                        current.copy(
                            fullName = profile.fullName,
                            defaultCurrency = profile.defaultCurrency,
                            timezone = profile.timezone
                        )
                    )
                }
                AppResult.Success(profile, res.message)
            }
            is AppResult.Error -> res
        }
    }

    override suspend fun changePassword(currentPassword: String, newPassword: String): AppResult<Unit> {
        val res = safeApiCall(json) {
            userApi.changePassword(ChangePasswordRequestDto(currentPassword, newPassword))
        }
        if (res is AppResult.Success) {
            sessionManager.clearSession(expiredReason = "Contraseña actualizada. Inicia sesión nuevamente.")
        }
        return res
    }
}
