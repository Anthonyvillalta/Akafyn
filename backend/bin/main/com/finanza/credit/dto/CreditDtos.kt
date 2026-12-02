package com.finanza.credit.dto

import com.finanza.budget.dto.BudgetAlertLevel
import com.finanza.credit.entity.CardPurchaseStatus
import com.finanza.credit.entity.CreditCardStatus
import com.finanza.credit.entity.LoanPaymentType
import com.finanza.credit.entity.LoanStatus
import jakarta.validation.constraints.DecimalMax
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

// ---- Préstamos ----

data class CreateLoanRequest(
    @field:NotBlank(message = "La entidad financiera es obligatoria")
    @field:Size(min = 2, max = 80)
    val lenderName: String,

    @field:NotBlank(message = "El nombre del préstamo es obligatorio")
    @field:Size(min = 2, max = 120)
    val name: String,

    @field:Size(max = 60)
    val productType: String? = null,

    @field:Size(max = 60)
    val contractNumber: String? = null,

    val disbursementDate: LocalDate? = null,

    @field:Size(min = 3, max = 3)
    val currency: String = "PEN",

    @field:NotNull(message = "El monto desembolsado es obligatorio")
    @field:DecimalMin(value = "0.01", message = "El monto desembolsado debe ser mayor a cero")
    val principalAmount: BigDecimal,

    @field:DecimalMin(value = "0.01", message = "El monto financiado debe ser mayor a cero")
    val financedAmount: BigDecimal? = null,

    @field:DecimalMin(value = "0.00", message = "El seguro desgravamen no puede ser negativo")
    val insuranceAmount: BigDecimal? = null,

    @field:Min(value = 1, message = "Debe tener al menos 1 cuota")
    @field:Max(value = 360, message = "Máximo 360 cuotas")
    val totalInstallments: Int,

    @field:Min(value = 0, message = "Las cuotas pagadas no pueden ser negativas")
    val paidInstallments: Int = 0,

    @field:DecimalMin(value = "0.01", message = "La cuota mensual debe ser mayor a cero")
    val monthlyInstallment: BigDecimal? = null,

    @field:DecimalMin(value = "0.00", message = "El saldo pendiente no puede ser negativo")
    val remainingBalanceOverride: BigDecimal? = null,

    @field:DecimalMin(value = "0.00")
    @field:DecimalMax(value = "300.00")
    val tea: BigDecimal? = null,

    @field:DecimalMin(value = "0.00")
    @field:DecimalMax(value = "100.00")
    val tem: BigDecimal? = null,

    @field:DecimalMin(value = "0.00")
    @field:DecimalMax(value = "400.00")
    val tcea: BigDecimal? = null,

    @field:Min(value = 1, message = "El día de pago debe estar entre 1 y 31")
    @field:Max(value = 31, message = "El día de pago debe estar entre 1 y 31")
    val paymentDay: Int,

    val nextPaymentDate: LocalDate? = null,

    @field:Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Color hexadecimal inválido")
    val colorHex: String = "#0047BA",

    @field:Size(max = 255)
    val notes: String? = null
)

data class PayLoanRequest(
    @field:NotNull(message = "Selecciona la cuenta desde donde pagas")
    val accountId: Long,

    @field:DecimalMin(value = "0.01", message = "El monto a pagar debe ser mayor a cero")
    val amount: BigDecimal? = null,

    val paymentType: LoanPaymentType = LoanPaymentType.INSTALLMENT,

    val paymentMethodId: Short? = null,

    @field:Size(max = 255)
    val notes: String? = null
)

data class LoanPaymentDto(
    val id: Long,
    val accountId: Long,
    val accountName: String,
    val transactionId: Long?,
    val installmentNumber: Int?,
    val paymentType: LoanPaymentType,
    val amount: BigDecimal,
    val currency: String,
    val notes: String?,
    val paidAt: Instant
)

data class LoanDto(
    val id: Long,
    val lenderName: String,
    val name: String,
    val productType: String?,
    val contractNumber: String?,
    val disbursementDate: LocalDate?,
    val currency: String,
    val principalAmount: BigDecimal,
    val financedAmount: BigDecimal?,
    val insuranceAmount: BigDecimal?,
    val totalInstallments: Int,
    val paidInstallments: Int,
    val remainingInstallments: Int,
    val monthlyInstallment: BigDecimal,
    val tea: BigDecimal?,
    val tem: BigDecimal?,
    val tcea: BigDecimal?,
    val paymentDay: Int,
    val nextPaymentDate: LocalDate,
    val remainingBalance: BigDecimal,
    val totalPaid: BigDecimal,
    val progressPercentage: BigDecimal,
    val colorHex: String,
    val notes: String?,
    val status: LoanStatus,
    val createdAt: Instant,
    val payments: List<LoanPaymentDto> = emptyList()
)

// ---- Tarjetas de crédito ----

data class CreateCreditCardRequest(
    @field:NotBlank(message = "El emisor de la tarjeta es obligatorio")
    @field:Size(min = 2, max = 80)
    val issuerName: String,

    @field:NotBlank(message = "El nombre o alias de la tarjeta es obligatorio")
    @field:Size(min = 2, max = 120)
    val name: String,

    @field:Pattern(regexp = "^[0-9]{4}$", message = "Los últimos 4 dígitos deben ser 4 números")
    val lastFourDigits: String? = null,

    @field:Size(min = 3, max = 3)
    val currency: String = "PEN",

    @field:NotNull(message = "La línea de crédito es obligatoria")
    @field:DecimalMin(value = "1.00", message = "La línea de crédito debe ser mayor a cero")
    val creditLimit: BigDecimal,

    @field:DecimalMin(value = "0.00", message = "La deuda inicial no puede ser negativa")
    val initialUsedAmount: BigDecimal = BigDecimal.ZERO,

    @field:Min(value = 1, message = "El día de cierre debe estar entre 1 y 31")
    @field:Max(value = 31, message = "El día de cierre debe estar entre 1 y 31")
    val closingDay: Int,

    @field:Min(value = 1, message = "El día límite de pago debe estar entre 1 y 31")
    @field:Max(value = 31, message = "El día límite de pago debe estar entre 1 y 31")
    val paymentDueDay: Int,

    @field:DecimalMin(value = "0.00")
    @field:DecimalMax(value = "300.00")
    val tea: BigDecimal? = null,

    @field:Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Color hexadecimal inválido")
    val colorHex: String = "#059669"
)

data class CreateCardPurchaseRequest(
    val categoryId: Long? = null,

    @field:NotBlank(message = "El comercio es obligatorio")
    @field:Size(min = 2, max = 120)
    val merchant: String,

    @field:NotBlank(message = "La descripción es obligatoria")
    @field:Size(min = 2, max = 200)
    val description: String,

    @field:NotNull(message = "El monto es obligatorio")
    @field:DecimalMin(value = "0.01", message = "El monto debe ser mayor a cero")
    val amount: BigDecimal,

    @field:Min(value = 1, message = "Mínimo 1 cuota")
    @field:Max(value = 48, message = "Máximo 48 cuotas")
    val installments: Int = 1,

    @field:DecimalMin(value = "0.00")
    @field:DecimalMax(value = "300.00")
    val tea: BigDecimal? = null,

    val purchaseDate: LocalDate? = null,

    @field:Size(max = 255)
    val notes: String? = null
)

data class SimulateCardPurchaseRequest(
    @field:NotNull(message = "El monto a simular es obligatorio")
    @field:DecimalMin(value = "0.01", message = "El monto debe ser mayor a cero")
    val amount: BigDecimal,

    @field:Min(value = 1, message = "Mínimo 1 cuota")
    @field:Max(value = 48, message = "Máximo 48 cuotas")
    val installments: Int = 1,

    @field:DecimalMin(value = "0.00")
    @field:DecimalMax(value = "300.00")
    val tea: BigDecimal? = null,

    val categoryId: Long? = null
)

data class PayCreditCardRequest(
    @field:NotNull(message = "Selecciona la cuenta desde donde pagas")
    val accountId: Long,

    @field:NotNull(message = "El monto a pagar es obligatorio")
    @field:DecimalMin(value = "0.01", message = "El monto debe ser mayor a cero")
    val amount: BigDecimal,

    val paymentMethodId: Short? = null,

    @field:Size(max = 255)
    val notes: String? = null
)

data class CreditCardPurchaseDto(
    val id: Long,
    val categoryId: Long?,
    val categoryName: String?,
    val merchant: String,
    val description: String,
    val totalAmount: BigDecimal,
    val totalInstallments: Int,
    val paidInstallments: Int,
    val monthlyInstallment: BigDecimal,
    val tea: BigDecimal?,
    val remainingBalance: BigDecimal,
    val purchaseDate: LocalDate,
    val status: CardPurchaseStatus,
    val notes: String?
)

data class CreditCardPaymentDto(
    val id: Long,
    val accountId: Long,
    val accountName: String,
    val transactionId: Long?,
    val amount: BigDecimal,
    val currency: String,
    val notes: String?,
    val paidAt: Instant
)

data class CreditCardDto(
    val id: Long,
    val issuerName: String,
    val name: String,
    val lastFourDigits: String?,
    val currency: String,
    val creditLimit: BigDecimal,
    val usedAmount: BigDecimal,
    val availableCredit: BigDecimal,
    val utilizationPercentage: BigDecimal,
    val estimatedMonthlyDue: BigDecimal,
    val closingDay: Int,
    val paymentDueDay: Int,
    val nextClosingDate: LocalDate,
    val nextPaymentDueDate: LocalDate,
    val tea: BigDecimal?,
    val colorHex: String,
    val status: CreditCardStatus,
    val createdAt: Instant,
    val purchases: List<CreditCardPurchaseDto> = emptyList(),
    val payments: List<CreditCardPaymentDto> = emptyList()
)

data class SimulatedBudgetImpactDto(
    val budgetId: Long,
    val budgetName: String,
    val categoryName: String?,
    val currency: String,
    val budgetedAmount: BigDecimal,
    val currentSpent: BigDecimal,
    val projectedSpent: BigDecimal,
    val currentPercentage: BigDecimal,
    val projectedPercentage: BigDecimal,
    val projectedRemaining: BigDecimal,
    val projectedAlertLevel: BudgetAlertLevel,
    val wouldExceed: Boolean
)

data class CardPurchaseSimulationDto(
    val cardId: Long,
    val cardName: String,
    val currency: String,
    val purchaseAmount: BigDecimal,
    val installments: Int,
    val tea: BigDecimal,
    val monthlyInstallment: BigDecimal,
    val totalToPay: BigDecimal,
    val totalInterest: BigDecimal,
    val currentUsedAmount: BigDecimal,
    val projectedUsedAmount: BigDecimal,
    val creditLimit: BigDecimal,
    val currentAvailableCredit: BigDecimal,
    val projectedAvailableCredit: BigDecimal,
    val currentUtilizationPercentage: BigDecimal,
    val projectedUtilizationPercentage: BigDecimal,
    val exceedsCreditLimit: Boolean,
    val currentMonthlyCommitment: BigDecimal,
    val projectedMonthlyCommitment: BigDecimal,
    val baseCurrency: String,
    val budgetImpacts: List<SimulatedBudgetImpactDto>,
    val verdict: String,
    val headline: String,
    val recommendation: String
)

data class CreditsOverviewDto(
    val baseCurrency: String,
    val totalDebtInBaseCurrency: BigDecimal,
    val totalLoansDebt: BigDecimal,
    val totalCardsDebt: BigDecimal,
    val monthlyCommitment: BigDecimal,
    val activeLoansCount: Int,
    val activeCardsCount: Int,
    val loans: List<LoanDto>,
    val creditCards: List<CreditCardDto>
)
