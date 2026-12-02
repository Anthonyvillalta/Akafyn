package com.finanza.domain.usecase.financial

import com.finanza.core.common.AppResult
import com.finanza.core.common.ValidationUtils
import com.finanza.domain.model.CardPurchaseSimulation
import com.finanza.domain.model.CreditCardItem
import com.finanza.domain.model.CreditsOverview
import com.finanza.domain.model.LoanItem
import com.finanza.domain.repository.CreditRepository
import java.math.BigDecimal
import javax.inject.Inject

class ManageCreditsUseCase @Inject constructor(
    private val creditRepository: CreditRepository
) {
    suspend fun getOverview(): AppResult<CreditsOverview> = creditRepository.getOverview()

    suspend fun createLoan(
        lenderName: String,
        name: String,
        productType: String? = null,
        contractNumber: String? = null,
        disbursementDate: String? = null,
        currency: String,
        rawPrincipal: String,
        rawFinancedAmount: String? = null,
        rawInsuranceAmount: String? = null,
        rawTotalInstallments: String,
        rawPaidInstallments: String,
        rawMonthlyInstallment: String?,
        rawRemainingBalanceOverride: String? = null,
        rawTea: String?,
        rawTem: String? = null,
        rawTcea: String? = null,
        rawPaymentDay: String,
        nextPaymentDate: String? = null,
        colorHex: String,
        notes: String?
    ): AppResult<LoanItem> = saveLoanInternal(
        loanId = null,
        lenderName = lenderName,
        name = name,
        productType = productType,
        contractNumber = contractNumber,
        disbursementDate = disbursementDate,
        currency = currency,
        rawPrincipal = rawPrincipal,
        rawFinancedAmount = rawFinancedAmount,
        rawInsuranceAmount = rawInsuranceAmount,
        rawTotalInstallments = rawTotalInstallments,
        rawPaidInstallments = rawPaidInstallments,
        rawMonthlyInstallment = rawMonthlyInstallment,
        rawRemainingBalanceOverride = rawRemainingBalanceOverride,
        rawTea = rawTea,
        rawTem = rawTem,
        rawTcea = rawTcea,
        rawPaymentDay = rawPaymentDay,
        nextPaymentDate = nextPaymentDate,
        colorHex = colorHex,
        notes = notes
    )

    suspend fun updateLoan(
        loanId: Long,
        lenderName: String,
        name: String,
        productType: String? = null,
        contractNumber: String? = null,
        disbursementDate: String? = null,
        currency: String,
        rawPrincipal: String,
        rawFinancedAmount: String? = null,
        rawInsuranceAmount: String? = null,
        rawTotalInstallments: String,
        rawPaidInstallments: String,
        rawMonthlyInstallment: String?,
        rawRemainingBalanceOverride: String? = null,
        rawTea: String?,
        rawTem: String? = null,
        rawTcea: String? = null,
        rawPaymentDay: String,
        nextPaymentDate: String? = null,
        colorHex: String,
        notes: String?
    ): AppResult<LoanItem> = saveLoanInternal(
        loanId = loanId,
        lenderName = lenderName,
        name = name,
        productType = productType,
        contractNumber = contractNumber,
        disbursementDate = disbursementDate,
        currency = currency,
        rawPrincipal = rawPrincipal,
        rawFinancedAmount = rawFinancedAmount,
        rawInsuranceAmount = rawInsuranceAmount,
        rawTotalInstallments = rawTotalInstallments,
        rawPaidInstallments = rawPaidInstallments,
        rawMonthlyInstallment = rawMonthlyInstallment,
        rawRemainingBalanceOverride = rawRemainingBalanceOverride,
        rawTea = rawTea,
        rawTem = rawTem,
        rawTcea = rawTcea,
        rawPaymentDay = rawPaymentDay,
        nextPaymentDate = nextPaymentDate,
        colorHex = colorHex,
        notes = notes
    )

    private suspend fun saveLoanInternal(
        loanId: Long?,
        lenderName: String,
        name: String,
        productType: String?,
        contractNumber: String?,
        disbursementDate: String?,
        currency: String,
        rawPrincipal: String,
        rawFinancedAmount: String?,
        rawInsuranceAmount: String?,
        rawTotalInstallments: String,
        rawPaidInstallments: String,
        rawMonthlyInstallment: String?,
        rawRemainingBalanceOverride: String?,
        rawTea: String?,
        rawTem: String?,
        rawTcea: String?,
        rawPaymentDay: String,
        nextPaymentDate: String?,
        colorHex: String,
        notes: String?
    ): AppResult<LoanItem> {
        if (lenderName.trim().length < 2) return AppResult.Error("Indica la entidad financiera (ej. Interbank, Mibanco, Caja Piura)")
        if (name.trim().length < 2) return AppResult.Error("Ingresa un nombre para identificar el préstamo")
        val principal = ValidationUtils.parsePositiveAmount(rawPrincipal)
            ?: return AppResult.Error("Ingresa un monto desembolsado válido mayor a cero")
        val financed = rawFinancedAmount?.trim()?.takeIf { it.isNotBlank() }?.let {
            ValidationUtils.parsePositiveAmount(it) ?: return AppResult.Error("El monto financiado debe ser mayor a cero")
        }
        val insurance = rawInsuranceAmount?.trim()?.takeIf { it.isNotBlank() }?.let {
            val parsed = it.replace(",", ".").toBigDecimalOrNull()
            if (parsed == null || parsed < BigDecimal.ZERO) return AppResult.Error("El seguro desgravamen es inválido")
            parsed
        }
        val totalInst = rawTotalInstallments.trim().toIntOrNull()
            ?.takeIf { it in 1..360 }
            ?: return AppResult.Error("Ingresa un número de cuotas entre 1 y 360")
        val paidInst = rawPaidInstallments.trim().ifBlank { "0" }.toIntOrNull()
            ?.takeIf { it in 0..totalInst }
            ?: return AppResult.Error("Las cuotas pagadas deben estar entre 0 y $totalInst")
        val monthlyInst = rawMonthlyInstallment?.trim()?.takeIf { it.isNotBlank() }?.let {
            ValidationUtils.parsePositiveAmount(it) ?: return AppResult.Error("La cuota mensual debe ser mayor a cero")
        }
        val remainingOverride = rawRemainingBalanceOverride?.trim()?.takeIf { it.isNotBlank() }?.let {
            val parsed = it.replace(",", ".").toBigDecimalOrNull()
            if (parsed == null || parsed < BigDecimal.ZERO) return AppResult.Error("El saldo pendiente es inválido")
            parsed
        }
        val tea = rawTea?.trim()?.takeIf { it.isNotBlank() }?.let {
            val parsed = it.replace(",", ".").toBigDecimalOrNull()
            if (parsed == null || parsed < BigDecimal.ZERO || parsed > BigDecimal("300")) {
                return AppResult.Error("Ingresa una TEA válida (0% a 300%)")
            }
            parsed
        }
        val tem = rawTem?.trim()?.takeIf { it.isNotBlank() }?.let {
            val parsed = it.replace(",", ".").toBigDecimalOrNull()
            if (parsed == null || parsed < BigDecimal.ZERO || parsed > BigDecimal("100")) {
                return AppResult.Error("Ingresa una TEM válida (0% a 100%)")
            }
            parsed
        }
        val tcea = rawTcea?.trim()?.takeIf { it.isNotBlank() }?.let {
            val parsed = it.replace(",", ".").toBigDecimalOrNull()
            if (parsed == null || parsed < BigDecimal.ZERO || parsed > BigDecimal("400")) {
                return AppResult.Error("Ingresa una TCEA válida (0% a 400%)")
            }
            parsed
        }
        val parsedNextDate = nextPaymentDate?.trim()?.takeIf { it.isNotBlank() }?.let {
            runCatching { java.time.LocalDate.parse(it) }.getOrNull()
                ?: return AppResult.Error("Fecha de próximo vencimiento inválida")
        }
        val parsedDisbDate = disbursementDate?.trim()?.takeIf { it.isNotBlank() }?.let {
            runCatching { java.time.LocalDate.parse(it) }.getOrNull()
                ?: return AppResult.Error("Fecha de desembolso inválida")
        }
        val day = parsedNextDate?.dayOfMonth
            ?: rawPaymentDay.trim().toIntOrNull()?.takeIf { it in 1..31 }
            ?: return AppResult.Error("El día de pago debe estar entre 1 y 31")

        return if (loanId == null) {
            creditRepository.createLoan(
                lenderName = lenderName.trim(),
                name = name.trim(),
                productType = productType?.trim()?.ifBlank { null },
                contractNumber = contractNumber?.trim()?.ifBlank { null },
                disbursementDate = parsedDisbDate?.toString(),
                currency = currency.trim().uppercase(),
                principalAmount = principal,
                financedAmount = financed,
                insuranceAmount = insurance,
                totalInstallments = totalInst,
                paidInstallments = paidInst,
                monthlyInstallment = monthlyInst,
                remainingBalanceOverride = remainingOverride,
                tea = tea,
                tem = tem,
                tcea = tcea,
                paymentDay = day,
                nextPaymentDate = parsedNextDate?.toString(),
                colorHex = colorHex,
                notes = notes?.trim()?.ifBlank { null }
            )
        } else {
            creditRepository.updateLoan(
                loanId = loanId,
                lenderName = lenderName.trim(),
                name = name.trim(),
                productType = productType?.trim()?.ifBlank { null },
                contractNumber = contractNumber?.trim()?.ifBlank { null },
                disbursementDate = parsedDisbDate?.toString(),
                currency = currency.trim().uppercase(),
                principalAmount = principal,
                financedAmount = financed,
                insuranceAmount = insurance,
                totalInstallments = totalInst,
                paidInstallments = paidInst,
                monthlyInstallment = monthlyInst,
                remainingBalanceOverride = remainingOverride,
                tea = tea,
                tem = tem,
                tcea = tcea,
                paymentDay = day,
                nextPaymentDate = parsedNextDate?.toString(),
                colorHex = colorHex,
                notes = notes?.trim()?.ifBlank { null }
            )
        }
    }

    suspend fun payLoan(
        loanId: Long,
        accountId: Long?,
        rawAmount: String?,
        paymentType: String,
        paymentMethodId: Short?,
        notes: String?
    ): AppResult<LoanItem> {
        if (accountId == null) return AppResult.Error("Selecciona la cuenta desde donde pagarás")
        val parsedAmount = rawAmount?.trim()?.takeIf { it.isNotBlank() }?.let {
            ValidationUtils.parsePositiveAmount(it) ?: return AppResult.Error("Ingresa un monto válido mayor a cero")
        }
        return creditRepository.payLoan(
            loanId = loanId,
            accountId = accountId,
            amount = parsedAmount,
            paymentType = paymentType,
            paymentMethodId = paymentMethodId,
            notes = notes?.trim()?.ifBlank { null }
        )
    }

    suspend fun deleteLoan(loanId: Long): AppResult<Unit> = creditRepository.deleteLoan(loanId)

    suspend fun createCreditCard(
        issuerName: String,
        name: String,
        lastFourDigits: String?,
        currency: String,
        rawCreditLimit: String,
        rawInitialUsed: String,
        rawClosingDay: String,
        rawPaymentDueDay: String,
        rawTea: String?,
        colorHex: String
    ): AppResult<CreditCardItem> {
        if (issuerName.trim().length < 2) return AppResult.Error("Indica el emisor (ej. CMR Falabella, Ripley, BCP)")
        if (name.trim().length < 2) return AppResult.Error("Ingresa un alias para la tarjeta")
        val digits = lastFourDigits?.trim()?.takeIf { it.isNotBlank() }
        if (digits != null && (digits.length != 4 || !digits.all { it.isDigit() })) {
            return AppResult.Error("Los últimos 4 dígitos deben ser 4 números")
        }
        val limit = ValidationUtils.parsePositiveAmount(rawCreditLimit)
            ?: return AppResult.Error("Ingresa una línea de crédito mayor a cero")
        val initialUsed = rawInitialUsed.trim().ifBlank { "0" }.replace(",", ".").toBigDecimalOrNull()
            ?: return AppResult.Error("Deuda inicial inválida")
        if (initialUsed < BigDecimal.ZERO) return AppResult.Error("La deuda inicial no puede ser negativa")
        if (initialUsed > limit) return AppResult.Error("La deuda inicial no puede superar la línea de crédito")
        val closingDay = rawClosingDay.trim().toIntOrNull()?.takeIf { it in 1..31 }
            ?: return AppResult.Error("El día de cierre debe estar entre 1 y 31")
        val paymentDueDay = rawPaymentDueDay.trim().toIntOrNull()?.takeIf { it in 1..31 }
            ?: return AppResult.Error("El día límite de pago debe estar entre 1 y 31")
        val tea = rawTea?.trim()?.takeIf { it.isNotBlank() }?.let {
            val parsed = it.replace(",", ".").toBigDecimalOrNull()
            if (parsed == null || parsed < BigDecimal.ZERO || parsed > BigDecimal("300")) {
                return AppResult.Error("Ingresa una TEA válida (0% a 300%)")
            }
            parsed
        }

        return creditRepository.createCreditCard(
            issuerName = issuerName.trim(),
            name = name.trim(),
            lastFourDigits = digits,
            currency = currency.trim().uppercase(),
            creditLimit = limit,
            initialUsedAmount = initialUsed,
            closingDay = closingDay,
            paymentDueDay = paymentDueDay,
            tea = tea,
            colorHex = colorHex
        )
    }

    suspend fun registerCardPurchase(
        cardId: Long,
        categoryId: Long?,
        merchant: String,
        description: String,
        rawAmount: String,
        installments: Int,
        rawTea: String?,
        notes: String?
    ): AppResult<CreditCardItem> {
        if (merchant.trim().length < 2) return AppResult.Error("Indica el comercio (ej. Saga Falabella, Plaza Vea)")
        if (description.trim().length < 2) return AppResult.Error("Describe brevemente la compra")
        val amount = ValidationUtils.parsePositiveAmount(rawAmount)
            ?: return AppResult.Error("Ingresa un monto válido mayor a cero")
        if (installments !in 1..48) return AppResult.Error("Las cuotas deben estar entre 1 y 48")
        val tea = rawTea?.trim()?.takeIf { it.isNotBlank() }?.let {
            val parsed = it.replace(",", ".").toBigDecimalOrNull()
            if (parsed == null || parsed < BigDecimal.ZERO || parsed > BigDecimal("300")) {
                return AppResult.Error("TEA inválida")
            }
            parsed
        }

        return creditRepository.registerCardPurchase(
            cardId = cardId,
            categoryId = categoryId,
            merchant = merchant.trim(),
            description = description.trim(),
            amount = amount,
            installments = installments,
            tea = tea,
            purchaseDate = null,
            notes = notes?.trim()?.ifBlank { null }
        )
    }

    suspend fun simulateCardPurchase(
        cardId: Long,
        rawAmount: String,
        installments: Int,
        rawTea: String?,
        categoryId: Long?
    ): AppResult<CardPurchaseSimulation> {
        val amount = ValidationUtils.parsePositiveAmount(rawAmount)
            ?: return AppResult.Error("Ingresa un monto válido para simular")
        if (installments !in 1..48) return AppResult.Error("Las cuotas deben estar entre 1 y 48")
        val tea = rawTea?.trim()?.takeIf { it.isNotBlank() }?.let {
            val parsed = it.replace(",", ".").toBigDecimalOrNull()
            if (parsed == null || parsed < BigDecimal.ZERO || parsed > BigDecimal("300")) {
                return AppResult.Error("TEA inválida")
            }
            parsed
        }
        return creditRepository.simulateCardPurchase(
            cardId = cardId,
            amount = amount,
            installments = installments,
            tea = tea,
            categoryId = categoryId
        )
    }

    suspend fun payCreditCard(
        cardId: Long,
        accountId: Long?,
        rawAmount: String,
        paymentMethodId: Short?,
        notes: String?
    ): AppResult<CreditCardItem> {
        if (accountId == null) return AppResult.Error("Selecciona la cuenta desde donde pagarás")
        val amount = ValidationUtils.parsePositiveAmount(rawAmount)
            ?: return AppResult.Error("Ingresa un monto válido mayor a cero")
        return creditRepository.payCreditCard(
            cardId = cardId,
            accountId = accountId,
            amount = amount,
            paymentMethodId = paymentMethodId,
            notes = notes?.trim()?.ifBlank { null }
        )
    }

    suspend fun deleteCreditCard(cardId: Long): AppResult<Unit> = creditRepository.deleteCreditCard(cardId)
}
