package com.finanza.recurring.dto

import com.finanza.recurring.entity.RecurringExecutionStatus
import com.finanza.recurring.entity.RecurringFrequency
import com.finanza.transaction.dto.EntryKind
import jakarta.validation.constraints.DecimalMax
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

data class CreateRecurringRequest(
    @field:NotNull(message = "El tipo de operación (INCOME/EXPENSE) es obligatorio")
    val kind: EntryKind = EntryKind.EXPENSE,

    @field:NotNull(message = "La cuenta asociada es obligatoria")
    val accountId: Long,

    @field:NotNull(message = "La categoría es obligatoria")
    val categoryId: Long,

    val paymentMethodId: Short? = null,

    @field:NotBlank(message = "El título es obligatorio")
    @field:Size(min = 2, max = 120)
    val title: String,

    @field:Size(max = 200)
    val description: String? = null,

    @field:NotNull(message = "El monto es obligatorio")
    @field:DecimalMin(value = "0.01", message = "El monto debe ser mayor a cero")
    val amount: BigDecimal,

    @field:DecimalMin(value = "0.01", message = "El monto de la segunda quincena debe ser mayor a cero")
    val secondAmount: BigDecimal? = null,

    @field:NotNull(message = "La frecuencia es obligatoria")
    val frequency: RecurringFrequency,

    @field:Min(value = 1, message = "El intervalo debe ser al menos 1")
    val intervalValue: Int = 1,

    @field:Min(value = 1, message = "El día debe estar entre 1 y 31")
    @field:Max(value = 31, message = "El día debe estar entre 1 y 31")
    val firstDayOfMonth: Int? = null,

    @field:Min(value = 1, message = "El mes debe estar entre 1 y 12")
    @field:Max(value = 12, message = "El mes debe estar entre 1 y 12")
    val firstMonthOfYear: Int? = null,

    @field:Min(value = 1, message = "El segundo día debe estar entre 1 y 31")
    @field:Max(value = 31, message = "El segundo día debe estar entre 1 y 31")
    val secondDayOfMonth: Int? = null,

    @field:Min(value = 1, message = "El segundo mes debe estar entre 1 y 12")
    @field:Max(value = 12, message = "El segundo mes debe estar entre 1 y 12")
    val secondMonthOfYear: Int? = null,

    val endOfMonth: Boolean = false,

    @field:DecimalMin(value = "0.01", message = "El porcentaje debe ser mayor a 0")
    @field:DecimalMax(value = "99.99", message = "El porcentaje debe ser menor a 100")
    val firstSplitPercentage: BigDecimal? = null,

    @field:NotNull(message = "La fecha de inicio es obligatoria")
    val startDate: LocalDate,

    val endDate: LocalDate? = null
)

data class UpdateRecurringRequest(
    @field:NotNull(message = "La cuenta asociada es obligatoria")
    val accountId: Long,

    @field:NotNull(message = "La categoría es obligatoria")
    val categoryId: Long,

    val paymentMethodId: Short? = null,

    @field:NotBlank(message = "El título es obligatorio")
    @field:Size(min = 2, max = 120)
    val title: String,

    @field:Size(max = 200)
    val description: String? = null,

    @field:NotNull(message = "El monto es obligatorio")
    @field:DecimalMin(value = "0.01")
    val amount: BigDecimal,

    @field:DecimalMin(value = "0.01")
    val secondAmount: BigDecimal? = null,

    @field:NotNull(message = "La frecuencia es obligatoria")
    val frequency: RecurringFrequency,

    @field:Min(value = 1)
    val intervalValue: Int = 1,

    @field:Min(value = 1)
    @field:Max(value = 31)
    val firstDayOfMonth: Int? = null,

    @field:Min(value = 1)
    @field:Max(value = 12)
    val firstMonthOfYear: Int? = null,

    @field:Min(value = 1)
    @field:Max(value = 31)
    val secondDayOfMonth: Int? = null,

    @field:Min(value = 1)
    @field:Max(value = 12)
    val secondMonthOfYear: Int? = null,

    val endOfMonth: Boolean = false,

    @field:DecimalMin(value = "0.01")
    @field:DecimalMax(value = "99.99")
    val firstSplitPercentage: BigDecimal? = null,

    val startDate: LocalDate? = null,

    val endDate: LocalDate? = null
)

data class ExecuteRecurringRequest(
    @field:DecimalMin(value = "0.01", message = "El monto debe ser mayor a cero")
    val amount: BigDecimal? = null,

    val accountId: Long? = null,

    val paymentMethodId: Short? = null,

    @field:Size(max = 255)
    val notes: String? = null
)

data class RecurringExecutionDto(
    val id: Long,
    val scheduledDate: LocalDate,
    val transactionId: Long?,
    val executionStatus: RecurringExecutionStatus,
    val errorMessage: String?,
    val executedAt: Instant
)

data class RecurringTransactionDto(
    val id: Long,
    val kind: EntryKind,
    val accountId: Long,
    val accountName: String,
    val categoryId: Long,
    val categoryName: String,
    val paymentMethodId: Short?,
    val title: String,
    val description: String?,
    val amount: BigDecimal,
    val secondAmount: BigDecimal? = null,
    val nextExecutionAmount: BigDecimal = amount,
    val monthlyTotalAmount: BigDecimal = amount,
    val currency: String,
    val frequency: RecurringFrequency,
    val intervalValue: Int,
    val firstDayOfMonth: Int? = null,
    val firstMonthOfYear: Int? = null,
    val secondDayOfMonth: Int? = null,
    val secondMonthOfYear: Int? = null,
    val endOfMonth: Boolean = false,
    val firstSplitPercentage: BigDecimal? = null,
    val startDate: LocalDate,
    val endDate: LocalDate?,
    val nextExecutionDate: LocalDate,
    val active: Boolean,
    val completed: Boolean = false,
    val createdAt: Instant,
    val executions: List<RecurringExecutionDto> = emptyList()
)
