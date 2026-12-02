package com.finanza.common.util

import com.finanza.common.exception.BusinessRuleException
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Utilidades monetarias de precisión exacta (escala 4 para montos, escala 8 para tipos de cambio).
 */
object MoneyUtils {

    const val MONEY_SCALE = 4
    const val RATE_SCALE = 8
    val ROUNDING: RoundingMode = RoundingMode.HALF_UP
    val ZERO: BigDecimal = BigDecimal.ZERO.setScale(MONEY_SCALE, ROUNDING)

    private val SUPPORTED_CURRENCIES = setOf("PEN", "USD", "EUR", "CLP", "COP", "MXN", "BRL")

    fun normalizeMoney(value: BigDecimal): BigDecimal =
        value.setScale(MONEY_SCALE, ROUNDING)

    fun normalizeRate(value: BigDecimal): BigDecimal =
        value.setScale(RATE_SCALE, ROUNDING)

    fun requirePositive(value: BigDecimal, fieldName: String = "amount"): BigDecimal {
        if (value <= BigDecimal.ZERO) {
            throw BusinessRuleException("El monto debe ser mayor a cero", fieldErrors = mapOf(fieldName to "Debe ser > 0"))
        }
        return normalizeMoney(value)
    }

    fun normalizeCurrency(code: String): String {
        val normalized = code.trim().uppercase()
        if (normalized.length != 3 || normalized !in SUPPORTED_CURRENCIES) {
            throw BusinessRuleException(
                "Moneda no soportada: $code. Monedas válidas: ${SUPPORTED_CURRENCIES.joinToString()}",
                fieldErrors = mapOf("currency" to "Código ISO-4217 inválido o no soportado")
            )
        }
        return normalized
    }

    fun convert(amount: BigDecimal, rate: BigDecimal): BigDecimal =
        normalizeMoney(amount.multiply(rate))
}
