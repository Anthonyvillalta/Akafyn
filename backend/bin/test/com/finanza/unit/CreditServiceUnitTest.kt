package com.finanza.unit

import com.finanza.account.entity.AccountEntity
import com.finanza.account.entity.AccountStatus
import com.finanza.account.entity.AccountType
import com.finanza.account.repository.AccountRepository
import com.finanza.budget.dto.BudgetAlertLevel
import com.finanza.budget.dto.BudgetDto
import com.finanza.budget.entity.BudgetPeriodType
import com.finanza.budget.entity.BudgetStatus
import com.finanza.budget.service.BudgetService
import com.finanza.category.entity.CategoryEntity
import com.finanza.category.entity.FlowType
import com.finanza.category.repository.CategoryRepository
import com.finanza.category.service.CategoryService
import com.finanza.common.audit.AuditService
import com.finanza.common.exception.BusinessRuleException
import com.finanza.credit.dto.CreateCardPurchaseRequest
import com.finanza.credit.dto.CreateLoanRequest
import com.finanza.credit.dto.PayCreditCardRequest
import com.finanza.credit.dto.PayLoanRequest
import com.finanza.credit.dto.SimulateCardPurchaseRequest
import com.finanza.credit.entity.CardPurchaseStatus
import com.finanza.credit.entity.CreditCardEntity
import com.finanza.credit.entity.CreditCardPurchaseEntity
import com.finanza.credit.entity.CreditCardStatus
import com.finanza.credit.entity.LoanEntity
import com.finanza.credit.entity.LoanPaymentType
import com.finanza.credit.entity.LoanStatus
import com.finanza.credit.repository.CreditCardPaymentRepository
import com.finanza.credit.repository.CreditCardPurchaseRepository
import com.finanza.credit.repository.CreditCardRepository
import com.finanza.credit.repository.LoanPaymentRepository
import com.finanza.credit.repository.LoanRepository
import com.finanza.credit.service.CreditService
import com.finanza.currency.service.ExchangeRateService
import com.finanza.notification.service.NotificationService
import com.finanza.transaction.dto.CreateTransactionRequest
import com.finanza.transaction.dto.EntryKind
import com.finanza.transaction.service.TransactionService
import com.finanza.user.entity.UserEntity
import com.finanza.user.repository.UserRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.Optional

class CreditServiceUnitTest {

    private val loanRepo: LoanRepository = mockk()
    private val loanPayRepo: LoanPaymentRepository = mockk()
    private val cardRepo: CreditCardRepository = mockk()
    private val cardPurchaseRepo: CreditCardPurchaseRepository = mockk()
    private val cardPayRepo: CreditCardPaymentRepository = mockk()
    private val accountRepo: AccountRepository = mockk()
    private val categoryRepo: CategoryRepository = mockk()
    private val categoryService: CategoryService = mockk(relaxed = true)
    private val userRepo: UserRepository = mockk()
    private val exchangeRateService: ExchangeRateService = mockk()
    private val txService: TransactionService = mockk()
    private val budgetService: BudgetService = mockk()
    private val notifService: NotificationService = mockk(relaxed = true)
    private val auditService: AuditService = mockk(relaxed = true)

    private val service = CreditService(
        loanRepository = loanRepo,
        loanPaymentRepository = loanPayRepo,
        creditCardRepository = cardRepo,
        creditCardPurchaseRepository = cardPurchaseRepo,
        creditCardPaymentRepository = cardPayRepo,
        accountRepository = accountRepo,
        categoryRepository = categoryRepo,
        categoryService = categoryService,
        userRepository = userRepo,
        exchangeRateService = exchangeRateService,
        transactionService = txService,
        budgetService = budgetService,
        notificationService = notifService,
        auditService = auditService
    )

    private val user = UserEntity(
        id = 10L,
        fullName = "Anthony",
        email = "anthony@akafyn.pe",
        passwordHash = "hash",
        defaultCurrency = "PEN",
        timezone = "America/Lima"
    )

    private val debtCategory = CategoryEntity(
        id = 15L,
        name = "Deudas",
        flowType = FlowType.EXPENSE,
        isSystem = true,
        active = true
    )

    private val bcpAccount = AccountEntity(
        id = 1L,
        userId = 10L,
        name = "BCP Soles",
        accountType = AccountType.BANK,
        currency = "PEN",
        initialBalance = BigDecimal("3000.0000"),
        currentBalance = BigDecimal("3000.0000"),
        allowNegative = false,
        status = AccountStatus.ACTIVE
    )

    @Test
    fun `calculateMonthlyInstallment handles zero TEA and positive TEA accurately`() {
        val noInterest = service.calculateMonthlyInstallment(BigDecimal("1200"), 6, BigDecimal.ZERO)
        assertEquals(BigDecimal("200.0000"), noInterest)

        val withTea = service.calculateMonthlyInstallment(BigDecimal("1200"), 12, BigDecimal("24.00"))
        assertTrue(withTea > BigDecimal("110.0000") && withTea < BigDecimal("116.0000"))
    }

    @Test
    fun `registerCardPurchase consumes credit limit without creating cash-flow expense transaction`() {
        val cmr = CreditCardEntity(
            id = 50L,
            userId = 10L,
            issuerName = "CMR Falabella",
            name = "CMR Visa",
            currency = "PEN",
            creditLimit = BigDecimal("3000.0000"),
            usedAmount = BigDecimal("500.0000"),
            closingDay = 15,
            paymentDueDay = 5,
            status = CreditCardStatus.ACTIVE
        )

        every { cardRepo.findByIdAndUserId(50L, 10L) } returns cmr
        every { userRepo.findById(10L) } returns Optional.of(user)
        every { cardPurchaseRepo.save(any()) } answers { firstArg() }
        every { cardRepo.save(any()) } answers { firstArg() }
        every { accountRepo.findByUserIdOrderByStatusAscNameAsc(10L) } returns listOf(bcpAccount)
        every { categoryRepo.findAvailableForUser(10L, null, false) } returns listOf(debtCategory)
        every { cardPurchaseRepo.findByCardIdOrderByStatusAscPurchaseDateDescIdDesc(50L) } returns emptyList()
        every { cardPayRepo.findByCardIdOrderByPaidAtDesc(50L) } returns emptyList()

        val updated = service.registerCardPurchase(
            userId = 10L,
            cardId = 50L,
            request = CreateCardPurchaseRequest(
                merchant = "Saga Falabella",
                description = "Zapatillas",
                amount = BigDecimal("600.00"),
                installments = 6,
                tea = BigDecimal.ZERO
            )
        )

        assertEquals(BigDecimal("1100.0000"), updated.usedAmount)
        assertEquals(BigDecimal("1900.0000"), updated.availableCredit)
        // Confirmación de regla #2: la compra NO genera transacción de gasto todavía
        verify(exactly = 0) { txService.createIncomeOrExpense(any(), any(), any(), any()) }

        // Superar la línea disponible debe rechazarse
        assertThrows(BusinessRuleException::class.java) {
            service.registerCardPurchase(
                userId = 10L,
                cardId = 50L,
                request = CreateCardPurchaseRequest(
                    merchant = "Falabella",
                    description = "TV 75 pulgadas",
                    amount = BigDecimal("2500.00"),
                    installments = 12
                )
            )
        }
    }

    @Test
    fun `simulateCardPurchase projects budget overflow and returns AVOID verdict without mutating data`() {
        val cmr = CreditCardEntity(
            id = 51L,
            userId = 10L,
            issuerName = "CMR Falabella",
            name = "CMR Visa",
            currency = "PEN",
            creditLimit = BigDecimal("4000.0000"),
            usedAmount = BigDecimal("1000.0000"),
            closingDay = 15,
            paymentDueDay = 5,
            status = CreditCardStatus.ACTIVE
        )
        val generalBudget = BudgetDto(
            id = 1L,
            name = "Presupuesto mensual",
            categoryId = null,
            categoryName = null,
            periodType = BudgetPeriodType.MONTHLY,
            budgetedAmount = BigDecimal("1000.0000"),
            spentAmount = BigDecimal("850.0000"),
            remainingAmount = BigDecimal("150.0000"),
            percentageUsed = BigDecimal("85.00"),
            alertLevel = BudgetAlertLevel.WARNING_80,
            currency = "PEN",
            startDate = LocalDate.of(2026, 12, 1),
            endDate = LocalDate.of(2026, 12, 31),
            status = BudgetStatus.ACTIVE,
            createdAt = Instant.now()
        )

        every { cardRepo.findByIdAndUserId(51L, 10L) } returns cmr
        every { userRepo.findById(10L) } returns Optional.of(user)
        every { loanRepo.findByUserIdOrderByStatusAscNextPaymentDateAsc(10L) } returns emptyList()
        every { cardRepo.findByUserIdOrderByStatusAscNameAsc(10L) } returns listOf(cmr)
        every { accountRepo.findByUserIdOrderByStatusAscNameAsc(10L) } returns listOf(bcpAccount)
        every { categoryRepo.findAvailableForUser(10L, null, false) } returns listOf(debtCategory)
        every { categoryRepo.findAvailableForUser(10L, FlowType.EXPENSE, true) } returns listOf(debtCategory)
        every { cardPurchaseRepo.findByCardIdInOrderByStatusAscPurchaseDateDescIdDesc(listOf(51L)) } returns emptyList()
        every { cardPayRepo.findByCardIdInOrderByPaidAtDesc(listOf(51L)) } returns emptyList()
        every { budgetService.listActiveBudgets(10L) } returns listOf(generalBudget)

        val sim = service.simulateCardPurchase(
            userId = 10L,
            cardId = 51L,
            request = SimulateCardPurchaseRequest(
                amount = BigDecimal("1200.00"),
                installments = 4,
                tea = BigDecimal.ZERO
            )
        )

        assertEquals(BigDecimal("300.0000"), sim.monthlyInstallment)
        assertEquals("AVOID", sim.verdict)
        assertEquals(1, sim.budgetImpacts.size)
        assertTrue(sim.budgetImpacts.first().wouldExceed)
        assertEquals(BigDecimal("1150.0000"), sim.budgetImpacts.first().projectedSpent)
        // La deuda real de la tarjeta permanece intacta
        assertEquals(BigDecimal("1000.0000"), cmr.usedAmount)
        verify(exactly = 0) { cardRepo.save(any()) }
        verify(exactly = 0) { cardPurchaseRepo.save(any()) }
    }

    @Test
    fun `payCreditCard records EXPENSE transaction, reduces debt, and marks purchase paid off`() {
        val cmr = CreditCardEntity(
            id = 52L,
            userId = 10L,
            issuerName = "CMR Falabella",
            name = "CMR Visa",
            currency = "PEN",
            creditLimit = BigDecimal("3000.0000"),
            usedAmount = BigDecimal("600.0000"),
            closingDay = 15,
            paymentDueDay = 5,
            status = CreditCardStatus.ACTIVE
        )
        val activePurchase = CreditCardPurchaseEntity(
            id = 700L,
            cardId = 52L,
            userId = 10L,
            merchant = "Saga Falabella",
            description = "Audífonos",
            totalAmount = BigDecimal("600.0000"),
            totalInstallments = 1,
            paidInstallments = 0,
            monthlyInstallment = BigDecimal("600.0000"),
            remainingBalance = BigDecimal("600.0000"),
            purchaseDate = LocalDate.of(2026, 12, 1),
            status = CardPurchaseStatus.ACTIVE
        )
        val capturedTx = slot<CreateTransactionRequest>()

        every { cardRepo.findByIdAndUserId(52L, 10L) } returns cmr
        every { accountRepo.findByIdAndUserId(1L, 10L) } returns bcpAccount
        every { categoryRepo.findAvailableForUser(10L, FlowType.EXPENSE, true) } returns listOf(debtCategory)
        every { txService.createIncomeOrExpense(10L, capture(capturedTx), any(), any()) } returns mockk {
            every { id } returns 901L
        }
        every { cardPayRepo.save(any()) } answers { firstArg() }
        every { cardRepo.save(any()) } answers { firstArg() }
        every { cardPurchaseRepo.findByCardIdAndStatusOrderByPurchaseDateAscIdAsc(52L, CardPurchaseStatus.ACTIVE) } returns listOf(activePurchase)
        every { cardPurchaseRepo.save(any()) } answers { firstArg() }
        every { userRepo.findById(10L) } returns Optional.of(user)
        every { accountRepo.findByUserIdOrderByStatusAscNameAsc(10L) } returns listOf(bcpAccount)
        every { categoryRepo.findAvailableForUser(10L, null, false) } returns listOf(debtCategory)
        every { cardPurchaseRepo.findByCardIdOrderByStatusAscPurchaseDateDescIdDesc(52L) } returns listOf(activePurchase)
        every { cardPayRepo.findByCardIdOrderByPaidAtDesc(52L) } returns emptyList()

        val updated = service.payCreditCard(
            userId = 10L,
            cardId = 52L,
            request = PayCreditCardRequest(accountId = 1L, amount = BigDecimal("600.00"))
        )

        assertEquals(EntryKind.EXPENSE, capturedTx.captured.kind)
        assertEquals(15L, capturedTx.captured.categoryId)
        assertEquals(BigDecimal("0.0000"), updated.usedAmount)
        assertEquals(BigDecimal("3000.0000"), updated.availableCredit)
        assertEquals(CardPurchaseStatus.PAID_OFF, activePurchase.status)
    }

    @Test
    fun `payLoan marks final installment PAID_OFF and records EXPENSE transaction`() {
        val loan = LoanEntity(
            id = 80L,
            userId = 10L,
            lenderName = "Caja Piura",
            name = "Préstamo Caja Piura",
            currency = "PEN",
            principalAmount = BigDecimal("2400.0000"),
            totalInstallments = 12,
            paidInstallments = 11,
            monthlyInstallment = BigDecimal("220.0000"),
            paymentDay = 10,
            nextPaymentDate = LocalDate.of(2026, 12, 10),
            remainingBalance = BigDecimal("220.0000"),
            totalPaid = BigDecimal("2420.0000"),
            status = LoanStatus.ACTIVE
        )

        every { loanRepo.findByIdAndUserId(80L, 10L) } returns loan
        every { accountRepo.findByIdAndUserId(1L, 10L) } returns bcpAccount
        every { categoryRepo.findAvailableForUser(10L, FlowType.EXPENSE, true) } returns listOf(debtCategory)
        every { txService.createIncomeOrExpense(10L, any(), any(), any()) } returns mockk {
            every { id } returns 902L
        }
        every { loanPayRepo.save(any()) } answers { firstArg() }
        every { loanRepo.save(any()) } answers { firstArg() }
        every { accountRepo.findByUserIdOrderByStatusAscNameAsc(10L) } returns listOf(bcpAccount)
        every { loanPayRepo.findByLoanIdOrderByPaidAtDesc(80L) } returns emptyList()

        val updated = service.payLoan(
            userId = 10L,
            loanId = 80L,
            request = PayLoanRequest(accountId = 1L, paymentType = LoanPaymentType.INSTALLMENT)
        )

        assertEquals(LoanStatus.PAID_OFF, updated.status)
        assertEquals(12, updated.paidInstallments)
        assertEquals(BigDecimal("0.0000"), updated.remainingBalance)
    }

    @Test
    fun `createLoan stores full Peruvian bank details including TEA, auto-derived TEM, TCEA, desgravamen, and exact balance`() {
        every { userRepo.findById(10L) } returns Optional.of(user)
        every { accountRepo.findByUserIdOrderByStatusAscNameAsc(10L) } returns listOf(bcpAccount)
        every { loanRepo.save(any()) } answers {
            val e = firstArg<LoanEntity>()
            LoanEntity(
                id = 91L,
                userId = e.userId,
                lenderName = e.lenderName,
                name = e.name,
                productType = e.productType,
                contractNumber = e.contractNumber,
                disbursementDate = e.disbursementDate,
                currency = e.currency,
                principalAmount = e.principalAmount,
                financedAmount = e.financedAmount,
                insuranceAmount = e.insuranceAmount,
                totalInstallments = e.totalInstallments,
                paidInstallments = e.paidInstallments,
                monthlyInstallment = e.monthlyInstallment,
                tea = e.tea,
                tem = e.tem,
                tcea = e.tcea,
                paymentDay = e.paymentDay,
                nextPaymentDate = e.nextPaymentDate,
                remainingBalance = e.remainingBalance,
                totalPaid = e.totalPaid,
                colorHex = e.colorHex,
                notes = e.notes,
                status = e.status
            )
        }

        val created = service.createLoan(
            userId = 10L,
            request = CreateLoanRequest(
                lenderName = "Interbank",
                name = "Crédito Refinanciado Interbank",
                productType = "Crédito Refinanciado",
                contractNumber = "236053625053",
                disbursementDate = LocalDate.of(2026, 10, 6),
                currency = "PEN",
                principalAmount = BigDecimal("4251.25"),
                financedAmount = BigDecimal("5041.03"),
                insuranceAmount = BigDecimal("196.97"),
                totalInstallments = 30,
                paidInstallments = 1,
                monthlyInstallment = BigDecimal("300.04"),
                remainingBalanceOverride = BigDecimal("8700.84"),
                tea = BigDecimal("59.73"),
                tem = null, // Debe autocalcular ~3.98% desde TEA 59.73%
                tcea = BigDecimal("64.71"),
                paymentDay = 5,
                nextPaymentDate = LocalDate.of(2026, 12, 5)
            )
        )

        assertEquals("Crédito Refinanciado", created.productType)
        assertEquals("236053625053", created.contractNumber)
        assertEquals(LocalDate.of(2026, 10, 6), created.disbursementDate)
        assertEquals(LocalDate.of(2026, 12, 5), created.nextPaymentDate)
        assertEquals(BigDecimal("4251.2500"), created.principalAmount)
        assertEquals(BigDecimal("5041.0300"), created.financedAmount)
        assertEquals(BigDecimal("196.9700"), created.insuranceAmount)
        assertEquals(BigDecimal("8700.8400"), created.remainingBalance)
        assertEquals(BigDecimal("59.7300"), created.tea)
        assertEquals(BigDecimal("64.7100"), created.tcea)
        assertTrue(created.tem != null && created.tem!!.setScale(2, java.math.RoundingMode.HALF_UP) == BigDecimal("3.98"))
        assertEquals(29, created.remainingInstallments)
    }
}
