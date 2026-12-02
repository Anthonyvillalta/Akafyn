package com.finanza.transaction.dto

import com.finanza.transaction.entity.TransactionStatus
import com.finanza.transaction.entity.TransactionTypeCode
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.time.Instant

enum class EntryKind {
    INCOME,
    EXPENSE
}

data class CreateTransactionRequest(
    @field:NotNull(message = "El tipo de movimiento (INCOME/EXPENSE) es obligatorio")
    val kind: EntryKind,

    @field:NotNull(message = "La cuenta asociada es obligatoria")
    val accountId: Long,

    @field:NotNull(message = "La categoría es obligatoria")
    val categoryId: Long,

    val paymentMethodId: Short? = null,

    @field:NotNull(message = "El monto es obligatorio")
    @field:DecimalMin(value = "0.01", message = "El monto debe ser mayor a cero")
    val amount: BigDecimal,

    @field:NotBlank(message = "La descripción es obligatoria")
    @field:Size(min = 2, max = 200, message = "La descripción debe tener entre 2 y 200 caracteres")
    val description: String,

    @field:Size(max = 120, message = "La fuente o comercio no puede exceder 120 caracteres")
    val sourceOrMerchant: String? = null,

    @field:Size(max = 2000, message = "Las observaciones no pueden exceder 2000 caracteres")
    val notes: String? = null,

    val transactionDate: Instant? = null
)

data class UpdateTransactionRequest(
    @field:NotNull(message = "La cuenta asociada es obligatoria")
    val accountId: Long,

    @field:NotNull(message = "La categoría es obligatoria")
    val categoryId: Long,

    val paymentMethodId: Short? = null,

    @field:NotNull(message = "El monto es obligatorio")
    @field:DecimalMin(value = "0.01", message = "El monto debe ser mayor a cero")
    val amount: BigDecimal,

    @field:NotBlank(message = "La descripción es obligatoria")
    @field:Size(min = 2, max = 200, message = "La descripción debe tener entre 2 y 200 caracteres")
    val description: String,

    @field:Size(max = 120)
    val sourceOrMerchant: String? = null,

    @field:Size(max = 2000)
    val notes: String? = null,

    val transactionDate: Instant? = null
)

data class VoidTransactionRequest(
    @field:NotBlank(message = "Debes indicar el motivo de anulación")
    @field:Size(min = 3, max = 255, message = "El motivo debe tener entre 3 y 255 caracteres")
    val reason: String
)

data class TransactionDto(
    val id: Long,
    val referenceCode: String,
    val typeCode: TransactionTypeCode,
    val typeName: String,
    val balanceSign: Int,
    val accountId: Long,
    val accountName: String,
    val categoryId: Long?,
    val categoryName: String?,
    val categoryColorHex: String?,
    val categoryIconName: String?,
    val paymentMethodId: Short?,
    val paymentMethodName: String?,
    val transferId: Long?,
    val originalTransactionId: Long?,
    val amount: BigDecimal,
    val currency: String,
    val exchangeRateToBase: BigDecimal,
    val baseAmount: BigDecimal,
    val description: String,
    val sourceOrMerchant: String?,
    val notes: String?,
    val hasReceipt: Boolean,
    val transactionDate: Instant,
    val status: TransactionStatus,
    val voidedAt: Instant?,
    val voidReason: String?,
    val createdAt: Instant
)
