package com.finanza.recurring.service

import com.finanza.recurring.entity.RecurringTransactionEntity
import com.finanza.recurring.repository.RecurringTransactionRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.LocalDate
import java.time.ZoneId

/**
 * Orquestador idempotente de ejecución automática al vuelo (catch-up) para operaciones recurrentes vencidas.
 * Diseñado para ser seguro en entornos serverless o con hibernación por inactividad (como Render Free):
 * garantiza que cualquier operación vencida hoy o en días previos se ejecute automáticamente apenas
 * despierte el servidor o el usuario consulte su saldo/recurrentes/alertas, evitando siempre cobros duplicados.
 */
@Service
class RecurringAutoExecutionService(
    private val recurringRepository: RecurringTransactionRepository,
    private val recurringService: RecurringTransactionService
) {

    private val log = LoggerFactory.getLogger(RecurringAutoExecutionService::class.java)
    private val limaZone: ZoneId = ZoneId.of("America/Lima")

    companion object {
        private const val MAX_CATCH_UP_PASSES = 12
    }

    fun processDueForUser(
        userId: Long,
        today: LocalDate = LocalDate.now(limaZone)
    ): Int = processDueLoop(
        scopeLabel = "usuario=$userId",
        today = today,
        loader = { recurringRepository.findByUserIdAndActiveTrueAndNextExecutionDateLessThanEqual(userId, today) }
    )

    fun processAllDue(
        today: LocalDate = LocalDate.now(limaZone)
    ): Int = processDueLoop(
        scopeLabel = "global",
        today = today,
        loader = { recurringRepository.findByActiveTrueAndNextExecutionDateLessThanEqual(today) }
    )

    private fun processDueLoop(
        scopeLabel: String,
        today: LocalDate,
        loader: () -> List<RecurringTransactionEntity>
    ): Int {
        var totalExecuted = 0
        val attemptedSlots = mutableSetOf<Pair<Long, LocalDate>>()

        for (pass in 0 until MAX_CATCH_UP_PASSES) {
            val dueItems = runCatching(loader)
                .onFailure { ex ->
                    log.warn("No se pudo consultar operaciones recurrentes vencidas ({}): {}", scopeLabel, ex.message)
                }
                .getOrNull()
                .orEmpty()

            if (dueItems.isEmpty()) {
                break
            }

            var progressedInPass = false
            for (item in dueItems) {
                val id = item.id ?: continue
                val slotKey = id to item.nextExecutionDate
                if (!attemptedSlots.add(slotKey)) continue

                val executed = runCatching {
                    recurringService.executeSingleSlot(id, item.nextExecutionDate)
                }.onFailure { ex ->
                    log.warn(
                        "Error inesperado procesando operación recurrente id={} fecha={} ({}): {}",
                        id,
                        item.nextExecutionDate,
                        scopeLabel,
                        ex.message
                    )
                }.getOrDefault(false)

                if (executed) {
                    totalExecuted++
                    progressedInPass = true
                }
            }

            if (!progressedInPass) {
                break
            }
        }

        if (totalExecuted > 0) {
            log.info(
                "Catch-up automático ejecutado ({}) al {}: {} operación(es) registrada(s)",
                scopeLabel,
                today,
                totalExecuted
            )
        }
        return totalExecuted
    }
}
