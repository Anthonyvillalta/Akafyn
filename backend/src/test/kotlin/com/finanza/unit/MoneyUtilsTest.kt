package com.finanza.unit

import com.finanza.common.exception.BusinessRuleException
import com.finanza.common.util.MoneyUtils
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.math.BigDecimal

class MoneyUtilsTest {

    @Test
    fun `should normalize monetary amounts to 4 decimal places using HALF_UP`() {
        val result = MoneyUtils.normalizeMoney(BigDecimal("125.45675"))
        assertEquals(BigDecimal("125.4568"), result)
    }

    @Test
    fun `should normalize exchange rates to 8 decimal places`() {
        val rate = MoneyUtils.normalizeRate(BigDecimal("3.751234567"))
        assertEquals(BigDecimal("3.75123457"), rate)
    }

    @Test
    fun `should reject zero or negative amount`() {
        assertThrows(BusinessRuleException::class.java) {
            MoneyUtils.requirePositive(BigDecimal.ZERO)
        }
        assertThrows(BusinessRuleException::class.java) {
            MoneyUtils.requirePositive(BigDecimal("-10.50"))
        }
    }

    @Test
    fun `should normalize supported currency codes and reject invalid ones`() {
        assertEquals("PEN", MoneyUtils.normalizeCurrency(" pen "))
        assertEquals("USD", MoneyUtils.normalizeCurrency("usd"))
        assertThrows(BusinessRuleException::class.java) {
            MoneyUtils.normalizeCurrency("XYZ")
        }
    }

    @Test
    fun `should convert currency accurately with BigDecimal`() {
        val usd = BigDecimal("100.0000")
        val rate = BigDecimal("3.75500000")
        assertEquals(BigDecimal("375.5000"), MoneyUtils.convert(usd, rate))
    }
}
