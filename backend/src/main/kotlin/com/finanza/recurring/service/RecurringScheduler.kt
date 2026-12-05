package com.finanza.recurring.service

import com.finanza.notification.service.AlertEvaluationService
import org.slf4j.LoggerFactory
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.event.EventListener
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import java.time.LocalDate
import java.time.ZoneId

@Component
class RecurringScheduler(
    private val autoExecutionService: RecurringAutoExecutionService,
    private val alertEvaluationService: AlertEvaluationService
) {

    private val log = LoggerFactory.getLogger(RecurringScheduler::class.java)
    private val limaZone: ZoneId = ZoneId.of("America/Lima")

    @EventListener(ApplicationReadyEvent::class)
    fun catchUpOnStartup() {
        runCatching {
            autoExecutionService.processAllDue(LocalDate.now(limaZone))
        }.onFailure { ex ->
            log.warn("No se pudo ejecutar el catch-up inicial de operaciones recurrentes: {}", ex.message)
        }
    }

    @Scheduled(cron = "0 0/30 * * * *", zone = "America/Lima")
    fun processDueRecurrences() {
        autoExecutionService.processAllDue(LocalDate.now(limaZone))
    }

    @Scheduled(cron = "0 0 8,14,20 * * *", zone = "America/Lima")
    fun sendUpcomingReminders() {
        val today = LocalDate.now(limaZone)
        autoExecutionService.processAllDue(today)
        val generated = alertEvaluationService.evaluateAllUsers(today)
        if (generated > 0) {
            log.info("Evaluación de alertas completada al {}: {} nuevas alertas generadas", today, generated)
        }
    }
}
