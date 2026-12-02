package com.finanza.core.common

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Formateador monetario orientado al mercado peruano (PEN - S/) con soporte multi-moneda.
 */
object CurrencyFormatter {

    private val symbolsPe = DecimalFormatSymbols(Locale("es", "PE")).apply {
        groupingSeparator = ','
        decimalSeparator = '.'
    }

    fun symbolFor(currencyCode: String): String = when (currencyCode.uppercase()) {
        "PEN" -> "S/"
        "USD" -> "$"
        "EUR" -> "€"
        "CLP" -> "CLP$"
        "COP" -> "COP$"
        "MXN" -> "MX$"
        "BRL" -> "R$"
        else -> currencyCode.uppercase()
    }

    fun format(amount: BigDecimal, currencyCode: String = "PEN", showSign: Boolean = false): String {
        val formatter = DecimalFormat("#,##0.00", symbolsPe)
        val absValue = amount.abs().setScale(2, RoundingMode.HALF_UP)
        val formattedNumber = formatter.format(absValue)
        val symbol = symbolFor(currencyCode)
        return when {
            amount < BigDecimal.ZERO -> "-$symbol $formattedNumber"
            showSign && amount > BigDecimal.ZERO -> "+$symbol $formattedNumber"
            else -> "$symbol $formattedNumber"
        }
    }

    fun formatSigned(amount: BigDecimal, balanceSign: Int, currencyCode: String = "PEN"): String {
        val signed = if (balanceSign < 0) amount.abs().negate() else amount.abs()
        return format(signed, currencyCode, showSign = true)
    }
}
