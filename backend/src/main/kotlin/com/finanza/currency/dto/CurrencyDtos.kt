package com.finanza.currency.dto

import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.time.Instant

data class ExchangeRateDto(
    val id: Long,
    val baseCurrency: String,
    val targetCurrency: String,
    val rate: BigDecimal,
    val source: String,
    val effectiveAt: Instant
)

data class CreateExchangeRateRequest(
    @field:NotBlank(message = "La moneda base es obligatoria")
    @field:Size(min = 3, max = 3, message = "La moneda base debe tener 3 caracteres ISO-4217")
    val baseCurrency: String,

    @field:NotBlank(message = "La moneda destino es obligatoria")
    @field:Size(min = 3, max = 3, message = "La moneda destino debe tener 3 caracteres ISO-4217")
    val targetCurrency: String,

    @field:NotNull(message = "La tasa de cambio es obligatoria")
    @field:DecimalMin(value = "0.00000001", message = "La tasa de cambio debe ser mayor a cero")
    val rate: BigDecimal,

    @field:Size(max = 50, message = "La fuente no puede exceder 50 caracteres")
    val source: String? = "USER_MANUAL"
)
