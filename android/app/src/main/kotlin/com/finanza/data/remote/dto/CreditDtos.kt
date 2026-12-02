package com.finanza.data.remote.dto

import com.finanza.core.network.BigDecimalStringSerializer
import kotlinx.serialization.Serializable
import java.math.BigDecimal

@Serializable
data class CreateLoanRequestDto(
    val lenderName: String,
    val name: String,
    val productType: String? = null,
    val contractNumber: String? = null,
    val disbursementDate: String? = null,
    val currency: String = "PEN",
    @Serializable(with = BigDecimalStringSerializer::class) val principalAmount: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val financedAmount: BigDecimal? = null,
    @Serializable(with = BigDecimalStringSerializer::class) val insuranceAmount: BigDecimal? = null,
    val totalInstallments: Int,
    val paidInstallments: Int = 0,
    @Serializable(with = BigDecimalStringSerializer::class) val monthlyInstallment: BigDecimal? = null,
    @Serializable(with = BigDecimalStringSerializer::class) val remainingBalanceOverride: BigDecimal? = null,
    @Serializable(with = BigDecimalStringSerializer::class) val tea: BigDecimal? = null,
    @Serializable(with = BigDecimalStringSerializer::class) val tem: BigDecimal? = null,
    @Serializable(with = BigDecimalStringSerializer::class) val tcea: BigDecimal? = null,
    val paymentDay: Int,
    val nextPaymentDate: String? = null,
    val colorHex: String = "#0047BA",
    val notes: String? = null
)

@Serializable
data class PayLoanRequestDto(
    val accountId: Long,
    @Serializable(with = BigDecimalStringSerializer::class) val amount: BigDecimal? = null,
    val paymentType: String = "INSTALLMENT",
    val paymentMethodId: Short? = null,
    val notes: String? = null
)

@Serializable
data class LoanPaymentDto(
    val id: Long,
    val accountId: Long,
    val accountName: String,
    val transactionId: Long? = null,
    val installmentNumber: Int? = null,
    val paymentType: String,
    @Serializable(with = BigDecimalStringSerializer::class) val amount: BigDecimal,
    val currency: String,
    val notes: String? = null,
    val paidAt: String
)

@Serializable
data class LoanDto(
    val id: Long,
    val lenderName: String,
    val name: String,
    val productType: String? = null,
    val contractNumber: String? = null,
    val disbursementDate: String? = null,
    val currency: String,
    @Serializable(with = BigDecimalStringSerializer::class) val principalAmount: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val financedAmount: BigDecimal? = null,
    @Serializable(with = BigDecimalStringSerializer::class) val insuranceAmount: BigDecimal? = null,
    val totalInstallments: Int,
    val paidInstallments: Int,
    val remainingInstallments: Int,
    @Serializable(with = BigDecimalStringSerializer::class) val monthlyInstallment: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val tea: BigDecimal? = null,
    @Serializable(with = BigDecimalStringSerializer::class) val tem: BigDecimal? = null,
    @Serializable(with = BigDecimalStringSerializer::class) val tcea: BigDecimal? = null,
    val paymentDay: Int,
    val nextPaymentDate: String,
    @Serializable(with = BigDecimalStringSerializer::class) val remainingBalance: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val totalPaid: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val progressPercentage: BigDecimal,
    val colorHex: String,
    val notes: String? = null,
    val status: String,
    val createdAt: String,
    val payments: List<LoanPaymentDto> = emptyList()
)

@Serializable
data class CreateCreditCardRequestDto(
    val issuerName: String,
    val name: String,
    val lastFourDigits: String? = null,
    val currency: String = "PEN",
    @Serializable(with = BigDecimalStringSerializer::class) val creditLimit: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val initialUsedAmount: BigDecimal = BigDecimal.ZERO,
    val closingDay: Int,
    val paymentDueDay: Int,
    @Serializable(with = BigDecimalStringSerializer::class) val tea: BigDecimal? = null,
    val colorHex: String = "#059669"
)

@Serializable
data class CreateCardPurchaseRequestDto(
    val categoryId: Long? = null,
    val merchant: String,
    val description: String,
    @Serializable(with = BigDecimalStringSerializer::class) val amount: BigDecimal,
    val installments: Int = 1,
    @Serializable(with = BigDecimalStringSerializer::class) val tea: BigDecimal? = null,
    val purchaseDate: String? = null,
    val notes: String? = null
)

@Serializable
data class SimulateCardPurchaseRequestDto(
    @Serializable(with = BigDecimalStringSerializer::class) val amount: BigDecimal,
    val installments: Int = 1,
    @Serializable(with = BigDecimalStringSerializer::class) val tea: BigDecimal? = null,
    val categoryId: Long? = null
)

@Serializable
data class PayCreditCardRequestDto(
    val accountId: Long,
    @Serializable(with = BigDecimalStringSerializer::class) val amount: BigDecimal,
    val paymentMethodId: Short? = null,
    val notes: String? = null
)

@Serializable
data class CreditCardPurchaseDto(
    val id: Long,
    val categoryId: Long? = null,
    val categoryName: String? = null,
    val merchant: String,
    val description: String,
    @Serializable(with = BigDecimalStringSerializer::class) val totalAmount: BigDecimal,
    val totalInstallments: Int,
    val paidInstallments: Int,
    @Serializable(with = BigDecimalStringSerializer::class) val monthlyInstallment: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val tea: BigDecimal? = null,
    @Serializable(with = BigDecimalStringSerializer::class) val remainingBalance: BigDecimal,
    val purchaseDate: String,
    val status: String,
    val notes: String? = null
)

@Serializable
data class CreditCardPaymentDto(
    val id: Long,
    val accountId: Long,
    val accountName: String,
    val transactionId: Long? = null,
    @Serializable(with = BigDecimalStringSerializer::class) val amount: BigDecimal,
    val currency: String,
    val notes: String? = null,
    val paidAt: String
)

@Serializable
data class CreditCardDto(
    val id: Long,
    val issuerName: String,
    val name: String,
    val lastFourDigits: String? = null,
    val currency: String,
    @Serializable(with = BigDecimalStringSerializer::class) val creditLimit: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val usedAmount: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val availableCredit: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val utilizationPercentage: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val estimatedMonthlyDue: BigDecimal,
    val closingDay: Int,
    val paymentDueDay: Int,
    val nextClosingDate: String,
    val nextPaymentDueDate: String,
    @Serializable(with = BigDecimalStringSerializer::class) val tea: BigDecimal? = null,
    val colorHex: String,
    val status: String,
    val createdAt: String,
    val purchases: List<CreditCardPurchaseDto> = emptyList(),
    val payments: List<CreditCardPaymentDto> = emptyList()
)

@Serializable
data class SimulatedBudgetImpactDto(
    val budgetId: Long,
    val budgetName: String,
    val categoryName: String? = null,
    val currency: String,
    @Serializable(with = BigDecimalStringSerializer::class) val budgetedAmount: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val currentSpent: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val projectedSpent: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val currentPercentage: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val projectedPercentage: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val projectedRemaining: BigDecimal,
    val projectedAlertLevel: String,
    val wouldExceed: Boolean
)

@Serializable
data class CardPurchaseSimulationDto(
    val cardId: Long,
    val cardName: String,
    val currency: String,
    @Serializable(with = BigDecimalStringSerializer::class) val purchaseAmount: BigDecimal,
    val installments: Int,
    @Serializable(with = BigDecimalStringSerializer::class) val tea: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val monthlyInstallment: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val totalToPay: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val totalInterest: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val currentUsedAmount: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val projectedUsedAmount: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val creditLimit: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val currentAvailableCredit: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val projectedAvailableCredit: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val currentUtilizationPercentage: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val projectedUtilizationPercentage: BigDecimal,
    val exceedsCreditLimit: Boolean,
    @Serializable(with = BigDecimalStringSerializer::class) val currentMonthlyCommitment: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val projectedMonthlyCommitment: BigDecimal,
    val baseCurrency: String,
    val budgetImpacts: List<SimulatedBudgetImpactDto> = emptyList(),
    val verdict: String,
    val headline: String,
    val recommendation: String
)

@Serializable
data class CreditsOverviewDto(
    val baseCurrency: String,
    @Serializable(with = BigDecimalStringSerializer::class) val totalDebtInBaseCurrency: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val totalLoansDebt: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val totalCardsDebt: BigDecimal,
    @Serializable(with = BigDecimalStringSerializer::class) val monthlyCommitment: BigDecimal,
    val activeLoansCount: Int,
    val activeCardsCount: Int,
    val loans: List<LoanDto> = emptyList(),
    val creditCards: List<CreditCardDto> = emptyList()
)
