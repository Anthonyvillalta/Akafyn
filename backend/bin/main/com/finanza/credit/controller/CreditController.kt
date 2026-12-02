package com.finanza.credit.controller

import com.finanza.common.response.ApiResponse
import com.finanza.credit.dto.CardPurchaseSimulationDto
import com.finanza.credit.dto.CreateCardPurchaseRequest
import com.finanza.credit.dto.CreateCreditCardRequest
import com.finanza.credit.dto.CreateLoanRequest
import com.finanza.credit.dto.CreditCardDto
import com.finanza.credit.dto.CreditsOverviewDto
import com.finanza.credit.dto.LoanDto
import com.finanza.credit.dto.PayCreditCardRequest
import com.finanza.credit.dto.PayLoanRequest
import com.finanza.credit.dto.SimulateCardPurchaseRequest
import com.finanza.credit.service.CreditService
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
@RequestMapping("/api/v1")
@Tag(name = "Credits & Loans", description = "Gestión de préstamos bancarios, tarjetas de crédito, compras en cuotas y simulador presupuestario")
class CreditController(
    private val creditService: CreditService
) {

    @GetMapping("/credits/overview")
    @Operation(summary = "Resumen consolidado de préstamos y tarjetas de crédito")
    fun getOverview(): ApiResponse<CreditsOverviewDto> =
        ApiResponse.ok(creditService.getOverview(SecurityUtils.currentUserId()), "Resumen de créditos obtenido")

    // ---- Préstamos ----

    @GetMapping("/loans")
    @Operation(summary = "Listar préstamos del usuario")
    fun listLoans(): ApiResponse<List<LoanDto>> =
        ApiResponse.ok(creditService.listLoans(SecurityUtils.currentUserId()), "Préstamos obtenidos")

    @PostMapping("/loans")
    @Operation(summary = "Registrar un nuevo préstamo (Interbank, Mibanco, Caja Piura, etc.)")
    fun createLoan(@Valid @RequestBody request: CreateLoanRequest): ResponseEntity<ApiResponse<LoanDto>> {
        val created = creditService.createLoan(SecurityUtils.currentUserId(), request)
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok(created, "Préstamo registrado correctamente"))
    }

    @PutMapping("/loans/{id}")
    @Operation(summary = "Actualizar los detalles de un préstamo (tasas TEA/TEM/TCEA, fechas, desgravamen, saldo)")
    fun updateLoan(
        @PathVariable id: Long,
        @Valid @RequestBody request: CreateLoanRequest
    ): ApiResponse<LoanDto> = ApiResponse.ok(
        creditService.updateLoan(SecurityUtils.currentUserId(), id, request),
        "Préstamo actualizado correctamente"
    )

    @PostMapping("/loans/{id}/payments")
    @Operation(summary = "Pagar una cuota, amortización o liquidación total de préstamo")
    fun payLoan(
        @PathVariable id: Long,
        @Valid @RequestBody request: PayLoanRequest
    ): ApiResponse<LoanDto> = ApiResponse.ok(
        creditService.payLoan(SecurityUtils.currentUserId(), id, request),
        "Pago de préstamo registrado correctamente"
    )

    @DeleteMapping("/loans/{id}")
    @Operation(summary = "Eliminar préstamo")
    fun deleteLoan(@PathVariable id: Long): ApiResponse<Unit> {
        creditService.deleteLoan(SecurityUtils.currentUserId(), id)
        return ApiResponse.okMessage("Préstamo eliminado")
    }

    // ---- Tarjetas de crédito ----

    @GetMapping("/credit-cards")
    @Operation(summary = "Listar tarjetas de crédito del usuario")
    fun listCreditCards(): ApiResponse<List<CreditCardDto>> =
        ApiResponse.ok(creditService.listCreditCards(SecurityUtils.currentUserId()), "Tarjetas obtenidas")

    @PostMapping("/credit-cards")
    @Operation(summary = "Registrar una nueva tarjeta de crédito (CMR Falabella, Ripley, Oh!, BCP, etc.)")
    fun createCreditCard(
        @Valid @RequestBody request: CreateCreditCardRequest
    ): ResponseEntity<ApiResponse<CreditCardDto>> {
        val created = creditService.createCreditCard(SecurityUtils.currentUserId(), request)
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok(created, "Tarjeta de crédito registrada"))
    }

    @PostMapping("/credit-cards/{id}/purchases")
    @Operation(summary = "Registrar compra con tarjeta de crédito (1 cuota o en cuotas sin afectar gasto mensual hasta pagar)")
    fun registerPurchase(
        @PathVariable id: Long,
        @Valid @RequestBody request: CreateCardPurchaseRequest
    ): ResponseEntity<ApiResponse<CreditCardDto>> {
        val updated = creditService.registerCardPurchase(SecurityUtils.currentUserId(), id, request)
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok(updated, "Compra con tarjeta registrada"))
    }

    @PostMapping("/credit-cards/{id}/simulate-purchase")
    @Operation(summary = "Simular una compra con tarjeta antes de comprar (impacto en línea, cuotas y presupuestos activos)")
    fun simulatePurchase(
        @PathVariable id: Long,
        @Valid @RequestBody request: SimulateCardPurchaseRequest
    ): ApiResponse<CardPurchaseSimulationDto> = ApiResponse.ok(
        creditService.simulateCardPurchase(SecurityUtils.currentUserId(), id, request),
        "Simulación calculada"
    )

    @PostMapping("/credit-cards/{id}/payments")
    @Operation(summary = "Pagar tarjeta de crédito desde una cuenta (descuenta saldo, libera línea e impacta presupuesto)")
    fun payCreditCard(
        @PathVariable id: Long,
        @Valid @RequestBody request: PayCreditCardRequest
    ): ApiResponse<CreditCardDto> = ApiResponse.ok(
        creditService.payCreditCard(SecurityUtils.currentUserId(), id, request),
        "Pago de tarjeta registrado correctamente"
    )

    @DeleteMapping("/credit-cards/{id}")
    @Operation(summary = "Eliminar tarjeta de crédito")
    fun deleteCreditCard(@PathVariable id: Long): ApiResponse<Unit> {
        creditService.deleteCreditCard(SecurityUtils.currentUserId(), id)
        return ApiResponse.okMessage("Tarjeta eliminada")
    }
}
