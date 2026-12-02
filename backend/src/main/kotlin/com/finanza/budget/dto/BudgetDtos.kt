package com.finanza.budget.dto

import com.finanza.budget.entity.BudgetPeriodType
import com.finanza.budget.entity.BudgetStatus
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

enum class BudgetAlertLevel {
    NONE,
    WARNING_50,
    WARNING_80,
    LIMIT_100,
    EXCEEDED
}

data class BudgetDto(
    val id: Long,
    val name: String,
    val categoryId: Long?,
    val categoryName: String?,
    val periodType: BudgetPeriodType,
    val budgetedAmount: BigDecimal,
    val spentAmount: BigDecimal,
    val remainingAmount: BigDecimal,
    val percentageUsed: BigDecimal,
    val alertLevel: BudgetAlertLevel,
    val currency: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val status: BudgetStatus,
    val createdAt: Instant
)

data class CreateBudgetRequest(
    @field:NotBlank(message = "El nombre del presupuesto es obligatorio")
    @field:Size(min = 2, max = 100, message = "El nombre debe tener entre 2 y 100 caracteres")
    val name: String,

    val categoryId: Long? = null,

    @field:NotNull(message = "El tipo de período es obligatorio")
    val periodType: BudgetPeriodType,

    @field:NotNull(message = "El monto presupuestado es obligatorio")
    @field:DecimalMin(value = "0.01", message = "El monto presupuestado debe ser mayor a cero")
    val budgetedAmount: BigDecimal,

    @field:Size(min = 3, max = 3, message = "La moneda debe tener 3 caracteres ISO-4217")
    val currency: String? = null,

    @field:NotNull(message = "La fecha de inicio es obligatoria")
    val startDate: LocalDate,

    @field:NotNull(message = "La fecha de fin es obligatoria")
    val endDate: LocalDate
)

data class UpdateBudgetRequest(
    @field:NotBlank(message = "El nombre del presupuesto es obligatorio")
    @field:Size(min = 2, max = 100, message = "El nombre debe tener entre 2 y 100 caracteres")
    val name: String,

    val categoryId: Long? = null,

    @field:NotNull(message = "El tipo de período es obligatorio")
    val periodType: BudgetPeriodType,

    @field:NotNull(message = "El monto presupuestado es obligatorio")
    @field:DecimalMin(value = "0.01", message = "El monto presupuestado debe ser mayor a cero")
    val budgetedAmount: BigDecimal,

    @field:NotNull(message = "La fecha de inicio es obligatoria")
    val startDate: LocalDate,

    @field:NotNull(message = "La fecha de fin es obligatoria")
    val endDate: LocalDate
)
