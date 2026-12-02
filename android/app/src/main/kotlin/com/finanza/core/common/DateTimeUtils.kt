package com.finanza.core.common

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateTimeUtils {

    private val localeEs = Locale.forLanguageTag("es-PE")
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", localeEs)
    private val compactDateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM, HH:mm", localeEs)
    private val shortDateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", localeEs)
    private val timeOnlyFormatter = DateTimeFormatter.ofPattern("HH:mm", localeEs)
    private val dayHeaderFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", localeEs)

    fun formatInstant(isoString: String, zoneId: String = "America/Lima"): String {
        return runCatching {
            val instant = Instant.parse(isoString)
            val zone = runCatching { ZoneId.of(zoneId) }.getOrElse { ZoneId.of("America/Lima") }
            dateTimeFormatter.format(instant.atZone(zone))
        }.getOrElse { isoString }
    }

    fun formatInstantCompact(isoString: String, zoneId: String = "America/Lima"): String {
        return runCatching {
            val instant = Instant.parse(isoString)
            val zone = runCatching { ZoneId.of(zoneId) }.getOrElse { ZoneId.of("America/Lima") }
            compactDateTimeFormatter.format(instant.atZone(zone)).replace(".", "")
        }.getOrElse { isoString }
    }

    fun formatTimeOnly(isoString: String, zoneId: String = "America/Lima"): String {
        return runCatching {
            val instant = Instant.parse(isoString)
            val zone = runCatching { ZoneId.of(zoneId) }.getOrElse { ZoneId.of("America/Lima") }
            timeOnlyFormatter.format(instant.atZone(zone))
        }.getOrElse { "" }
    }

    fun extractLocalDate(isoString: String, zoneId: String = "America/Lima"): LocalDate? {
        return runCatching {
            val instant = Instant.parse(isoString)
            val zone = runCatching { ZoneId.of(zoneId) }.getOrElse { ZoneId.of("America/Lima") }
            instant.atZone(zone).toLocalDate()
        }.getOrNull()
    }

    fun formatDayGroupHeader(date: LocalDate, zoneId: String = "America/Lima"): String {
        val zone = runCatching { ZoneId.of(zoneId) }.getOrElse { ZoneId.of("America/Lima") }
        val today = LocalDate.now(zone)
        return when (date) {
            today -> "Hoy · ${dayHeaderFormatter.format(date).replace(".", "")}"
            today.minusDays(1) -> "Ayer · ${dayHeaderFormatter.format(date).replace(".", "")}"
            else -> dayHeaderFormatter.format(date).replace(".", "")
        }
    }

    fun formatLocalDate(isoDate: String): String {
        return runCatching {
            val date = LocalDate.parse(isoDate)
            shortDateFormatter.format(date)
        }.getOrElse { isoDate }
    }
}
