package com.finanza.personaldebt.dto

import com.finanza.personaldebt.entity.PersonalDebtDirection
import com.finanza.personaldebt.entity.PersonalDebtStatus
import jakarta.validation.constraints.DecimalMin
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

    @field:NotNull(message = "El monto es obligatorio")
    @field:DecimalMin(value = "0.01", message = "El monto debe ser mayor a cero")
    val amount: BigDecimal,

    val dueDate: LocalDate? = null,

    @field:Size(max = 255)
    val notes: String? = null
)

data class RecordPersonalDebtPaymentRequest(
    @field:NotNull(message = "Ingresa el monto del abono")
    @field:DecimalMin(value = "0.01", message = "El abono debe ser mayor a cero")
    val amount: BigDecimal,

    val accountId: Long? = null,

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
    val originalAmount: BigDecimal,
    val remainingAmount: BigDecimal,
    val paidAmount: BigDecimal,
    val progressPercentage: BigDecimal,
    val dueDate: LocalDate?,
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
    val openReceivableCount: Int,
    val openPayableCount: Int,
    val settledCount: Int,
    val items: List<PersonalDebtDto>
)
