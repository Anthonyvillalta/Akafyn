package com.finanza.transaction.controller

import com.finanza.common.response.ApiResponse
import com.finanza.transaction.dto.PaymentMethodDto
import com.finanza.transaction.dto.TransactionTypeDto
import com.finanza.transaction.service.CatalogService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/catalogs")
@Tag(name = "Catalogs", description = "Catálogos del sistema para métodos de pago y tipos de operación")
class CatalogController(
    private val catalogService: CatalogService
) {

    @GetMapping("/payment-methods")
    @Operation(summary = "Listar métodos de pago activos")
    fun getPaymentMethods(): ApiResponse<List<PaymentMethodDto>> =
        ApiResponse.ok(catalogService.listPaymentMethods(), "Métodos de pago obtenidos")

    @GetMapping("/transaction-types")
    @Operation(summary = "Listar tipos de operación financiera")
    fun getTransactionTypes(): ApiResponse<List<TransactionTypeDto>> =
        ApiResponse.ok(catalogService.listTransactionTypes(), "Tipos de transacción obtenidos")
}
