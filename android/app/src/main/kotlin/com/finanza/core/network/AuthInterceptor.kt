package com.finanza.core.network

import com.finanza.core.security.SessionManager
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Adjunta el Access Token JWT y el identificador de dispositivo a cada petición privada.
 */
@Singleton
class AuthInterceptor @Inject constructor(
    private val sessionManager: SessionManager
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val path = original.url.encodedPath

        val isPublicAuthRoute = path.endsWith("/auth/login") ||
            path.endsWith("/auth/register") ||
            path.endsWith("/auth/refresh") ||
            path.endsWith("/auth/forgot-password") ||
            path.endsWith("/auth/verify-reset-code") ||
            path.endsWith("/auth/reset-password") ||
            path.endsWith("/health")

        val (token, deviceId) = runBlocking {
            val session = sessionManager.currentSession()
            val devId = sessionManager.getOrCreateDeviceId()
            session.accessToken to devId
        }

        val builder = original.newBuilder()
            .header("X-Device-Id", deviceId)
            .header("Accept", "application/json")

        if (!isPublicAuthRoute && token.isNotBlank()) {
            builder.header("Authorization", "Bearer $token")
        }

        return chain.proceed(builder.build())
    }
}
