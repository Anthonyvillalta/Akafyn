package com.finanza.common.util

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Funciones criptográficas auxiliares para hashing determinista SHA-256 y generación de códigos OTP.
 */
object HashUtils {

    private val secureRandom = SecureRandom()

    fun sha256Hex(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun generateNumericOtp(digits: Int = 6): String {
        require(digits in 4..10) { "OTP length must be between 4 and 10" }
        val bound = Math.pow(10.0, digits.toDouble()).toInt()
        val value = secureRandom.nextInt(bound)
        return value.toString().padStart(digits, '0')
    }
}
