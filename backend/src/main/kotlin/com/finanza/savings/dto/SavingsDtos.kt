package com.finanza.savings.dto

import com.finanza.savings.entity.SavingsGoalStatus
import com.finanza.savings.entity.SavingsMovementKind
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

data class SavingsGoalDto(
    val id: Long,
    val name: String,
    val linkedAccountId: Long?,
    val linkedAccountName: String?,
    val targetAmount: BigDecimal,
    val currentAmount: BigDecimal,
    val remainingAmount: BigDecimal,
    val progressPercentage: BigDecimal,
    val currency: String,
    val targetDate: LocalDate?,
    val iconName: String,
    val colorHex: String,
    val status: SavingsGoalStatus,
    val completedAt: Instant?,
    val createdAt: Instant
)

data class SavingsContributionDto(
    val id: Long,
    val savingsGoalId: Long,
    val accountId: Long,
    val accountName: String,
    val transactionId: Long,
    val movementKind: SavingsMovementKind,
    val amount: BigDecimal,
    val notes: String?,
    val contributedAt: Instant
)

data class CreateSavingsGoalRequest(
    @field:NotBlank(message = "El nombre del objetivo es obligatorio")
    @field:Size(min = 2, max = 120, message = "El nombre debe tener entre 2 y 120 caracteres")
    val name: String,

    @field:NotNull(message = "El monto objetivo es obligatorio")
    @field:DecimalMin(value = "0.01", message = "El monto objetivo debe ser mayor a cero")
    val targetAmount: BigDecimal,

    val linkedAccountId: Long? = null,

    @field:Size(min = 3, max = 3)
    val currency: String? = null,

    val targetDate: LocalDate? = null,

    @field:Size(max = 50)
    val iconName: String = "savings",

    @field:Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Color HEX inválido")
    val colorHex: String = "#FF6B00"
)

data class UpdateSavingsGoalRequest(
    @field:NotBlank(message = "El nombre del objetivo es obligatorio")
    @field:Size(min = 2, max = 120)
    val name: String,

    @field:NotNull(message = "El monto objetivo es obligatorio")
    @field:DecimalMin(value = "0.01")
    val targetAmount: BigDecimal,

    val linkedAccountId: Long? = null,
    val targetDate: LocalDate? = null,

    @field:Size(max = 50)
    val iconName: String = "savings",

    @field:Pattern(regexp = "^#[0-9A-Fa-f]{6}$")
    val colorHex: String = "#FF6B00"
)

data class SavingsMovementRequest(
    val accountId: Long? = null,

    @field:NotNull(message = "El monto es obligatorio")
    @field:DecimalMin(value = "0.01", message = "El monto debe ser mayor a cero")
    val amount: BigDecimal,

    @field:Size(max = 255)
    val notes: String? = null
)
