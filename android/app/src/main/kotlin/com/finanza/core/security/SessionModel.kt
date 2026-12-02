package com.finanza.core.security

import kotlinx.serialization.Serializable

/**
 * Modelo de sesión cifrado en reposo con Tink AEAD + Android Keystore.
 */
@Serializable
data class SessionModel(
    val accessToken: String = "",
    val refreshToken: String = "",
    val userId: Long = 0L,
    val email: String = "",
    val fullName: String = "",
    val defaultCurrency: String = "PEN",
    val timezone: String = "America/Lima",
    val deviceIdentifier: String = ""
) {
    val isAuthenticated: Boolean
        get() = accessToken.isNotBlank() && refreshToken.isNotBlank() && userId > 0L

    override fun toString(): String =
        "SessionModel(userId=$userId, isAuthenticated=$isAuthenticated)"
}
