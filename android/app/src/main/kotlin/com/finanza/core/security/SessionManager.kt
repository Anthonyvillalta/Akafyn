package com.finanza.core.security

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordina el estado global de autenticación y notifica expiraciones de sesión a la capa UI.
 */
@Singleton
class SessionManager @Inject constructor(
    private val secureSessionStore: SecureSessionStore
) {
    val sessionFlow: Flow<SessionModel> = secureSessionStore.sessionFlow
    val isAuthenticatedFlow: Flow<Boolean> = sessionFlow.map { it.isAuthenticated }

    private val _sessionExpiredEvents = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val sessionExpiredEvents: SharedFlow<String> = _sessionExpiredEvents.asSharedFlow()

    suspend fun currentSession(): SessionModel = secureSessionStore.currentSession()

    suspend fun getOrCreateDeviceId(): String = secureSessionStore.getOrCreateDeviceIdentifier()

    suspend fun saveSession(session: SessionModel) {
        secureSessionStore.saveSession(session)
    }

    suspend fun clearSession(expiredReason: String? = null) {
        secureSessionStore.clearSessionPreservingDevice()
        if (!expiredReason.isNullOrBlank()) {
            _sessionExpiredEvents.tryEmit(expiredReason)
        }
    }
}
