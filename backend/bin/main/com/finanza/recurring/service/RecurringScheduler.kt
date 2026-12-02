package com.finanza.recurring.service

import com.finanza.notification.service.AlertEvaluationService
import com.finanza.recurring.repository.RecurringTransactionRepository
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import java.time.LocalDate
import java.time.ZoneId

@Component
class RecurringScheduler(
    private val recurringRepository: RecurringTransactionRepository,
    private val recurringService: RecurringTransactionService,
    private val alertEvaluationService: AlertEvaluationService
) {

    private val log = LoggerFactory.getLogger(RecurringScheduler::class.java)

    @Scheduled(cron = "0 0/30 * * * *")
    fun processDueRecurrences() {
        val today = LocalDate.now(ZoneId.of("America/Lima"))
        val dueItems = recurringRepository.findByActiveTrueAndNextExecutionDateLessThanEqual(today)
        if (dueItems.isEmpty()) return

        log.info("Procesando {} operaciones recurrentes vencidas al {}", dueItems.size, today)
        for (item in dueItems) {
            val id = item.id ?: continue
            recurringService.executeSingleSlot(id, item.nextExecutionDate)
        }
    }

    @Scheduled(cron = "0 0 8,14,20 * * *")
    fun sendUpcomingReminders() {
        val today = LocalDate.now(ZoneId.of("America/Lima"))
        val generated = alertEvaluationService.evaluateAllUsers(today)
        if (generated > 0) {
            log.info("Evaluación de alertas completada al {}: {} nuevas alertas generadas", today, generated)
        }
    }
}
