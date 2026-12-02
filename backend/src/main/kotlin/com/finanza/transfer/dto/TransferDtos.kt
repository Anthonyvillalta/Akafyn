package com.finanza.transfer.dto

import com.finanza.transfer.entity.TransferStatus
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.time.Instant

data class CreateTransferRequest(
    @field:NotNull(message = "La cuenta de origen es obligatoria")
    val sourceAccountId: Long,

    @field:NotNull(message = "La cuenta de destino es obligatoria")
    val destinationAccountId: Long,

    @field:NotNull(message = "El monto a transferir es obligatorio")
    @field:DecimalMin(value = "0.01", message = "El monto debe ser mayor a cero")
    val amount: BigDecimal,

    @field:DecimalMin(value = "0.00000001", message = "El tipo de cambio debe ser mayor a cero")
    val exchangeRate: BigDecimal? = null,

    @field:Size(max = 200, message = "La descripción no puede exceder 200 caracteres")
    val description: String? = null,

    val transferDate: Instant? = null
)

data class VoidTransferRequest(
    @field:NotBlank(message = "Debes indicar el motivo de anulación")
    @field:Size(min = 3, max = 255)
    val reason: String
)

data class TransferDto(
    val id: Long,
    val transferGroupId: String,
    val sourceAccountId: Long,
    val sourceAccountName: String,
    val destinationAccountId: Long,
    val destinationAccountName: String,
    val sourceAmount: BigDecimal,
    val sourceCurrency: String,
    val destinationAmount: BigDecimal,
    val destinationCurrency: String,
    val exchangeRate: BigDecimal,
    val description: String?,
    val transferDate: Instant,
    val status: TransferStatus,
    val voidedAt: Instant?,
    val voidReason: String?,
    val createdAt: Instant
)
