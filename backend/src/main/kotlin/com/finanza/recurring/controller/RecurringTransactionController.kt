package com.finanza.recurring.controller

import com.finanza.common.response.ApiResponse
import com.finanza.recurring.dto.CreateRecurringRequest
import com.finanza.recurring.dto.ExecuteRecurringRequest
import com.finanza.recurring.dto.RecurringTransactionDto
import com.finanza.recurring.dto.UpdateRecurringRequest
import com.finanza.recurring.service.RecurringAutoExecutionService
import com.finanza.recurring.service.RecurringTransactionService
import com.finanza.security.SecurityUtils
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/recurring-transactions")
@Tag(name = "Recurring Transactions", description = "Programación y control sin duplicidad de gastos/ingresos recurrentes")
class RecurringTransactionController(
    private val recurringService: RecurringTransactionService,
    private val recurringAutoExecutionService: RecurringAutoExecutionService
) {

    @GetMapping
    @Operation(summary = "Listar operaciones recurrentes")
    fun list(): ApiResponse<List<RecurringTransactionDto>> {
        val userId = SecurityUtils.currentUserId()
        recurringAutoExecutionService.processDueForUser(userId)
        return ApiResponse.ok(recurringService.listRecurring(userId), "Recurrencias obtenidas")
    }

    @PostMapping
    @Operation(summary = "Crear operación recurrente diaria, semanal, mensual o anual")
    fun create(
        @Valid @RequestBody request: CreateRecurringRequest
    ): ResponseEntity<ApiResponse<RecurringTransactionDto>> {
        val created = recurringService.createRecurring(SecurityUtils.currentUserId(), request)
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok(created, "Operación recurrente programada"))
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar detalle e historial de ejecuciones")
    fun getDetail(@PathVariable id: Long): ApiResponse<RecurringTransactionDto> =
        ApiResponse.ok(recurringService.getRecurringDetail(SecurityUtils.currentUserId(), id), "Detalle de recurrencia")

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar programación recurrente")
    fun update(
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateRecurringRequest
    ): ApiResponse<RecurringTransactionDto> = ApiResponse.ok(
        recurringService.updateRecurring(SecurityUtils.currentUserId(), id, request),
        "Programación actualizada"
    )

    @PatchMapping("/{id}/pause")
    @Operation(summary = "Pausar programación recurrente")
    fun pause(@PathVariable id: Long): ApiResponse<RecurringTransactionDto> =
        ApiResponse.ok(recurringService.setActiveState(SecurityUtils.currentUserId(), id, false), "Recurrencia pausada")

    @PatchMapping("/{id}/resume")
    @Operation(summary = "Reanudar programación recurrente")
    fun resume(@PathVariable id: Long): ApiResponse<RecurringTransactionDto> =
        ApiResponse.ok(recurringService.setActiveState(SecurityUtils.currentUserId(), id, true), "Recurrencia reanudada")

    @DeleteMapping("/{id}")
    @Operation(summary = "Desactivar programación recurrente futura")
    fun delete(@PathVariable id: Long): ApiResponse<Unit> {
        recurringService.setActiveState(SecurityUtils.currentUserId(), id, false)
        return ApiResponse.okMessage("Programación recurrente desactivada")
    }

    @PostMapping("/{id}/execute-now")
    @Operation(summary = "Ejecutar manualmente el siguiente vencimiento evitando doble registro (permite ajustar monto o cuenta)")
    fun executeNow(
        @PathVariable id: Long,
        @Valid @RequestBody(required = false) request: ExecuteRecurringRequest? = null
    ): ApiResponse<RecurringTransactionDto> = ApiResponse.ok(
        recurringService.executeNow(SecurityUtils.currentUserId(), id, request),
        "Ejecución procesada correctamente"
    )
}
