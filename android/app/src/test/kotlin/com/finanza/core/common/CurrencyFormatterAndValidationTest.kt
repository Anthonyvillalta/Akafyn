package com.finanza.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class CurrencyFormatterAndValidationTest {

    @Test
    fun `should format PEN with S slash symbol and two decimals`() {
        assertEquals("S/ 1,250.50", CurrencyFormatter.format(BigDecimal("1250.50"), "PEN"))
        assertEquals("-S/ 45.00", CurrencyFormatter.format(BigDecimal("-45.00"), "PEN"))
        assertEquals("+S/ 300.00", CurrencyFormatter.formatSigned(BigDecimal("300.00"), 1, "PEN"))
        assertEquals("-$ 80.25", CurrencyFormatter.formatSigned(BigDecimal("80.25"), -1, "USD"))
    }

    @Test
    fun `should validate email, strong password and 6-digit OTP`() {
        assertNull(ValidationUtils.validateEmail("usuario@finanza.pe"))
        assertNotNull(ValidationUtils.validateEmail("correo-invalido"))

        assertNull(ValidationUtils.validatePassword("Finanza2026"))
        assertNotNull(ValidationUtils.validatePassword("weak"))
        assertNotNull(ValidationUtils.validatePassword("sinnumeroA"))

        assertNull(ValidationUtils.validateOtpCode("123456"))
        assertNotNull(ValidationUtils.validateOtpCode("1234"))

        assertEquals(BigDecimal("99.50"), ValidationUtils.parsePositiveAmount("99,50"))
        assertNull(ValidationUtils.parsePositiveAmount("0"))
        assertNull(ValidationUtils.parsePositiveAmount("-10"))
    }
}
