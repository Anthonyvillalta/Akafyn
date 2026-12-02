package com.finanza.credit.service

import com.finanza.account.entity.AccountStatus
import com.finanza.account.repository.AccountRepository
import com.finanza.budget.dto.BudgetAlertLevel
import com.finanza.budget.service.BudgetService
import com.finanza.category.entity.FlowType
import com.finanza.category.repository.CategoryRepository
import com.finanza.category.service.CategoryService
import com.finanza.common.audit.AuditService
import com.finanza.common.exception.BusinessRuleException
import com.finanza.common.exception.ResourceNotFoundException
import com.finanza.common.util.MoneyUtils
import com.finanza.credit.dto.CardPurchaseSimulationDto
import com.finanza.credit.dto.CreateCardPurchaseRequest
import com.finanza.credit.dto.CreateCreditCardRequest
import com.finanza.credit.dto.CreateLoanRequest
import com.finanza.credit.dto.CreditCardDto
import com.finanza.credit.dto.CreditCardPaymentDto
import com.finanza.credit.dto.CreditCardPurchaseDto
import com.finanza.credit.dto.CreditsOverviewDto
import com.finanza.credit.dto.LoanDto
import com.finanza.credit.dto.LoanPaymentDto
import com.finanza.credit.dto.PayCreditCardRequest
import com.finanza.credit.dto.PayLoanRequest
import com.finanza.credit.dto.SimulateCardPurchaseRequest
import com.finanza.credit.dto.SimulatedBudgetImpactDto
import com.finanza.credit.entity.CardPurchaseStatus
import com.finanza.credit.entity.CreditCardEntity
import com.finanza.credit.entity.CreditCardPaymentEntity
import com.finanza.credit.entity.CreditCardPurchaseEntity
import com.finanza.credit.entity.CreditCardStatus
import com.finanza.credit.entity.LoanEntity
import com.finanza.credit.entity.LoanPaymentEntity
import com.finanza.credit.entity.LoanPaymentType
import com.finanza.credit.entity.LoanStatus
import com.finanza.credit.repository.CreditCardPaymentRepository
import com.finanza.credit.repository.CreditCardPurchaseRepository
import com.finanza.credit.repository.CreditCardRepository
import com.finanza.credit.repository.LoanPaymentRepository
import com.finanza.credit.repository.LoanRepository
import com.finanza.currency.service.ExchangeRateService
import com.finanza.notification.entity.NotificationType
import com.finanza.notification.service.NotificationService
import com.finanza.transaction.dto.CreateTransactionRequest
import com.finanza.transaction.dto.EntryKind
import com.finanza.transaction.service.TransactionService
import com.finanza.user.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.pow

@Service
class CreditService(
    private val loanRepository: LoanRepository,
    private val loanPaymentRepository: LoanPaymentRepository,
    private val creditCardRepository: CreditCardRepository,
    private val creditCardPurchaseRepository: CreditCardPurchaseRepository,
    private val creditCardPaymentRepository: CreditCardPaymentRepository,
    private val accountRepository: AccountRepository,
    private val categoryRepository: CategoryRepository,
    private val categoryService: CategoryService,
    private val userRepository: UserRepository,
    private val exchangeRateService: ExchangeRateService,
    private val transactionService: TransactionService,
    private val budgetService: BudgetService,
    private val notificationService: NotificationService,
    private val auditService: AuditService
) {

    @Transactional(readOnly = true)
    fun getOverview(userId: Long): CreditsOverviewDto {
        val baseCurrency = resolveBaseCurrency(userId)
        val loans = listLoans(userId)
        val cards = listCreditCards(userId)

        var totalLoansDebt = MoneyUtils.ZERO
        var totalCardsDebt = MoneyUtils.ZERO
        var monthlyCommitment = MoneyUtils.ZERO

        for (loan in loans.filter { it.status == LoanStatus.ACTIVE }) {
            totalLoansDebt = totalLoansDebt.add(convertSafe(loan.remainingBalance, loan.currency, baseCurrency))
            val dueThisMonth = loan.monthlyInstallment.min(loan.remainingBalance)
            monthlyCommitment = monthlyCommitment.add(convertSafe(dueThisMonth, loan.currency, baseCurrency))
        }

        for (card in cards.filter { it.status == CreditCardStatus.ACTIVE }) {
            totalCardsDebt = totalCardsDebt.add(convertSafe(card.usedAmount, card.currency, baseCurrency))
            monthlyCommitment = monthlyCommitment.add(convertSafe(card.estimatedMonthlyDue, card.currency, baseCurrency))
        }

        return CreditsOverviewDto(
            baseCurrency = baseCurrency,
            totalDebtInBaseCurrency = MoneyUtils.normalizeMoney(totalLoansDebt.add(totalCardsDebt)),
            totalLoansDebt = MoneyUtils.normalizeMoney(totalLoansDebt),
            totalCardsDebt = MoneyUtils.normalizeMoney(totalCardsDebt),
            monthlyCommitment = MoneyUtils.normalizeMoney(monthlyCommitment),
            activeLoansCount = loans.count { it.status == LoanStatus.ACTIVE },
            activeCardsCount = cards.count { it.status == CreditCardStatus.ACTIVE },
            loans = loans,
            creditCards = cards
        )
    }

    // =========================================================================
    // PRÉSTAMOS
    // =========================================================================

    @Transactional(readOnly = true)
    fun listLoans(userId: Long): List<LoanDto> {
        val loans = loanRepository.findByUserIdOrderByStatusAscNextPaymentDateAsc(userId)
        if (loans.isEmpty()) return emptyList()
        val accountsById = accountRepository.findByUserIdOrderByStatusAscNameAsc(userId).associateBy { it.id }
        val paymentsByLoan = loanPaymentRepository
            .findByLoanIdInOrderByPaidAtDesc(loans.mapNotNull { it.id })
            .groupBy { it.loanId }
        return loans.map { loan ->
            loan.toDto(paymentsByLoan[loan.id].orEmpty(), accountsById)
        }
    }

    @Transactional
    fun createLoan(userId: Long, request: CreateLoanRequest): LoanDto {
        val currency = MoneyUtils.normalizeCurrency(request.currency)
        val principal = MoneyUtils.requirePositive(request.principalAmount, "principalAmount")
        if (request.paidInstallments > request.totalInstallments) {
            throw BusinessRuleException("Las cuotas pagadas no pueden superar el total de cuotas")
        }

        val financed = request.financedAmount?.let { MoneyUtils.requirePositive(it, "financedAmount") }
        val insurance = request.insuranceAmount?.let {
            val normalized = MoneyUtils.normalizeMoney(it)
            if (normalized < BigDecimal.ZERO) throw BusinessRuleException("El seguro desgravamen no puede ser negativo")
            normalized
        }

        val effectiveTea = request.tea?.setScale(4, RoundingMode.HALF_UP)
        val effectiveTem = request.tem?.setScale(4, RoundingMode.HALF_UP)
            ?: effectiveTea?.takeIf { it > BigDecimal.ZERO }?.let { deriveTemFromTea(it) }
        val effectiveTcea = request.tcea?.setScale(4, RoundingMode.HALF_UP)

        val baseForQuota = financed ?: principal
        val monthlyInstallment = request.monthlyInstallment?.let { MoneyUtils.requirePositive(it, "monthlyInstallment") }
            ?: calculateMonthlyInstallment(baseForQuota, request.totalInstallments, effectiveTea)

        val remainingInstallments = (request.totalInstallments - request.paidInstallments).coerceAtLeast(0)
        val computedRemaining = MoneyUtils.normalizeMoney(
            monthlyInstallment.multiply(BigDecimal(remainingInstallments))
        )
        val remainingBalance = request.remainingBalanceOverride?.let { MoneyUtils.normalizeMoney(it) }
            ?: computedRemaining
        val alreadyPaidAmount = MoneyUtils.normalizeMoney(
            monthlyInstallment.multiply(BigDecimal(request.paidInstallments))
        )
        val status = if (remainingInstallments == 0 || remainingBalance <= BigDecimal.ZERO) {
            LoanStatus.PAID_OFF
        } else {
            LoanStatus.ACTIVE
        }
        val zone = resolveUserZone(userId)
        val today = LocalDate.now(zone)
        val nextDate = request.nextPaymentDate ?: resolveNextMonthlyDate(today, request.paymentDay)
        val effectivePaymentDay = request.nextPaymentDate?.dayOfMonth ?: request.paymentDay
        val now = Instant.now()

        val saved = loanRepository.save(
            LoanEntity(
                userId = userId,
                lenderName = request.lenderName.trim(),
                name = request.name.trim(),
                productType = request.productType?.trim()?.ifBlank { null },
                contractNumber = request.contractNumber?.trim()?.ifBlank { null },
                disbursementDate = request.disbursementDate,
                currency = currency,
                principalAmount = principal,
                financedAmount = financed,
                insuranceAmount = insurance,
                totalInstallments = request.totalInstallments,
                paidInstallments = request.paidInstallments,
                monthlyInstallment = monthlyInstallment,
                tea = effectiveTea,
                tem = effectiveTem,
                tcea = effectiveTcea,
                paymentDay = effectivePaymentDay,
                nextPaymentDate = nextDate,
                remainingBalance = remainingBalance,
                totalPaid = alreadyPaidAmount,
                colorHex = request.colorHex.uppercase(),
                notes = request.notes?.trim()?.ifBlank { null },
                status = status,
                createdAt = now,
                updatedAt = now
            )
        )

        auditService.record(
            userId = userId,
            entityName = "LOAN",
            entityId = requireNotNull(saved.id),
            action = "LOAN_CREATED",
            newValues = mapOf(
                "lender" to saved.lenderName,
                "name" to saved.name,
                "productType" to (saved.productType ?: ""),
                "contractNumber" to (saved.contractNumber ?: ""),
                "principal" to saved.principalAmount.toPlainString(),
                "installments" to saved.totalInstallments.toString()
            )
        )

        val accountsById = accountRepository.findByUserIdOrderByStatusAscNameAsc(userId).associateBy { it.id }
        return saved.toDto(emptyList(), accountsById)
    }

    @Transactional
    fun updateLoan(userId: Long, loanId: Long, request: CreateLoanRequest): LoanDto {
        val loan = loanRepository.findByIdAndUserId(loanId, userId)
            ?: throw ResourceNotFoundException("Préstamo no encontrado")
        val currency = MoneyUtils.normalizeCurrency(request.currency)
        val principal = MoneyUtils.requirePositive(request.principalAmount, "principalAmount")
        if (request.paidInstallments > request.totalInstallments) {
            throw BusinessRuleException("Las cuotas pagadas no pueden superar el total de cuotas")
        }

        val financed = request.financedAmount?.let { MoneyUtils.requirePositive(it, "financedAmount") }
        val insurance = request.insuranceAmount?.let {
            val normalized = MoneyUtils.normalizeMoney(it)
            if (normalized < BigDecimal.ZERO) throw BusinessRuleException("El seguro desgravamen no puede ser negativo")
            normalized
        }
        val effectiveTea = request.tea?.setScale(4, RoundingMode.HALF_UP)
        val effectiveTem = request.tem?.setScale(4, RoundingMode.HALF_UP)
            ?: effectiveTea?.takeIf { it > BigDecimal.ZERO }?.let { deriveTemFromTea(it) }
        val effectiveTcea = request.tcea?.setScale(4, RoundingMode.HALF_UP)

        val baseForQuota = financed ?: principal
        val monthlyInstallment = request.monthlyInstallment?.let { MoneyUtils.requirePositive(it, "monthlyInstallment") }
            ?: calculateMonthlyInstallment(baseForQuota, request.totalInstallments, effectiveTea)

        val remainingInstallments = (request.totalInstallments - request.paidInstallments).coerceAtLeast(0)
        val remainingBalance = request.remainingBalanceOverride?.let { MoneyUtils.normalizeMoney(it) }
            ?: MoneyUtils.normalizeMoney(monthlyInstallment.multiply(BigDecimal(remainingInstallments)))

        loan.lenderName = request.lenderName.trim()
        loan.name = request.name.trim()
        loan.productType = request.productType?.trim()?.ifBlank { null }
        loan.contractNumber = request.contractNumber?.trim()?.ifBlank { null }
        loan.disbursementDate = request.disbursementDate
        loan.currency = currency
        loan.principalAmount = principal
        loan.financedAmount = financed
        loan.insuranceAmount = insurance
        loan.totalInstallments = request.totalInstallments
        loan.paidInstallments = request.paidInstallments
        loan.monthlyInstallment = monthlyInstallment
        loan.tea = effectiveTea
        loan.tem = effectiveTem
        loan.tcea = effectiveTcea
        loan.nextPaymentDate = request.nextPaymentDate ?: loan.nextPaymentDate
        loan.paymentDay = request.nextPaymentDate?.dayOfMonth ?: request.paymentDay
        loan.remainingBalance = remainingBalance
        loan.colorHex = request.colorHex.uppercase()
        loan.notes = request.notes?.trim()?.ifBlank { null }
        loan.status = if (remainingInstallments == 0 || remainingBalance <= BigDecimal.ZERO) LoanStatus.PAID_OFF else LoanStatus.ACTIVE
        loan.updatedAt = Instant.now()
        loanRepository.save(loan)

        auditService.record(
            userId = userId,
            entityName = "LOAN",
            entityId = loanId,
            action = "LOAN_UPDATED",
            newValues = mapOf("name" to loan.name, "remainingBalance" to loan.remainingBalance.toPlainString())
        )

        val accountsById = accountRepository.findByUserIdOrderByStatusAscNameAsc(userId).associateBy { it.id }
        val payments = loanPaymentRepository.findByLoanIdOrderByPaidAtDesc(loanId)
        return loan.toDto(payments, accountsById)
    }

    @Transactional
    fun payLoan(userId: Long, loanId: Long, request: PayLoanRequest): LoanDto {
        val loan = loanRepository.findByIdAndUserId(loanId, userId)
            ?: throw ResourceNotFoundException("Préstamo no encontrado")
        if (loan.status == LoanStatus.PAID_OFF || loan.remainingBalance <= BigDecimal.ZERO) {
            throw BusinessRuleException("Este préstamo ya se encuentra pagado por completo")
        }

        val account = accountRepository.findByIdAndUserId(request.accountId, userId)
            ?: throw ResourceNotFoundException("Cuenta de pago no encontrada")
        if (account.status != AccountStatus.ACTIVE) {
            throw BusinessRuleException("La cuenta '${account.name}' está desactivada")
        }

        val defaultPayAmount = when (request.paymentType) {
            LoanPaymentType.FULL_PAYOFF -> loan.remainingBalance
            else -> loan.monthlyInstallment.min(loan.remainingBalance)
        }
        val payAmount = request.amount?.let { MoneyUtils.requirePositive(it, "amount") } ?: defaultPayAmount

        // Convertir a la moneda de la cuenta si difiere de la moneda del préstamo
        val accountDebitAmount = if (account.currency == loan.currency) {
            payAmount
        } else {
            convertSafe(payAmount, loan.currency, account.currency)
        }

        val nextInstallmentNumber = if (request.paymentType == LoanPaymentType.INSTALLMENT) {
            (loan.paidInstallments + 1).coerceAtMost(loan.totalInstallments)
        } else {
            null
        }

        val txDesc = when (request.paymentType) {
            LoanPaymentType.INSTALLMENT -> "Cuota $nextInstallmentNumber/${loan.totalInstallments} - ${loan.name}"
            LoanPaymentType.EXTRA_AMORTIZATION -> "Amortización extra - ${loan.name}"
            LoanPaymentType.FULL_PAYOFF -> "Liquidación total - ${loan.name}"
        }
        val debtCategoryId = resolveDebtExpenseCategoryId(userId)

        val createdTx = transactionService.createIncomeOrExpense(
            userId = userId,
            request = CreateTransactionRequest(
                kind = EntryKind.EXPENSE,
                accountId = requireNotNull(account.id),
                categoryId = debtCategoryId,
                paymentMethodId = request.paymentMethodId,
                amount = accountDebitAmount,
                description = txDesc,
                sourceOrMerchant = loan.lenderName,
                notes = request.notes?.trim()?.ifBlank { null } ?: "Pago de préstamo ${loan.lenderName}",
                transactionDate = Instant.now()
            ),
            ipAddress = null,
            userAgent = "AKAFYN-LOAN-PAYMENT"
        )

        val now = Instant.now()
        loanPaymentRepository.save(
            LoanPaymentEntity(
                loanId = requireNotNull(loan.id),
                userId = userId,
                accountId = requireNotNull(account.id),
                transactionId = createdTx.id,
                installmentNumber = nextInstallmentNumber,
                paymentType = request.paymentType,
                amount = payAmount,
                currency = loan.currency,
                notes = request.notes?.trim()?.ifBlank { null },
                paidAt = now
            )
        )

        loan.remainingBalance = MoneyUtils.normalizeMoney(loan.remainingBalance.subtract(payAmount).max(BigDecimal.ZERO))
        loan.totalPaid = MoneyUtils.normalizeMoney(loan.totalPaid.add(payAmount))

        when (request.paymentType) {
            LoanPaymentType.INSTALLMENT -> {
                loan.paidInstallments = (loan.paidInstallments + 1).coerceAtMost(loan.totalInstallments)
                loan.nextPaymentDate = advanceOneMonth(loan.nextPaymentDate, loan.paymentDay)
            }
            LoanPaymentType.FULL_PAYOFF -> {
                loan.remainingBalance = MoneyUtils.ZERO
                loan.paidInstallments = loan.totalInstallments
            }
            LoanPaymentType.EXTRA_AMORTIZATION -> {
                if (loan.remainingBalance <= BigDecimal.ZERO) {
                    loan.paidInstallments = loan.totalInstallments
                }
            }
        }

        if (loan.remainingBalance <= BigDecimal.ZERO || loan.paidInstallments >= loan.totalInstallments) {
            loan.remainingBalance = MoneyUtils.ZERO
            loan.paidInstallments = loan.totalInstallments
            loan.status = LoanStatus.PAID_OFF
        }
        loan.updatedAt = now
        loanRepository.save(loan)

        notificationService.dispatch(
            userId = userId,
            type = NotificationType.RECURRING_EXECUTED,
            title = if (loan.status == LoanStatus.PAID_OFF) "¡Préstamo liquidado: ${loan.name}!" else "Pago registrado: ${loan.name}",
            body = "Se pagó ${loan.currency} ${payAmount.setScale(2, RoundingMode.HALF_UP)} desde ${account.name}. " +
                "Saldo pendiente: ${loan.currency} ${loan.remainingBalance.setScale(2, RoundingMode.HALF_UP)}.",
            referenceEntity = "TRANSACTION",
            referenceId = createdTx.id
        )

        val accountsById = accountRepository.findByUserIdOrderByStatusAscNameAsc(userId).associateBy { it.id }
        val payments = loanPaymentRepository.findByLoanIdOrderByPaidAtDesc(requireNotNull(loan.id))
        return loan.toDto(payments, accountsById)
    }

    @Transactional
    fun deleteLoan(userId: Long, loanId: Long) {
        val loan = loanRepository.findByIdAndUserId(loanId, userId)
            ?: throw ResourceNotFoundException("Préstamo no encontrado")
        loanRepository.delete(loan)
        auditService.record(
            userId = userId,
            entityName = "LOAN",
            entityId = loanId,
            action = "LOAN_DELETED",
            oldValues = mapOf("name" to loan.name, "lender" to loan.lenderName)
        )
    }

    // =========================================================================
    // TARJETAS DE CRÉDITO + COMPRAS EN CUOTAS + SIMULADOR PRESUPUESTARIO
    // =========================================================================

    @Transactional(readOnly = true)
    fun listCreditCards(userId: Long): List<CreditCardDto> {
        val cards = creditCardRepository.findByUserIdOrderByStatusAscNameAsc(userId)
        if (cards.isEmpty()) return emptyList()

        val zone = resolveUserZone(userId)
        val today = LocalDate.now(zone)
        val cardIds = cards.mapNotNull { it.id }
        val accountsById = accountRepository.findByUserIdOrderByStatusAscNameAsc(userId).associateBy { it.id }
        val categoriesById = categoryRepository.findAvailableForUser(userId, null, onlyActive = false).associateBy { it.id }
        val purchasesByCard = creditCardPurchaseRepository
            .findByCardIdInOrderByStatusAscPurchaseDateDescIdDesc(cardIds)
            .groupBy { it.cardId }
        val paymentsByCard = creditCardPaymentRepository
            .findByCardIdInOrderByPaidAtDesc(cardIds)
            .groupBy { it.cardId }

        return cards.map { card ->
            card.toDto(
                today = today,
                purchases = purchasesByCard[card.id].orEmpty(),
                payments = paymentsByCard[card.id].orEmpty(),
                categoriesById = categoriesById,
                accountsById = accountsById
            )
        }
    }

    @Transactional
    fun createCreditCard(userId: Long, request: CreateCreditCardRequest): CreditCardDto {
        val currency = MoneyUtils.normalizeCurrency(request.currency)
        val limit = MoneyUtils.requirePositive(request.creditLimit, "creditLimit")
        val initialUsed = MoneyUtils.normalizeMoney(request.initialUsedAmount)
        if (initialUsed < BigDecimal.ZERO) {
            throw BusinessRuleException("La deuda inicial no puede ser negativa")
        }
        if (initialUsed > limit) {
            throw BusinessRuleException("La deuda inicial no puede superar la línea de crédito")
        }

        val now = Instant.now()
        val saved = creditCardRepository.save(
            CreditCardEntity(
                userId = userId,
                issuerName = request.issuerName.trim(),
                name = request.name.trim(),
                lastFourDigits = request.lastFourDigits?.trim()?.takeIf { it.length == 4 },
                currency = currency,
                creditLimit = limit,
                usedAmount = initialUsed,
                closingDay = request.closingDay,
                paymentDueDay = request.paymentDueDay,
                tea = request.tea?.setScale(4, RoundingMode.HALF_UP),
                colorHex = request.colorHex.uppercase(),
                status = CreditCardStatus.ACTIVE,
                createdAt = now,
                updatedAt = now
            )
        )

        auditService.record(
            userId = userId,
            entityName = "CREDIT_CARD",
            entityId = requireNotNull(saved.id),
            action = "CREDIT_CARD_CREATED",
            newValues = mapOf("issuer" to saved.issuerName, "name" to saved.name, "limit" to saved.creditLimit.toPlainString())
        )

        val today = LocalDate.now(resolveUserZone(userId))
        return saved.toDto(today, emptyList(), emptyList(), emptyMap(), emptyMap())
    }

    /**
     * Registra una compra con tarjeta de crédito (1 cuota o en cuotas).
     * Regla contable acordada: consume línea disponible de la tarjeta SIN crear gasto en flujo de caja aún;
     * el gasto real impactará cuentas/presupuestos al pagar la tarjeta.
     */
    @Transactional
    fun registerCardPurchase(userId: Long, cardId: Long, request: CreateCardPurchaseRequest): CreditCardDto {
        val card = creditCardRepository.findByIdAndUserId(cardId, userId)
            ?: throw ResourceNotFoundException("Tarjeta de crédito no encontrada")
        if (card.status != CreditCardStatus.ACTIVE) {
            throw BusinessRuleException("La tarjeta '${card.name}' está inactiva")
        }
        if (request.categoryId != null) {
            categoryService.requireAccessibleForFlow(userId, request.categoryId, FlowType.EXPENSE)
        }

        val amount = MoneyUtils.requirePositive(request.amount, "amount")
        val available = card.creditLimit.subtract(card.usedAmount).max(BigDecimal.ZERO)
        if (amount > available) {
            throw BusinessRuleException(
                "La compra (${card.currency} ${amount.setScale(2, RoundingMode.HALF_UP)}) supera tu línea disponible " +
                    "(${card.currency} ${available.setScale(2, RoundingMode.HALF_UP)}) en ${card.name}"
            )
        }

        val effectiveTea = request.tea?.setScale(4, RoundingMode.HALF_UP)
        val monthlyInstallment = calculateMonthlyInstallment(amount, request.installments, effectiveTea)
        val totalPayable = MoneyUtils.normalizeMoney(monthlyInstallment.multiply(BigDecimal(request.installments)))
        val purchaseDate = request.purchaseDate ?: LocalDate.now(resolveUserZone(userId))
        val now = Instant.now()

        creditCardPurchaseRepository.save(
            CreditCardPurchaseEntity(
                cardId = requireNotNull(card.id),
                userId = userId,
                categoryId = request.categoryId,
                merchant = request.merchant.trim(),
                description = request.description.trim(),
                totalAmount = amount,
                totalInstallments = request.installments,
                paidInstallments = 0,
                monthlyInstallment = monthlyInstallment,
                tea = effectiveTea,
                remainingBalance = totalPayable,
                purchaseDate = purchaseDate,
                status = CardPurchaseStatus.ACTIVE,
                notes = request.notes?.trim()?.ifBlank { null },
                createdAt = now
            )
        )

        card.usedAmount = MoneyUtils.normalizeMoney(card.usedAmount.add(amount))
        card.updatedAt = now
        creditCardRepository.save(card)

        return getCreditCardDetail(userId, requireNotNull(card.id))
    }

    /**
     * Simula una compra con tarjeta ANTES de comprar (solo lectura, cero efectos en BD):
     * calcula cuota mensual, intereses por TEA, utilización de línea de la tarjeta,
     * compromiso mensual total e impacto proyectado en los presupuestos activos del mes.
     */
    @Transactional(readOnly = true)
    fun simulateCardPurchase(
        userId: Long,
        cardId: Long,
        request: SimulateCardPurchaseRequest
    ): CardPurchaseSimulationDto {
        val card = creditCardRepository.findByIdAndUserId(cardId, userId)
            ?: throw ResourceNotFoundException("Tarjeta de crédito no encontrada")

        val purchaseAmount = MoneyUtils.requirePositive(request.amount, "amount")
        val installments = request.installments.coerceIn(1, 48)
        val effectiveTea = (request.tea ?: BigDecimal.ZERO).setScale(4, RoundingMode.HALF_UP)

        val monthlyInstallment = calculateMonthlyInstallment(purchaseAmount, installments, effectiveTea)
        val totalToPay = MoneyUtils.normalizeMoney(monthlyInstallment.multiply(BigDecimal(installments)))
        val totalInterest = MoneyUtils.normalizeMoney(totalToPay.subtract(purchaseAmount).max(BigDecimal.ZERO))

        val currentUsed = card.usedAmount
        val projectedUsed = MoneyUtils.normalizeMoney(currentUsed.add(purchaseAmount))
        val currentAvailable = MoneyUtils.normalizeMoney(card.creditLimit.subtract(currentUsed).max(BigDecimal.ZERO))
        val projectedAvailable = MoneyUtils.normalizeMoney(card.creditLimit.subtract(projectedUsed))
        val exceedsLimit = projectedUsed > card.creditLimit

        val currentUtilPct = percentOf(currentUsed, card.creditLimit)
        val projectedUtilPct = percentOf(projectedUsed, card.creditLimit)

        val baseCurrency = resolveBaseCurrency(userId)
        val overview = getOverview(userId)
        val currentCommitment = overview.monthlyCommitment
        val installmentInBase = convertSafe(monthlyInstallment, card.currency, baseCurrency)
        val projectedCommitment = MoneyUtils.normalizeMoney(currentCommitment.add(installmentInBase))

        // Impacto real en presupuestos activos (generales, categoría seleccionada y categoría "Deudas")
        val debtCatId = runCatching { resolveDebtExpenseCategoryId(userId) }.getOrNull()
        val activeBudgets = budgetService.listActiveBudgets(userId)
        val relevantBudgets = activeBudgets.filter { budget ->
            budget.categoryId == null ||
                (request.categoryId != null && budget.categoryId == request.categoryId) ||
                (debtCatId != null && budget.categoryId == debtCatId)
        }

        val budgetImpacts = relevantBudgets.map { budget ->
            val installmentInBudgetCurrency = convertSafe(monthlyInstallment, card.currency, budget.currency)
            val projectedSpent = MoneyUtils.normalizeMoney(budget.spentAmount.add(installmentInBudgetCurrency))
            val projectedPct = percentOf(projectedSpent, budget.budgetedAmount)
            val projectedRemaining = MoneyUtils.normalizeMoney(budget.budgetedAmount.subtract(projectedSpent))
            val projectedAlert = resolveBudgetAlertLevel(projectedPct)
            SimulatedBudgetImpactDto(
                budgetId = budget.id,
                budgetName = budget.name,
                categoryName = budget.categoryName,
                currency = budget.currency,
                budgetedAmount = budget.budgetedAmount,
                currentSpent = budget.spentAmount,
                projectedSpent = projectedSpent,
                currentPercentage = budget.percentageUsed,
                projectedPercentage = projectedPct,
                projectedRemaining = projectedRemaining,
                projectedAlertLevel = projectedAlert,
                wouldExceed = projectedSpent > budget.budgetedAmount
            )
        }

        val anyBudgetExceeded = budgetImpacts.any { it.wouldExceed }
        val anyBudgetWarning80 = budgetImpacts.any { it.projectedAlertLevel == BudgetAlertLevel.WARNING_80 || it.projectedAlertLevel == BudgetAlertLevel.LIMIT_100 }
        val highUtilization = projectedUtilPct >= BigDecimal("75.00")

        val (verdict, headline, recommendation) = when {
            exceedsLimit -> Triple(
                "AVOID",
                "Supera tu línea disponible",
                "Esta compra excede el límite de ${card.name} por ${card.currency} ${projectedUsed.subtract(card.creditLimit).setScale(2, RoundingMode.HALF_UP)}. Reduce el monto o abona primero a la tarjeta."
            )
            anyBudgetExceeded -> {
                val firstExceeded = budgetImpacts.first { it.wouldExceed }
                val over = firstExceeded.projectedSpent.subtract(firstExceeded.budgetedAmount).setScale(2, RoundingMode.HALF_UP)
                Triple(
                    "AVOID",
                    "Superaría tu presupuesto",
                    "La cuota mensual (${card.currency} ${monthlyInstallment.setScale(2, RoundingMode.HALF_UP)}) haría que '${firstExceeded.budgetName}' supere su límite por ${firstExceeded.currency} $over. Prueba dividirla en más cuotas o esperar al próximo mes."
                )
            }
            highUtilization || anyBudgetWarning80 -> Triple(
                "CAUTION",
                "Compra con precaución",
                if (highUtilization) {
                    "Tu tarjeta llegaría al ${projectedUtilPct.setScale(0, RoundingMode.HALF_UP)}% de uso. Mantenerla debajo del 70% protege tu liquidez y score crediticio."
                } else {
                    "Al pagar esta cuota, al menos uno de tus presupuestos superará el 80% de uso mensual. Evalúa si es prioritaria."
                }
            )
            else -> Triple(
                "RECOMMENDED",
                "Compra manejable",
                if (totalInterest > BigDecimal.ZERO) {
                    "Encaja en tu línea (${projectedUtilPct.setScale(0, RoundingMode.HALF_UP)}% de uso) y presupuestos. Considera que pagarás ${card.currency} ${totalInterest.setScale(2, RoundingMode.HALF_UP)} en intereses."
                } else {
                    "Encaja cómodamente en tu línea (${projectedUtilPct.setScale(0, RoundingMode.HALF_UP)}% de uso) y mantiene tus presupuestos saludables."
                }
            )
        }

        return CardPurchaseSimulationDto(
            cardId = requireNotNull(card.id),
            cardName = card.name,
            currency = card.currency,
            purchaseAmount = purchaseAmount,
            installments = installments,
            tea = effectiveTea,
            monthlyInstallment = monthlyInstallment,
            totalToPay = totalToPay,
            totalInterest = totalInterest,
            currentUsedAmount = currentUsed,
            projectedUsedAmount = projectedUsed,
            creditLimit = card.creditLimit,
            currentAvailableCredit = currentAvailable,
            projectedAvailableCredit = projectedAvailable,
            currentUtilizationPercentage = currentUtilPct,
            projectedUtilizationPercentage = projectedUtilPct,
            exceedsCreditLimit = exceedsLimit,
            currentMonthlyCommitment = currentCommitment,
            projectedMonthlyCommitment = projectedCommitment,
            baseCurrency = baseCurrency,
            budgetImpacts = budgetImpacts,
            verdict = verdict,
            headline = headline,
            recommendation = recommendation
        )
    }

    /**
     * Paga la tarjeta desde una cuenta bancaria/billetera:
     * - Registra el gasto real (`EXPENSE` en categoría "Deudas") descontando saldo y evaluando presupuestos.
     * - Libera inmediatamente la línea disponible de la tarjeta.
     * - Aplica el abono FIFO sobre las compras activas para actualizar cuotas pagadas y saldos.
     */
    @Transactional
    fun payCreditCard(userId: Long, cardId: Long, request: PayCreditCardRequest): CreditCardDto {
        val card = creditCardRepository.findByIdAndUserId(cardId, userId)
            ?: throw ResourceNotFoundException("Tarjeta de crédito no encontrada")
        if (card.usedAmount <= BigDecimal.ZERO) {
            throw BusinessRuleException("Esta tarjeta no tiene deuda pendiente por pagar")
        }

        val account = accountRepository.findByIdAndUserId(request.accountId, userId)
            ?: throw ResourceNotFoundException("Cuenta de pago no encontrada")
        if (account.status != AccountStatus.ACTIVE) {
            throw BusinessRuleException("La cuenta '${account.name}' está desactivada")
        }

        val payAmount = MoneyUtils.requirePositive(request.amount, "amount")
        if (payAmount > card.usedAmount) {
            throw BusinessRuleException(
                "El pago (${card.currency} ${payAmount.setScale(2, RoundingMode.HALF_UP)}) supera la deuda actual " +
                    "(${card.currency} ${card.usedAmount.setScale(2, RoundingMode.HALF_UP)})"
            )
        }

        val accountDebitAmount = if (account.currency == card.currency) {
            payAmount
        } else {
            convertSafe(payAmount, card.currency, account.currency)
        }

        val debtCategoryId = resolveDebtExpenseCategoryId(userId)
        val createdTx = transactionService.createIncomeOrExpense(
            userId = userId,
            request = CreateTransactionRequest(
                kind = EntryKind.EXPENSE,
                accountId = requireNotNull(account.id),
                categoryId = debtCategoryId,
                paymentMethodId = request.paymentMethodId,
                amount = accountDebitAmount,
                description = "Pago tarjeta ${card.name}",
                sourceOrMerchant = card.issuerName,
                notes = request.notes?.trim()?.ifBlank { null } ?: "Pago de tarjeta ${card.issuerName}",
                transactionDate = Instant.now()
            ),
            ipAddress = null,
            userAgent = "AKAFYN-CARD-PAYMENT"
        )

        val now = Instant.now()
        creditCardPaymentRepository.save(
            CreditCardPaymentEntity(
                cardId = requireNotNull(card.id),
                userId = userId,
                accountId = requireNotNull(account.id),
                transactionId = createdTx.id,
                amount = payAmount,
                currency = card.currency,
                notes = request.notes?.trim()?.ifBlank { null },
                paidAt = now
            )
        )

        card.usedAmount = MoneyUtils.normalizeMoney(card.usedAmount.subtract(payAmount).max(BigDecimal.ZERO))
        card.updatedAt = now
        creditCardRepository.save(card)

        // Aplicar pago FIFO sobre compras activas para reflejar avance de cuotas
        val cardPaidOff = card.usedAmount <= BigDecimal.ZERO
        var remainingPayment = payAmount
        val activePurchases = creditCardPurchaseRepository
            .findByCardIdAndStatusOrderByPurchaseDateAscIdAsc(requireNotNull(card.id), CardPurchaseStatus.ACTIVE)
        for (purchase in activePurchases) {
            if (cardPaidOff) {
                purchase.remainingBalance = MoneyUtils.ZERO
                purchase.paidInstallments = purchase.totalInstallments
                purchase.status = CardPurchaseStatus.PAID_OFF
                creditCardPurchaseRepository.save(purchase)
                continue
            }
            if (remainingPayment <= BigDecimal.ZERO) break
            val applied = remainingPayment.min(purchase.remainingBalance)
            purchase.remainingBalance = MoneyUtils.normalizeMoney(
                purchase.remainingBalance.subtract(applied).max(BigDecimal.ZERO)
            )
            if (purchase.remainingBalance <= BigDecimal.ZERO) {
                purchase.paidInstallments = purchase.totalInstallments
                purchase.status = CardPurchaseStatus.PAID_OFF
            } else if (applied >= purchase.monthlyInstallment) {
                val coveredSlots = applied.divide(purchase.monthlyInstallment, 0, RoundingMode.FLOOR).toInt().coerceAtLeast(1)
                purchase.paidInstallments = (purchase.paidInstallments + coveredSlots).coerceAtMost(purchase.totalInstallments - 1)
            }
            creditCardPurchaseRepository.save(purchase)
            remainingPayment = remainingPayment.subtract(applied)
        }

        notificationService.dispatch(
            userId = userId,
            type = NotificationType.RECURRING_EXECUTED,
            title = "Pago de tarjeta: ${card.name}",
            body = "Se pagó ${card.currency} ${payAmount.setScale(2, RoundingMode.HALF_UP)} desde ${account.name}. " +
                "Línea disponible: ${card.currency} ${card.creditLimit.subtract(card.usedAmount).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)}.",
            referenceEntity = "TRANSACTION",
            referenceId = createdTx.id
        )

        return getCreditCardDetail(userId, requireNotNull(card.id))
    }

    @Transactional
    fun deleteCreditCard(userId: Long, cardId: Long) {
        val card = creditCardRepository.findByIdAndUserId(cardId, userId)
            ?: throw ResourceNotFoundException("Tarjeta de crédito no encontrada")
        creditCardRepository.delete(card)
        auditService.record(
            userId = userId,
            entityName = "CREDIT_CARD",
            entityId = cardId,
            action = "CREDIT_CARD_DELETED",
            oldValues = mapOf("issuer" to card.issuerName, "name" to card.name)
        )
    }

    // =========================================================================
    // HELPERS FINANCIEROS
    // =========================================================================

    fun deriveTemFromTea(tea: BigDecimal): BigDecimal {
        if (tea <= BigDecimal.ZERO) return BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP)
        val temDouble = ((1.0 + tea.toDouble() / 100.0).pow(1.0 / 12.0) - 1.0) * 100.0
        return BigDecimal.valueOf(temDouble).setScale(4, RoundingMode.HALF_UP)
    }

    fun calculateMonthlyInstallment(
        principal: BigDecimal,
        installments: Int,
        tea: BigDecimal?
    ): BigDecimal {
        if (installments <= 1) return MoneyUtils.normalizeMoney(principal)
        if (tea == null || tea <= BigDecimal.ZERO) {
            return principal.divide(BigDecimal(installments), MoneyUtils.MONEY_SCALE, RoundingMode.HALF_UP)
        }
        val annualRate = tea.toDouble() / 100.0
        val monthlyRate = (1.0 + annualRate).pow(1.0 / 12.0) - 1.0
        if (monthlyRate <= 0.0) {
            return principal.divide(BigDecimal(installments), MoneyUtils.MONEY_SCALE, RoundingMode.HALF_UP)
        }
        val factor = monthlyRate / (1.0 - (1.0 + monthlyRate).pow(-installments.toDouble()))
        return MoneyUtils.normalizeMoney(BigDecimal.valueOf(principal.toDouble() * factor))
    }

    private fun getCreditCardDetail(userId: Long, cardId: Long): CreditCardDto {
        val card = creditCardRepository.findByIdAndUserId(cardId, userId)
            ?: throw ResourceNotFoundException("Tarjeta de crédito no encontrada")
        val today = LocalDate.now(resolveUserZone(userId))
        val accountsById = accountRepository.findByUserIdOrderByStatusAscNameAsc(userId).associateBy { it.id }
        val categoriesById = categoryRepository.findAvailableForUser(userId, null, onlyActive = false).associateBy { it.id }
        val purchases = creditCardPurchaseRepository.findByCardIdOrderByStatusAscPurchaseDateDescIdDesc(cardId)
        val payments = creditCardPaymentRepository.findByCardIdOrderByPaidAtDesc(cardId)
        return card.toDto(today, purchases, payments, categoriesById, accountsById)
    }

    private fun resolveDebtExpenseCategoryId(userId: Long): Long {
        val expenseCategories = categoryRepository.findAvailableForUser(userId, FlowType.EXPENSE, onlyActive = true)
        val debt = expenseCategories.firstOrNull { it.name.equals("Deudas", ignoreCase = true) }
            ?: expenseCategories.firstOrNull { it.name.contains("deuda", ignoreCase = true) || it.name.contains("crédito", ignoreCase = true) }
            ?: expenseCategories.firstOrNull()
            ?: throw BusinessRuleException("No existe una categoría de gasto disponible para registrar el pago")
        return requireNotNull(debt.id)
    }

    private fun resolveBaseCurrency(userId: Long): String =
        userRepository.findById(userId).map { it.defaultCurrency }.orElse("PEN")

    private fun resolveUserZone(userId: Long): ZoneId =
        userRepository.findById(userId)
            .map { runCatching { ZoneId.of(it.timezone) }.getOrDefault(ZoneId.of("America/Lima")) }
            .orElse(ZoneId.of("America/Lima"))

    private fun convertSafe(amount: BigDecimal, from: String, to: String): BigDecimal {
        if (from.equals(to, ignoreCase = true)) return MoneyUtils.normalizeMoney(amount)
        val rate = exchangeRateService.resolveRate(from, to)
        return MoneyUtils.convert(amount, rate)
    }

    private fun resolveNextMonthlyDate(today: LocalDate, targetDay: Int): LocalDate {
        val thisYm = YearMonth.from(today)
        val candidate = thisYm.atDay(targetDay.coerceIn(1, thisYm.lengthOfMonth()))
        return if (!candidate.isBefore(today)) {
            candidate
        } else {
            val nextYm = thisYm.plusMonths(1)
            nextYm.atDay(targetDay.coerceIn(1, nextYm.lengthOfMonth()))
        }
    }

    private fun advanceOneMonth(current: LocalDate, targetDay: Int): LocalDate {
        val nextYm = YearMonth.from(current).plusMonths(1)
        return nextYm.atDay(targetDay.coerceIn(1, nextYm.lengthOfMonth()))
    }

    private fun percentOf(part: BigDecimal, total: BigDecimal): BigDecimal {
        if (total <= BigDecimal.ZERO) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        return part.multiply(BigDecimal(100)).divide(total, 2, RoundingMode.HALF_UP)
    }

    private fun resolveBudgetAlertLevel(percentage: BigDecimal): BudgetAlertLevel = when {
        percentage > BigDecimal("100") -> BudgetAlertLevel.EXCEEDED
        percentage >= BigDecimal("100") -> BudgetAlertLevel.LIMIT_100
        percentage >= BigDecimal("80") -> BudgetAlertLevel.WARNING_80
        percentage >= BigDecimal("50") -> BudgetAlertLevel.WARNING_50
        else -> BudgetAlertLevel.NONE
    }

    private fun LoanEntity.toDto(
        payments: List<LoanPaymentEntity>,
        accountsById: Map<Long?, com.finanza.account.entity.AccountEntity>
    ): LoanDto {
        val remainingCount = (totalInstallments - paidInstallments).coerceAtLeast(0)
        val progressPct = if (totalInstallments > 0) {
            BigDecimal(paidInstallments * 100).divide(BigDecimal(totalInstallments), 2, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        }
        return LoanDto(
            id = requireNotNull(id),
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
            remainingInstallments = remainingCount,
            monthlyInstallment = monthlyInstallment,
            tea = tea,
            tem = tem,
            tcea = tcea,
            paymentDay = paymentDay,
            nextPaymentDate = nextPaymentDate,
            remainingBalance = remainingBalance,
            totalPaid = totalPaid,
            progressPercentage = progressPct,
            colorHex = colorHex,
            notes = notes,
            status = status,
            createdAt = createdAt,
            payments = payments.map { p ->
                LoanPaymentDto(
                    id = requireNotNull(p.id),
                    accountId = p.accountId,
                    accountName = accountsById[p.accountId]?.name ?: "Cuenta",
                    transactionId = p.transactionId,
                    installmentNumber = p.installmentNumber,
                    paymentType = p.paymentType,
                    amount = p.amount,
                    currency = p.currency,
                    notes = p.notes,
                    paidAt = p.paidAt
                )
            }
        )
    }

    private fun CreditCardEntity.toDto(
        today: LocalDate,
        purchases: List<CreditCardPurchaseEntity>,
        payments: List<CreditCardPaymentEntity>,
        categoriesById: Map<Long?, com.finanza.category.entity.CategoryEntity>,
        accountsById: Map<Long?, com.finanza.account.entity.AccountEntity>
    ): CreditCardDto {
        val available = MoneyUtils.normalizeMoney(creditLimit.subtract(usedAmount).max(BigDecimal.ZERO))
        val utilPct = percentOf(usedAmount, creditLimit)
        val activePurchases = purchases.filter { it.status == CardPurchaseStatus.ACTIVE }
        val activeInstallmentsSum = activePurchases.fold(BigDecimal.ZERO) { acc, p ->
            acc.add(p.monthlyInstallment.min(p.remainingBalance))
        }
        // Si la tarjeta tiene deuda inicial sin compras desglosadas, refleja deuda actual como monto a pagar
        val estimatedMonthlyDue = MoneyUtils.normalizeMoney(
            if (activePurchases.isNotEmpty()) {
                activeInstallmentsSum.min(usedAmount)
            } else {
                usedAmount
            }
        )
        return CreditCardDto(
            id = requireNotNull(id),
            issuerName = issuerName,
            name = name,
            lastFourDigits = lastFourDigits,
            currency = currency,
            creditLimit = creditLimit,
            usedAmount = usedAmount,
            availableCredit = available,
            utilizationPercentage = utilPct,
            estimatedMonthlyDue = estimatedMonthlyDue,
            closingDay = closingDay,
            paymentDueDay = paymentDueDay,
            nextClosingDate = resolveNextMonthlyDate(today, closingDay),
            nextPaymentDueDate = resolveNextMonthlyDate(today, paymentDueDay),
            tea = tea,
            colorHex = colorHex,
            status = status,
            createdAt = createdAt,
            purchases = purchases.map { p ->
                CreditCardPurchaseDto(
                    id = requireNotNull(p.id),
                    categoryId = p.categoryId,
                    categoryName = p.categoryId?.let { categoriesById[it]?.name },
                    merchant = p.merchant,
                    description = p.description,
                    totalAmount = p.totalAmount,
                    totalInstallments = p.totalInstallments,
                    paidInstallments = p.paidInstallments,
                    monthlyInstallment = p.monthlyInstallment,
                    tea = p.tea,
                    remainingBalance = p.remainingBalance,
                    purchaseDate = p.purchaseDate,
                    status = p.status,
                    notes = p.notes
                )
            },
            payments = payments.map { pay ->
                CreditCardPaymentDto(
                    id = requireNotNull(pay.id),
                    accountId = pay.accountId,
                    accountName = accountsById[pay.accountId]?.name ?: "Cuenta",
                    transactionId = pay.transactionId,
                    amount = pay.amount,
                    currency = pay.currency,
                    notes = pay.notes,
                    paidAt = pay.paidAt
                )
            }
        )
    }
}
