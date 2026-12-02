package com.finanza.data.repository

import com.finanza.core.common.AppResult
import com.finanza.core.common.FinancialEventsBus
import com.finanza.core.network.safeApiCall
import com.finanza.data.remote.api.CreditApi
import com.finanza.data.remote.dto.CardPurchaseSimulationDto
import com.finanza.data.remote.dto.CreateCardPurchaseRequestDto
import com.finanza.data.remote.dto.CreateCreditCardRequestDto
import com.finanza.data.remote.dto.CreateLoanRequestDto
import com.finanza.data.remote.dto.CreditCardDto
import com.finanza.data.remote.dto.CreditCardPaymentDto
import com.finanza.data.remote.dto.CreditCardPurchaseDto
import com.finanza.data.remote.dto.CreditsOverviewDto
import com.finanza.data.remote.dto.LoanDto
import com.finanza.data.remote.dto.LoanPaymentDto
import com.finanza.data.remote.dto.PayCreditCardRequestDto
import com.finanza.data.remote.dto.PayLoanRequestDto
import com.finanza.data.remote.dto.SimulateCardPurchaseRequestDto
import com.finanza.data.remote.dto.SimulatedBudgetImpactDto
import com.finanza.domain.model.CardPurchaseSimulation
import com.finanza.domain.model.CreditCardItem
import com.finanza.domain.model.CreditCardPaymentItem
import com.finanza.domain.model.CreditCardPurchaseItem
import com.finanza.domain.model.CreditsOverview
import com.finanza.domain.model.LoanItem
import com.finanza.domain.model.LoanPaymentItem
import com.finanza.domain.model.SimulatedBudgetImpact
import com.finanza.domain.repository.CreditRepository
import kotlinx.serialization.json.Json
import java.math.BigDecimal
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CreditRepositoryImpl @Inject constructor(
    private val creditApi: CreditApi,
    private val eventsBus: FinancialEventsBus,
    private val json: Json
) : CreditRepository {

    override suspend fun getOverview(): AppResult<CreditsOverview> =
        when (val res = safeApiCall(json) { creditApi.getOverview() }) {
            is AppResult.Success -> AppResult.Success(res.data.toDomain(), res.message)
            is AppResult.Error -> res
        }

    override suspend fun createLoan(
        lenderName: String,
        name: String,
        productType: String?,
        contractNumber: String?,
        disbursementDate: String?,
        currency: String,
        principalAmount: BigDecimal,
        financedAmount: BigDecimal?,
        insuranceAmount: BigDecimal?,
        totalInstallments: Int,
        paidInstallments: Int,
        monthlyInstallment: BigDecimal?,
        remainingBalanceOverride: BigDecimal?,
        tea: BigDecimal?,
        tem: BigDecimal?,
        tcea: BigDecimal?,
        paymentDay: Int,
        nextPaymentDate: String?,
        colorHex: String,
        notes: String?
    ): AppResult<LoanItem> {
        val req = CreateLoanRequestDto(
            lenderName = lenderName,
            name = name,
            productType = productType,
            contractNumber = contractNumber,
            disbursementDate = disbursementDate,
            currency = currency,
            principalAmount = principalAmount,
            financedAmount = financedAmount,
            insuranceAmount = insuranceAmount,
            totalInstallments = totalInstallments,
            paidInstallments = paidInstallments,
            monthlyInstallment = monthlyInstallment,
            remainingBalanceOverride = remainingBalanceOverride,
            tea = tea,
            tem = tem,
            tcea = tcea,
            paymentDay = paymentDay,
            nextPaymentDate = nextPaymentDate,
            colorHex = colorHex,
            notes = notes
        )
        return when (val res = safeApiCall(json) { creditApi.createLoan(req) }) {
            is AppResult.Success -> {
                eventsBus.notifyDataChanged()
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }
    }

    override suspend fun updateLoan(
        loanId: Long,
        lenderName: String,
        name: String,
        productType: String?,
        contractNumber: String?,
        disbursementDate: String?,
        currency: String,
        principalAmount: BigDecimal,
        financedAmount: BigDecimal?,
        insuranceAmount: BigDecimal?,
        totalInstallments: Int,
        paidInstallments: Int,
        monthlyInstallment: BigDecimal?,
        remainingBalanceOverride: BigDecimal?,
        tea: BigDecimal?,
        tem: BigDecimal?,
        tcea: BigDecimal?,
        paymentDay: Int,
        nextPaymentDate: String?,
        colorHex: String,
        notes: String?
    ): AppResult<LoanItem> {
        val req = CreateLoanRequestDto(
            lenderName = lenderName,
            name = name,
            productType = productType,
            contractNumber = contractNumber,
            disbursementDate = disbursementDate,
            currency = currency,
            principalAmount = principalAmount,
            financedAmount = financedAmount,
            insuranceAmount = insuranceAmount,
            totalInstallments = totalInstallments,
            paidInstallments = paidInstallments,
            monthlyInstallment = monthlyInstallment,
            remainingBalanceOverride = remainingBalanceOverride,
            tea = tea,
            tem = tem,
            tcea = tcea,
            paymentDay = paymentDay,
            nextPaymentDate = nextPaymentDate,
            colorHex = colorHex,
            notes = notes
        )
        return when (val res = safeApiCall(json) { creditApi.updateLoan(loanId, req) }) {
            is AppResult.Success -> {
                eventsBus.notifyDataChanged()
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }
    }

    override suspend fun payLoan(
        loanId: Long,
        accountId: Long,
        amount: BigDecimal?,
        paymentType: String,
        paymentMethodId: Short?,
        notes: String?
    ): AppResult<LoanItem> {
        val req = PayLoanRequestDto(
            accountId = accountId,
            amount = amount,
            paymentType = paymentType,
            paymentMethodId = paymentMethodId,
            notes = notes
        )
        return when (val res = safeApiCall(json) { creditApi.payLoan(loanId, req) }) {
            is AppResult.Success -> {
                eventsBus.notifyDataChanged()
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }
    }

    override suspend fun deleteLoan(loanId: Long): AppResult<Unit> =
        safeApiCall(json) { creditApi.deleteLoan(loanId) }.also {
            if (it is AppResult.Success) eventsBus.notifyDataChanged()
        }

    override suspend fun createCreditCard(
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
    ): AppResult<CreditCardItem> {
        val req = CreateCreditCardRequestDto(
            issuerName = issuerName,
            name = name,
            lastFourDigits = lastFourDigits,
            currency = currency,
            creditLimit = creditLimit,
            initialUsedAmount = initialUsedAmount,
            closingDay = closingDay,
            paymentDueDay = paymentDueDay,
            tea = tea,
            colorHex = colorHex
        )
        return when (val res = safeApiCall(json) { creditApi.createCreditCard(req) }) {
            is AppResult.Success -> {
                eventsBus.notifyDataChanged()
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }
    }

    override suspend fun registerCardPurchase(
        cardId: Long,
        categoryId: Long?,
        merchant: String,
        description: String,
        amount: BigDecimal,
        installments: Int,
        tea: BigDecimal?,
        purchaseDate: String?,
        notes: String?
    ): AppResult<CreditCardItem> {
        val req = CreateCardPurchaseRequestDto(
            categoryId = categoryId,
            merchant = merchant,
            description = description,
            amount = amount,
            installments = installments,
            tea = tea,
            purchaseDate = purchaseDate,
            notes = notes
        )
        return when (val res = safeApiCall(json) { creditApi.registerCardPurchase(cardId, req) }) {
            is AppResult.Success -> {
                eventsBus.notifyDataChanged()
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }
    }

    override suspend fun simulateCardPurchase(
        cardId: Long,
        amount: BigDecimal,
        installments: Int,
        tea: BigDecimal?,
        categoryId: Long?
    ): AppResult<CardPurchaseSimulation> {
        val req = SimulateCardPurchaseRequestDto(
            amount = amount,
            installments = installments,
            tea = tea,
            categoryId = categoryId
        )
        return when (val res = safeApiCall(json) { creditApi.simulateCardPurchase(cardId, req) }) {
            is AppResult.Success -> AppResult.Success(res.data.toDomain(), res.message)
            is AppResult.Error -> res
        }
    }

    override suspend fun payCreditCard(
        cardId: Long,
        accountId: Long,
        amount: BigDecimal,
        paymentMethodId: Short?,
        notes: String?
    ): AppResult<CreditCardItem> {
        val req = PayCreditCardRequestDto(
            accountId = accountId,
            amount = amount,
            paymentMethodId = paymentMethodId,
            notes = notes
        )
        return when (val res = safeApiCall(json) { creditApi.payCreditCard(cardId, req) }) {
            is AppResult.Success -> {
                eventsBus.notifyDataChanged()
                AppResult.Success(res.data.toDomain(), res.message)
            }
            is AppResult.Error -> res
        }
    }

    override suspend fun deleteCreditCard(cardId: Long): AppResult<Unit> =
        safeApiCall(json) { creditApi.deleteCreditCard(cardId) }.also {
            if (it is AppResult.Success) eventsBus.notifyDataChanged()
        }
}

private fun LoanPaymentDto.toDomain() = LoanPaymentItem(
    id = id,
    accountId = accountId,
    accountName = accountName,
    transactionId = transactionId,
    installmentNumber = installmentNumber,
    paymentType = paymentType,
    amount = amount,
    currency = currency,
    notes = notes,
    paidAt = paidAt
)

private fun LoanDto.toDomain() = LoanItem(
    id = id,
    lenderName = lenderName,
    name = name,
    productType = productType,
    contractNumber = contractNumber,
    disbursementDate = disbursementDate,
    currency = currency,
    principalAmount = principalAmount,
    financedAmount = financedAmount,
    insuranceAmount = insuranceAmount,
    totalInstallments = totalInstallments,
    paidInstallments = paidInstallments,
    remainingInstallments = remainingInstallments,
    monthlyInstallment = monthlyInstallment,
    tea = tea,
    tem = tem,
    tcea = tcea,
    paymentDay = paymentDay,
    nextPaymentDate = nextPaymentDate,
    remainingBalance = remainingBalance,
    totalPaid = totalPaid,
    progressPercentage = progressPercentage,
    colorHex = colorHex,
    notes = notes,
    status = status,
    createdAt = createdAt,
    payments = payments.map { it.toDomain() }
)

private fun CreditCardPurchaseDto.toDomain() = CreditCardPurchaseItem(
    id = id,
    categoryId = categoryId,
    categoryName = categoryName,
    merchant = merchant,
    description = description,
    totalAmount = totalAmount,
    totalInstallments = totalInstallments,
    paidInstallments = paidInstallments,
    monthlyInstallment = monthlyInstallment,
    tea = tea,
    remainingBalance = remainingBalance,
    purchaseDate = purchaseDate,
    status = status,
    notes = notes
)

private fun CreditCardPaymentDto.toDomain() = CreditCardPaymentItem(
    id = id,
    accountId = accountId,
    accountName = accountName,
    transactionId = transactionId,
    amount = amount,
    currency = currency,
    notes = notes,
    paidAt = paidAt
)

private fun CreditCardDto.toDomain() = CreditCardItem(
    id = id,
    issuerName = issuerName,
    name = name,
    lastFourDigits = lastFourDigits,
    currency = currency,
    creditLimit = creditLimit,
    usedAmount = usedAmount,
    availableCredit = availableCredit,
    utilizationPercentage = utilizationPercentage,
    estimatedMonthlyDue = estimatedMonthlyDue,
    closingDay = closingDay,
    paymentDueDay = paymentDueDay,
    nextClosingDate = nextClosingDate,
    nextPaymentDueDate = nextPaymentDueDate,
    tea = tea,
    colorHex = colorHex,
    status = status,
    createdAt = createdAt,
    purchases = purchases.map { it.toDomain() },
    payments = payments.map { it.toDomain() }
)

private fun SimulatedBudgetImpactDto.toDomain() = SimulatedBudgetImpact(
    budgetId = budgetId,
    budgetName = budgetName,
    categoryName = categoryName,
    currency = currency,
    budgetedAmount = budgetedAmount,
    currentSpent = currentSpent,
    projectedSpent = projectedSpent,
    currentPercentage = currentPercentage,
    projectedPercentage = projectedPercentage,
    projectedRemaining = projectedRemaining,
    projectedAlertLevel = projectedAlertLevel,
    wouldExceed = wouldExceed
)

private fun CardPurchaseSimulationDto.toDomain() = CardPurchaseSimulation(
    cardId = cardId,
    cardName = cardName,
    currency = currency,
    purchaseAmount = purchaseAmount,
    installments = installments,
    tea = tea,
    monthlyInstallment = monthlyInstallment,
    totalToPay = totalToPay,
    totalInterest = totalInterest,
    currentUsedAmount = currentUsedAmount,
    projectedUsedAmount = projectedUsedAmount,
    creditLimit = creditLimit,
    currentAvailableCredit = currentAvailableCredit,
    projectedAvailableCredit = projectedAvailableCredit,
    currentUtilizationPercentage = currentUtilizationPercentage,
    projectedUtilizationPercentage = projectedUtilizationPercentage,
    exceedsCreditLimit = exceedsCreditLimit,
    currentMonthlyCommitment = currentMonthlyCommitment,
    projectedMonthlyCommitment = projectedMonthlyCommitment,
    baseCurrency = baseCurrency,
    budgetImpacts = budgetImpacts.map { it.toDomain() },
    verdict = verdict,
    headline = headline,
    recommendation = recommendation
)

private fun CreditsOverviewDto.toDomain() = CreditsOverview(
    baseCurrency = baseCurrency,
    totalDebtInBaseCurrency = totalDebtInBaseCurrency,
    totalLoansDebt = totalLoansDebt,
    totalCardsDebt = totalCardsDebt,
    monthlyCommitment = monthlyCommitment,
    activeLoansCount = activeLoansCount,
    activeCardsCount = activeCardsCount,
    loans = loans.map { it.toDomain() },
    creditCards = creditCards.map { it.toDomain() }
)
