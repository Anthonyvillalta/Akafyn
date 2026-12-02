package com.finanza.currency.controller

import com.finanza.common.response.ApiResponse
import com.finanza.currency.dto.CreateExchangeRateRequest
import com.finanza.currency.dto.ExchangeRateDto
import com.finanza.currency.service.ExchangeRateService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/currencies")
@Tag(name = "Currencies", description = "Monedas soportadas y tasas de cambio")
class CurrencyController(
    private val exchangeRateService: ExchangeRateService
) {

    @GetMapping("/exchange-rates")
    @Operation(summary = "Listar tasas de cambio vigentes")
    fun listExchangeRates(): ApiResponse<List<ExchangeRateDto>> =
        ApiResponse.ok(exchangeRateService.getLatestRates(), "Tasas de cambio vigentes")

    @PostMapping("/exchange-rates")
    @Operation(summary = "Registrar una nueva tasa de cambio")
    fun createExchangeRate(
        @Valid @RequestBody request: CreateExchangeRateRequest
    ): ResponseEntity<ApiResponse<ExchangeRateDto>> {
        val created = exchangeRateService.registerRate(request)
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok(created, "Tasa de cambio registrada correctamente"))
    }
}
