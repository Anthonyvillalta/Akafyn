package com.finanza.personaldebt.dto

import com.finanza.personaldebt.entity.PersonalDebtDirection
import com.finanza.personaldebt.entity.PersonalDebtInterestPeriod
import com.finanza.personaldebt.entity.PersonalDebtStatus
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

data class CreatePersonalDebtRequest(
    @field:NotNull(message = "Indica si te deben o debes")
    val direction: PersonalDebtDirection,

    @field:NotBlank(message = "Ingresa el nombre de la persona")
    @field:Size(min = 2, max = 100)
    val counterpartyName: String,

    @field:Size(max = 30)
    val counterpartyPhone: String? = null,

    @field:NotBlank(message = "Ingresa un concepto")
    @field:Size(min = 2, max = 160)
    val concept: String,

    @field:Size(min = 3, max = 3)
    val currency: String = "PEN",

    /** Capital entregado o recibido (sin intereses). */
    @field:NotNull(message = "El monto es obligatorio")
    @field:DecimalMin(value = "0.01", message = "El monto debe ser mayor a cero")
    val amount: BigDecimal,

    @field:DecimalMin(value = "0.0", message = "La tasa no puede ser negativa")
    @field:DecimalMax(value = "500.0", message = "La tasa no puede superar 500%")
    val interestRatePct: BigDecimal = BigDecimal.ZERO,

    val interestPeriod: PersonalDebtInterestPeriod = PersonalDebtInterestPeriod.NONE,

    @field:Min(value = 1, message = "El número de periodos debe ser al menos 1")
    @field:Max(value = 365, message = "El número de periodos no puede superar 365")
    val termCount: Int = 1,

    @field:Min(value = 1, message = "Los días de plazo deben ser al menos 1")
    @field:Max(value = 1825, message = "Los días de plazo no pueden superar 5 años")
    val termDays: Int? = null,

    val startDate: LocalDate? = null,

    val dueDate: LocalDate? = null,

    /** Opcional: cuenta desde la que sale el dinero prestado (RECEIVABLE) o donde ingresa (PAYABLE). */
    val disbursementAccountId: Long? = null,

    @field:Size(max = 255)
    val notes: String? = null
)

data class RecordPersonalDebtPaymentRequest(
    @field:NotNull(message = "Ingresa el monto del abono")
    @field:DecimalMin(value = "0.01", message = "El abono debe ser mayor a cero")
    val amount: BigDecimal,

    val accountId: Long? = null,

    /** true = tras registrar este pago (ej. solo intereses), renueva el plazo y genera el interés del siguiente periodo sobre el capital pendiente. */
    val renewAfterPayment: Boolean = false,

    @field:DecimalMin(value = "0.0", message = "La tasa no puede ser negativa")
    @field:DecimalMax(value = "500.0", message = "La tasa no puede superar 500%")
    val nextPeriodRatePct: BigDecimal? = null,

    val nextDueDate: LocalDate? = null,

    @field:Size(max = 255)
    val notes: String? = null
)

data class ExtendPersonalDebtRequest(
    @field:Min(value = 1, message = "Indica al menos 1 periodo adicional")
    @field:Max(value = 365, message = "Máximo 365 periodos adicionales")
    val extraPeriods: Int = 1,

    @field:Min(value = 1, message = "Indica al menos 1 día adicional")
    @field:Max(value = 1825, message = "Máximo 1825 días")
    val extraDays: Int? = null,

    @field:DecimalMin(value = "0.0", message = "La tasa no puede ser negativa")
    @field:DecimalMax(value = "500.0", message = "La tasa no puede superar 500%")
    val interestRatePct: BigDecimal? = null,

    @field:DecimalMin(value = "0.0", message = "El interés adicional no puede ser negativo")
    val extraInterestAmount: BigDecimal? = null,

    val newDueDate: LocalDate? = null,

    /** true = calcula el nuevo interés sobre el saldo pendiente; false = sobre el capital original. */
    val applyOnRemaining: Boolean = false,

    @field:Size(max = 255)
    val notes: String? = null
)

data class PersonalDebtPaymentDto(
    val id: Long,
    val accountId: Long?,
    val accountName: String?,
    val transactionId: Long?,
    val amount: BigDecimal,
    val currency: String,
    val notes: String?,
    val paidAt: Instant
)

data class PersonalDebtDto(
    val id: Long,
    val direction: PersonalDebtDirection,
    val counterpartyName: String,
    val counterpartyPhone: String?,
    val concept: String,
    val currency: String,
    /** Capital inicial sin intereses. */
    val originalAmount: BigDecimal,
    val interestRatePct: BigDecimal,
    val interestPeriod: PersonalDebtInterestPeriod,
    val termCount: Int,
    val termDays: Int?,
    val interestAmount: BigDecimal,
    /** Total pactado = capital + interés acumulado. */
    val totalAmount: BigDecimal,
    /** Capital vivo pendiente que sigue generando interés. */
    val remainingPrincipal: BigDecimal,
    /** Interés pendiente de pago del periodo actual (ideal para botón "Solo intereses"). */
    val pendingInterestAmount: BigDecimal,
    /** Interés estimado que generará el siguiente periodo sobre el capital vivo. */
    val nextPeriodInterestPreview: BigDecimal,
    val remainingAmount: BigDecimal,
    val paidAmount: BigDecimal,
    val progressPercentage: BigDecimal,
    val startDate: LocalDate?,
    val dueDate: LocalDate?,
    val daysUntilDue: Long?,
    val disbursementAccountId: Long?,
    val disbursementAccountName: String?,
    val notes: String?,
    val status: PersonalDebtStatus,
    val createdAt: Instant,
    val payments: List<PersonalDebtPaymentDto> = emptyList()
)

data class PersonalDebtsOverviewDto(
    val baseCurrency: String,
    val totalReceivable: BigDecimal,
    val totalPayable: BigDecimal,
    val netBalance: BigDecimal,
    val totalExpectedInterestReceivable: BigDecimal,
    val totalExpectedInterestPayable: BigDecimal,
    val openReceivableCount: Int,
    val openPayableCount: Int,
    val settledCount: Int,
    val items: List<PersonalDebtDto>
)
