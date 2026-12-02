package com.finanza.common.util

import com.finanza.common.exception.BusinessRuleException
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/**
 * Períodos predefinidos soportados por Dashboard y Reportes.
 */
enum class ReportPeriod {
    THIS_WEEK,
    THIS_MONTH,
    LAST_3_MONTHS,
    THIS_YEAR,
    CUSTOM
}

data class ResolvedDateRange(
    val startDate: LocalDate,
    val endDate: LocalDate,
    val startInstant: Instant,
    val endExclusiveInstant: Instant
)

/**
 * Resuelve rangos de fechas en la zona horaria del usuario (por defecto America/Lima) hacia instantes UTC.
 */
object DateRangeUtils {

    fun resolve(
        period: ReportPeriod,
        customStart: LocalDate? = null,
        customEnd: LocalDate? = null,
        timezone: String = "America/Lima",
        referenceDate: LocalDate? = null
    ): ResolvedDateRange {
        val zone = runCatching { ZoneId.of(timezone) }.getOrElse { ZoneId.of("America/Lima") }
        val today = referenceDate ?: LocalDate.now(zone)

        val (start, end) = when (period) {
            ReportPeriod.THIS_WEEK -> {
                val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val sunday = monday.plusDays(6)
                monday to sunday
            }
            ReportPeriod.THIS_MONTH -> {
                today.withDayOfMonth(1) to today.withDayOfMonth(today.lengthOfMonth())
            }
            ReportPeriod.LAST_3_MONTHS -> {
                val startMonth = today.minusMonths(2).withDayOfMonth(1)
                val endMonth = today.withDayOfMonth(today.lengthOfMonth())
                startMonth to endMonth
            }
            ReportPeriod.THIS_YEAR -> {
                LocalDate.of(today.year, 1, 1) to LocalDate.of(today.year, 12, 31)
            }
            ReportPeriod.CUSTOM -> {
                if (customStart == null || customEnd == null) {
                    throw BusinessRuleException("Para el período CUSTOM debes indicar startDate y endDate")
                }
                if (customEnd.isBefore(customStart)) {
                    throw BusinessRuleException("La fecha final no puede ser anterior a la fecha inicial")
                }
                customStart to customEnd
            }
        }

        val startInstant = start.atStartOfDay(zone).toInstant()
        val endExclusiveInstant = end.plusDays(1).atStartOfDay(zone).toInstant()
        return ResolvedDateRange(start, end, startInstant, endExclusiveInstant)
    }
}
