package com.finanza.presentation.savings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class SavingsPaceTest {

    @Test
    fun `estimateMonthlySavingsPace calculates monthly goal pace accurately`() {
        val today = LocalDate.of(2026, 6, 1)

        // 180 días (~6 meses) para S/ 3,000 => S/ 500.00 / mes
        val pace6m = estimateMonthlySavingsPace(
            targetAmount = BigDecimal("3000"),
            targetDate = today.plusDays(180),
            today = today
        )
        assertEquals(BigDecimal("500.00"), pace6m)

        // Plazo corto de 15 días => al menos 1 mes completo
        val paceShort = estimateMonthlySavingsPace(
            targetAmount = BigDecimal("600"),
            targetDate = today.plusDays(15),
            today = today
        )
        assertEquals(BigDecimal("600.00"), paceShort)

        // Fecha hoy o pasada, o monto nulo => null
        assertNull(estimateMonthlySavingsPace(BigDecimal("1000"), today, today))
        assertNull(estimateMonthlySavingsPace(BigDecimal("1000"), today.minusDays(5), today))
        assertNull(estimateMonthlySavingsPace(null, today.plusMonths(3), today))
        assertNull(estimateMonthlySavingsPace(BigDecimal.ZERO, today.plusMonths(3), today))
    }
}
