package com.finanza.security

import com.finanza.common.exception.InvalidTokenException
import org.springframework.security.core.context.SecurityContextHolder

/**
 * Acceso centralizado y seguro a la identidad del usuario autenticado desde el contexto de Spring Security.
 * Impide confiar en identificadores enviados por el cliente.
 */
object SecurityUtils {

    fun currentUser(): AuthenticatedUser {
        val auth = SecurityContextHolder.getContext().authentication
        val principal = auth?.principal
        if (auth == null || !auth.isAuthenticated || principal !is AuthenticatedUser) {
            throw InvalidTokenException("Sesión no autenticada o expirada")
        }
        return principal
    }

    fun currentUserId(): Long = currentUser().userId

    fun currentDeviceId(): Long? = currentUser().deviceId
}
