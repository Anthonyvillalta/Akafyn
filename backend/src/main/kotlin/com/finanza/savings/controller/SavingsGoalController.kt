package com.finanza.savings.controller

import com.finanza.common.idempotency.IdempotencyService
import com.finanza.common.response.ApiResponse
import com.finanza.common.response.PageResponse
import com.finanza.savings.dto.CreateSavingsGoalRequest
import com.finanza.savings.dto.SavingsContributionDto
import com.finanza.savings.dto.SavingsGoalDto
import com.finanza.savings.dto.SavingsMovementRequest
import com.finanza.savings.dto.UpdateSavingsGoalRequest
import com.finanza.savings.service.SavingsGoalService
import com.finanza.security.SecurityUtils
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/savings-goals")
@Tag(name = "Savings Goals", description = "Metas de ahorro y aportes contables sin duplicación de dinero")
class SavingsGoalController(
    private val savingsGoalService: SavingsGoalService,
    private val idempotencyService: IdempotencyService
) {

    @GetMapping
    @Operation(summary = "Listar objetivos de ahorro con progreso")
    fun listGoals(): ApiResponse<List<SavingsGoalDto>> =
        ApiResponse.ok(savingsGoalService.listGoals(SecurityUtils.currentUserId()), "Objetivos de ahorro obtenidos")

    @PostMapping
    @Operation(summary = "Crear objetivo de ahorro")
    fun createGoal(@Valid @RequestBody request: CreateSavingsGoalRequest): ResponseEntity<ApiResponse<SavingsGoalDto>> {
        val created = savingsGoalService.createGoal(SecurityUtils.currentUserId(), request)
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok(created, "Objetivo de ahorro creado correctamente"))
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar detalle de objetivo de ahorro")
    fun getGoal(@PathVariable id: Long): ApiResponse<SavingsGoalDto> =
        ApiResponse.ok(savingsGoalService.getGoal(SecurityUtils.currentUserId(), id), "Detalle de objetivo")

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar objetivo de ahorro")
    fun updateGoal(
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateSavingsGoalRequest
    ): ApiResponse<SavingsGoalDto> = ApiResponse.ok(
        savingsGoalService.updateGoal(SecurityUtils.currentUserId(), id, request),
        "Objetivo actualizado correctamente"
    )

    @PostMapping("/{id}/contributions")
    @Operation(summary = "Registrar aporte hacia un objetivo de ahorro")
    fun contribute(
        @PathVariable id: Long,
        @Valid @RequestBody request: SavingsMovementRequest,
        @RequestHeader(value = "Idempotency-Key", required = false) idempotencyKey: String?,
        httpRequest: HttpServletRequest
    ): ResponseEntity<ApiResponse<SavingsGoalDto>> {
        val userId = SecurityUtils.currentUserId()
        return idempotencyService.execute(
            userId = userId,
            idempotencyKey = idempotencyKey,
            endpoint = "POST:/api/v1/savings-goals/$id/contributions",
            requestPayload = request,
            responseType = SavingsGoalDto::class.java,
            successStatus = HttpStatus.CREATED
        ) {
            val updated = savingsGoalService.contribute(
                userId = userId,
                goalId = id,
                request = request,
                ipAddress = extractIp(httpRequest),
                userAgent = httpRequest.getHeader("User-Agent")
            )
            ApiResponse.ok(updated, "Aporte registrado correctamente")
        }
    }

    @PostMapping("/{id}/withdrawals")
    @Operation(summary = "Retirar fondos desde un objetivo de ahorro hacia una cuenta")
    fun withdraw(
        @PathVariable id: Long,
        @Valid @RequestBody request: SavingsMovementRequest,
        @RequestHeader(value = "Idempotency-Key", required = false) idempotencyKey: String?,
        httpRequest: HttpServletRequest
    ): ResponseEntity<ApiResponse<SavingsGoalDto>> {
        val userId = SecurityUtils.currentUserId()
        return idempotencyService.execute(
            userId = userId,
            idempotencyKey = idempotencyKey,
            endpoint = "POST:/api/v1/savings-goals/$id/withdrawals",
            requestPayload = request,
            responseType = SavingsGoalDto::class.java,
            successStatus = HttpStatus.OK
        ) {
            val updated = savingsGoalService.withdraw(
                userId = userId,
                goalId = id,
                request = request,
                ipAddress = extractIp(httpRequest),
                userAgent = httpRequest.getHeader("User-Agent")
            )
            ApiResponse.ok(updated, "Retiro registrado correctamente")
        }
    }

    @PatchMapping("/{id}/complete")
    @Operation(summary = "Marcar objetivo como completado")
    fun complete(@PathVariable id: Long): ApiResponse<SavingsGoalDto> =
        ApiResponse.ok(savingsGoalService.markCompleted(SecurityUtils.currentUserId(), id), "Objetivo completado")

    @GetMapping("/{id}/contributions")
    @Operation(summary = "Consultar historial de aportes y retiros del objetivo")
    fun contributions(
        @PathVariable id: Long,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int
    ): ApiResponse<PageResponse<SavingsContributionDto>> = ApiResponse.ok(
        savingsGoalService.listContributions(SecurityUtils.currentUserId(), id, page, size),
        "Aportes obtenidos"
    )

    private fun extractIp(request: HttpServletRequest): String? {
        val forwarded = request.getHeader("X-Forwarded-For")
        return if (!forwarded.isNullOrBlank()) forwarded.split(",").first().trim() else request.remoteAddr
    }
}
