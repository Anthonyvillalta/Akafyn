package com.finanza.budget.controller

import com.finanza.budget.dto.BudgetDto
import com.finanza.budget.dto.CreateBudgetRequest
import com.finanza.budget.dto.UpdateBudgetRequest
import com.finanza.budget.service.BudgetService
import com.finanza.common.response.ApiResponse
import com.finanza.security.SecurityUtils
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/budgets")
@Tag(name = "Budgets", description = "Gestión de presupuestos, progreso real y alertas por umbral")
class BudgetController(
    private val budgetService: BudgetService
) {

    @GetMapping
    @Operation(summary = "Listar presupuestos activos con progreso en tiempo real")
    fun listActive(): ApiResponse<List<BudgetDto>> =
        ApiResponse.ok(budgetService.listActiveBudgets(SecurityUtils.currentUserId()), "Presupuestos activos")

    @GetMapping("/history")
    @Operation(summary = "Consultar historial completo de presupuestos")
    fun history(): ApiResponse<List<BudgetDto>> =
        ApiResponse.ok(budgetService.listBudgetHistory(SecurityUtils.currentUserId()), "Historial de presupuestos")

    @PostMapping
    @Operation(summary = "Crear presupuesto mensual, semanal o personalizado")
    fun create(@Valid @RequestBody request: CreateBudgetRequest): ResponseEntity<ApiResponse<BudgetDto>> {
        val created = budgetService.createBudget(SecurityUtils.currentUserId(), request)
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok(created, "Presupuesto creado correctamente"))
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener detalle de presupuesto")
    fun getById(@PathVariable id: Long): ApiResponse<BudgetDto> =
        ApiResponse.ok(budgetService.getBudget(SecurityUtils.currentUserId(), id), "Detalle de presupuesto")

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar presupuesto")
    fun update(
        @PathVariable id: Long,
        @Valid @RequestBody request: UpdateBudgetRequest
    ): ApiResponse<BudgetDto> = ApiResponse.ok(
        budgetService.updateBudget(SecurityUtils.currentUserId(), id, request),
        "Presupuesto actualizado correctamente"
    )

    @DeleteMapping("/{id}")
    @Operation(summary = "Archivar presupuesto")
    fun archive(@PathVariable id: Long): ApiResponse<Unit> {
        budgetService.archiveBudget(SecurityUtils.currentUserId(), id)
        return ApiResponse.okMessage("Presupuesto archivado correctamente")
    }
}
