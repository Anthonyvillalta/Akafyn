package com.finanza.core.network

import com.finanza.core.database.FinanzaDatabase
import com.finanza.core.security.SessionManager
import com.finanza.core.security.SessionModel
import com.finanza.data.remote.api.AuthApi
import com.finanza.data.remote.dto.RefreshTokenRequestDto
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

/**
 * OkHttp Authenticator que renueva automáticamente el Access Token mediante `POST /api/v1/auth/refresh`
 * de forma sincronizada ante respuestas 401, expulsando al login y limpiando caché Room si la sesión
 * expiró o fue revocada en el servidor, sin destruir la sesión ante caídas transitorias de red.
 */
@Singleton
class TokenAuthenticator @Inject constructor(
    private val sessionManager: SessionManager,
    private val authApiProvider: Provider<AuthApi>,
    private val databaseProvider: Provider<FinanzaDatabase>
) : Authenticator {

    private val mutex = Mutex()

    override fun authenticate(route: Route?, response: Response): Request? {
        if (responseCount(response) >= 2) {
            return null
        }

        val path = response.request.url.encodedPath
        if (path.endsWith("/auth/login") ||
            path.endsWith("/auth/register") ||
            path.endsWith("/auth/refresh")
        ) {
            return null
        }

        val requestToken = response.request.header("Authorization")?.removePrefix("Bearer ")?.trim()

        return runBlocking {
            mutex.withLock {
                val currentSession = sessionManager.currentSession()
                if (!currentSession.isAuthenticated) {
                    return@withLock null
                }

                // Otro hilo ya rotó el token exitosamente mientras esperábamos el mutex
                if (!requestToken.isNullOrBlank() && currentSession.accessToken != requestToken) {
                    return@withLock response.request.newBuilder()
                        .header("Authorization", "Bearer ${currentSession.accessToken}")
                        .build()
                }

                if (currentSession.refreshToken.isBlank()) {
                    sessionManager.clearSession(expiredReason = "Tu sesión ha expirado. Inicia sesión nuevamente.")
                    runCatching { databaseProvider.get().clearAllUserCaches() }
                    return@withLock null
                }

                val refreshRes = runCatching {
                    authApiProvider.get().refreshToken(
                        RefreshTokenRequestDto(refreshToken = currentSession.refreshToken)
                    )
                }.getOrNull() ?: return@withLock null

                val authData = if (refreshRes.isSuccessful) {
                    refreshRes.body()?.data
                } else {
                    null
                }

                if (authData == null) {
                    sessionManager.clearSession(expiredReason = "Tu sesión ha expirado. Inicia sesión nuevamente.")
                    runCatching { databaseProvider.get().clearAllUserCaches() }
                    return@withLock null
                }

                sessionManager.saveSession(
                    SessionModel(
                        accessToken = authData.accessToken,
                        refreshToken = authData.refreshToken,
                        userId = authData.user.id,
                        email = authData.user.email,
                        fullName = authData.user.fullName,
                        defaultCurrency = authData.user.defaultCurrency,
                        timezone = authData.user.timezone,
                        deviceIdentifier = currentSession.deviceIdentifier
                    )
                )

                response.request.newBuilder()
                    .header("Authorization", "Bearer ${authData.accessToken}")
                    .build()
            }
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}
