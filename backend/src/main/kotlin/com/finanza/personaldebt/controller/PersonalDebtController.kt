package com.finanza.personaldebt.controller

import com.finanza.common.response.ApiResponse
import com.finanza.personaldebt.dto.CreatePersonalDebtRequest
import com.finanza.personaldebt.dto.ExtendPersonalDebtRequest
import com.finanza.personaldebt.dto.PersonalDebtDto
import com.finanza.personaldebt.dto.PersonalDebtsOverviewDto
import com.finanza.personaldebt.dto.RecordPersonalDebtPaymentRequest
import com.finanza.personaldebt.service.PersonalDebtService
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
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/personal-debts")
@Tag(name = "Personal Debts", description = "Control de préstamos y deudas personales ('Me deben' y 'Debo') con intereses, plazos y abonos")
class PersonalDebtController(
    private val personalDebtService: PersonalDebtService
) {

    @GetMapping
    @Operation(summary = "Resumen y listado de deudas personales")
    fun getOverview(): ApiResponse<PersonalDebtsOverviewDto> = ApiResponse.ok(
        personalDebtService.getOverview(SecurityUtils.currentUserId()),
        "Deudas personales obtenidas"
    )

    @PostMapping
    @Operation(summary = "Registrar una nueva deuda o préstamo personal con tasa y plazo opcionales")
    fun createDebt(
        @Valid @RequestBody request: CreatePersonalDebtRequest
    ): ResponseEntity<ApiResponse<PersonalDebtDto>> = ResponseEntity.status(HttpStatus.CREATED).body(
        ApiResponse.ok(
            personalDebtService.createDebt(SecurityUtils.currentUserId(), request),
            "Deuda personal registrada"
        )
    )

    @PostMapping("/{id}/payments")
    @Operation(summary = "Registrar cobro/pago total o abono parcial de una deuda personal")
    fun recordPayment(
        @PathVariable id: Long,
        @Valid @RequestBody request: RecordPersonalDebtPaymentRequest
    ): ApiResponse<PersonalDebtDto> = ApiResponse.ok(
        personalDebtService.recordPayment(SecurityUtils.currentUserId(), id, request),
        "Abono registrado correctamente"
    )

    @PostMapping("/{id}/extend")
    @Operation(summary = "Renovar o extender el plazo de una deuda personal sumando un periodo adicional de interés")
    fun extendDebt(
        @PathVariable id: Long,
        @Valid @RequestBody request: ExtendPersonalDebtRequest
    ): ApiResponse<PersonalDebtDto> = ApiResponse.ok(
        personalDebtService.extendDebt(SecurityUtils.currentUserId(), id, request),
        "Plazo renovado correctamente"
    )

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar registro de deuda personal")
    fun deleteDebt(@PathVariable id: Long): ApiResponse<Unit> {
        personalDebtService.deleteDebt(SecurityUtils.currentUserId(), id)
        return ApiResponse.okMessage("Deuda personal eliminada")
    }
}
