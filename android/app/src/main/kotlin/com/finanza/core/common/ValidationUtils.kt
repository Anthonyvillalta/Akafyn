package com.finanza.core.common

import java.math.BigDecimal

/**
 * Validaciones del lado cliente sincronizadas con las reglas Jakarta Validation del backend.
 */
object ValidationUtils {

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val PASSWORD_REGEX = Regex("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,72}$")
    private val OTP_REGEX = Regex("^\\d{6}$")

    fun validateEmail(email: String): String? {
        val trimmed = email.trim()
        return when {
            trimmed.isBlank() -> "Ingresa tu correo electrónico"
            !EMAIL_REGEX.matches(trimmed) -> "Formato de correo electrónico inválido"
            else -> null
        }
    }

    fun validatePassword(password: String): String? = when {
        password.isBlank() -> "Ingresa una contraseña"
        password.length < 8 -> "Debe tener al menos 8 caracteres"
        !PASSWORD_REGEX.matches(password) -> "Incluye mayúscula, minúscula y número"
        else -> null
    }

    fun validateNonEmptyPassword(password: String): String? =
        if (password.isBlank()) "Ingresa tu contraseña" else null

    fun validateFullName(name: String): String? {
        val trimmed = name.trim()
        return when {
            trimmed.isBlank() -> "Ingresa tu nombre completo"
            trimmed.length < 2 -> "Mínimo 2 caracteres"
            trimmed.length > 120 -> "Máximo 120 caracteres"
            else -> null
        }
    }

    fun validateOtpCode(code: String): String? =
        if (OTP_REGEX.matches(code.trim())) null else "El código debe tener 6 dígitos"

    fun parsePositiveAmount(raw: String): BigDecimal? {
        val normalized = raw.trim().replace(",", ".")
        val bd = normalized.toBigDecimalOrNull() ?: return null
        return if (bd > BigDecimal.ZERO) bd else null
    }
}
