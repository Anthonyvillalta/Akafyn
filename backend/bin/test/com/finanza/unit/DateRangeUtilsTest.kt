package com.finanza.unit

import com.finanza.common.exception.BusinessRuleException
import com.finanza.common.util.DateRangeUtils
import com.finanza.common.util.ReportPeriod
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.time.LocalDate

class DateRangeUtilsTest {

    private val refDate = LocalDate.of(2026, 11, 18) // Miércoles

    @Test
    fun `should resolve THIS_WEEK from Monday to Sunday`() {
        val range = DateRangeUtils.resolve(ReportPeriod.THIS_WEEK, referenceDate = refDate)
        assertEquals(LocalDate.of(2026, 11, 16), range.startDate)
        assertEquals(LocalDate.of(2026, 11, 22), range.endDate)
    }

    @Test
    fun `should resolve THIS_MONTH`() {
        val range = DateRangeUtils.resolve(ReportPeriod.THIS_MONTH, referenceDate = refDate)
        assertEquals(LocalDate.of(2026, 11, 1), range.startDate)
        assertEquals(LocalDate.of(2026, 11, 30), range.endDate)
    }

    @Test
    fun `should resolve LAST_3_MONTHS`() {
        val range = DateRangeUtils.resolve(ReportPeriod.LAST_3_MONTHS, referenceDate = refDate)
        assertEquals(LocalDate.of(2026, 9, 1), range.startDate)
        assertEquals(LocalDate.of(2026, 11, 30), range.endDate)
    }

    @Test
    fun `should resolve THIS_YEAR`() {
        val range = DateRangeUtils.resolve(ReportPeriod.THIS_YEAR, referenceDate = refDate)
        assertEquals(LocalDate.of(2026, 1, 1), range.startDate)
        assertEquals(LocalDate.of(2026, 12, 31), range.endDate)
    }

    @Test
    fun `should validate CUSTOM range dates`() {
        assertThrows(BusinessRuleException::class.java) {
            DateRangeUtils.resolve(ReportPeriod.CUSTOM, customStart = null, customEnd = refDate)
        }
        assertThrows(BusinessRuleException::class.java) {
            DateRangeUtils.resolve(
                ReportPeriod.CUSTOM,
                customStart = LocalDate.of(2026, 11, 20),
                customEnd = LocalDate.of(2026, 11, 10)
            )
        }
    }
}
