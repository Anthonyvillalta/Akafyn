package com.finanza.domain.model

import java.math.BigDecimal

data class LoanPaymentItem(
    val id: Long,
    val accountId: Long,
    val accountName: String,
    val transactionId: Long?,
    val installmentNumber: Int?,
    val paymentType: String,
    val amount: BigDecimal,
    val currency: String,
    val notes: String?,
    val paidAt: String
)

data class LoanItem(
    val id: Long,
    val lenderName: String,
    val name: String,
    val productType: String? = null,
    val contractNumber: String? = null,
    val disbursementDate: String? = null,
    val currency: String,
    val principalAmount: BigDecimal,
    val financedAmount: BigDecimal? = null,
    val insuranceAmount: BigDecimal? = null,
    val totalInstallments: Int,
    val paidInstallments: Int,
    val remainingInstallments: Int,
    val monthlyInstallment: BigDecimal,
    val tea: BigDecimal?,
    val tem: BigDecimal? = null,
    val tcea: BigDecimal? = null,
    val paymentDay: Int,
    val nextPaymentDate: String,
    val remainingBalance: BigDecimal,
    val totalPaid: BigDecimal,
    val progressPercentage: BigDecimal,
    val colorHex: String,
    val notes: String?,
    val status: String,
    val createdAt: String,
    val payments: List<LoanPaymentItem> = emptyList()
)

data class CreditCardPurchaseItem(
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
    val purchaseDate: String,
    val status: String,
    val notes: String?
)

data class CreditCardPaymentItem(
    val id: Long,
    val accountId: Long,
    val accountName: String,
    val transactionId: Long?,
    val amount: BigDecimal,
    val currency: String,
    val notes: String?,
    val paidAt: String
)

data class CreditCardItem(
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
    val nextClosingDate: String,
    val nextPaymentDueDate: String,
    val tea: BigDecimal?,
    val colorHex: String,
    val status: String,
    val createdAt: String,
    val purchases: List<CreditCardPurchaseItem> = emptyList(),
    val payments: List<CreditCardPaymentItem> = emptyList()
)

data class SimulatedBudgetImpact(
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
    val projectedAlertLevel: String,
    val wouldExceed: Boolean
)

data class CardPurchaseSimulation(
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
    val budgetImpacts: List<SimulatedBudgetImpact>,
    val verdict: String,
    val headline: String,
    val recommendation: String
)

data class CreditsOverview(
    val baseCurrency: String,
    val totalDebtInBaseCurrency: BigDecimal,
    val totalLoansDebt: BigDecimal,
    val totalCardsDebt: BigDecimal,
    val monthlyCommitment: BigDecimal,
    val activeLoansCount: Int,
    val activeCardsCount: Int,
    val loans: List<LoanItem>,
    val creditCards: List<CreditCardItem>
)
