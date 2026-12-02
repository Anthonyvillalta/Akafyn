package com.finanza.domain.repository

import com.finanza.core.common.AppResult
import com.finanza.domain.model.CardPurchaseSimulation
import com.finanza.domain.model.CreditCardItem
import com.finanza.domain.model.CreditsOverview
import com.finanza.domain.model.LoanItem
import java.math.BigDecimal

interface CreditRepository {
    suspend fun getOverview(): AppResult<CreditsOverview>

    suspend fun createLoan(
        lenderName: String,
        name: String,
        productType: String? = null,
        contractNumber: String? = null,
        disbursementDate: String? = null,
        currency: String,
        principalAmount: BigDecimal,
        financedAmount: BigDecimal? = null,
        insuranceAmount: BigDecimal? = null,
        totalInstallments: Int,
        paidInstallments: Int,
        monthlyInstallment: BigDecimal?,
        remainingBalanceOverride: BigDecimal? = null,
        tea: BigDecimal?,
        tem: BigDecimal? = null,
        tcea: BigDecimal? = null,
        paymentDay: Int,
        nextPaymentDate: String?,
        colorHex: String,
        notes: String?
    ): AppResult<LoanItem>

    suspend fun updateLoan(
        loanId: Long,
        lenderName: String,
        name: String,
        productType: String? = null,
        contractNumber: String? = null,
        disbursementDate: String? = null,
        currency: String,
        principalAmount: BigDecimal,
        financedAmount: BigDecimal? = null,
        insuranceAmount: BigDecimal? = null,
        totalInstallments: Int,
        paidInstallments: Int,
        monthlyInstallment: BigDecimal?,
        remainingBalanceOverride: BigDecimal? = null,
        tea: BigDecimal?,
        tem: BigDecimal? = null,
        tcea: BigDecimal? = null,
        paymentDay: Int,
        nextPaymentDate: String?,
        colorHex: String,
        notes: String?
    ): AppResult<LoanItem>

    suspend fun payLoan(
        loanId: Long,
        accountId: Long,
        amount: BigDecimal?,
        paymentType: String,
        paymentMethodId: Short?,
        notes: String?
    ): AppResult<LoanItem>

    suspend fun deleteLoan(loanId: Long): AppResult<Unit>

    suspend fun createCreditCard(
        issuerName: String,
        name: String,
        lastFourDigits: String?,
        currency: String,
        creditLimit: BigDecimal,
        initialUsedAmount: BigDecimal,
        closingDay: Int,
        paymentDueDay: Int,
        tea: BigDecimal?,
        colorHex: String
    ): AppResult<CreditCardItem>

    suspend fun registerCardPurchase(
        cardId: Long,
        categoryId: Long?,
        merchant: String,
        description: String,
        amount: BigDecimal,
        installments: Int,
        tea: BigDecimal?,
        purchaseDate: String?,
        notes: String?
    ): AppResult<CreditCardItem>

    suspend fun simulateCardPurchase(
        cardId: Long,
        amount: BigDecimal,
        installments: Int,
        tea: BigDecimal?,
        categoryId: Long?
    ): AppResult<CardPurchaseSimulation>

    suspend fun payCreditCard(
        cardId: Long,
        accountId: Long,
        amount: BigDecimal,
        paymentMethodId: Short?,
        notes: String?
    ): AppResult<CreditCardItem>

    suspend fun deleteCreditCard(cardId: Long): AppResult<Unit>
}
