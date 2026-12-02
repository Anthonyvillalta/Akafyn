package com.finanza.presentation.credits

import com.finanza.core.common.AppResult
import com.finanza.core.common.FinancialEventsBus
import com.finanza.core.common.UiState
import com.finanza.domain.model.Account
import com.finanza.domain.model.AccountsSummary
import com.finanza.domain.model.CardPurchaseSimulation
import com.finanza.domain.model.Category
import com.finanza.domain.model.CreditCardItem
import com.finanza.domain.model.CreditsOverview
import com.finanza.domain.model.LoanItem
import com.finanza.domain.model.PaymentMethod
import com.finanza.domain.model.SimulatedBudgetImpact
import com.finanza.domain.repository.AccountRepository
import com.finanza.domain.repository.CategoryRepository
import com.finanza.domain.repository.CreditRepository
import com.finanza.domain.usecase.financial.ManageAccountsUseCase
import com.finanza.domain.usecase.financial.ManageCategoriesAndCatalogsUseCase
import com.finanza.domain.usecase.financial.ManageCreditsUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class CreditsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val bcp = Account(1L, "BCP Soles", "BANK", "BCP", "PEN", BigDecimal("2500"), BigDecimal("2500"), false, "#002A8D", "bank", "ACTIVE")
    private val comprasCat = Category(8L, "Compras", "EXPENSE", "shopping_bag", "#FB923C", true, true)
    private val loan = LoanItem(
        id = 10L,
        lenderName = "Interbank",
        name = "Préstamo Interbank",
        currency = "PEN",
        principalAmount = BigDecimal("5000.00"),
        totalInstallments = 12,
        paidInstallments = 4,
        remainingInstallments = 8,
        monthlyInstallment = BigDecimal("470.00"),
        tea = BigDecimal("22.00"),
        paymentDay = 10,
        nextPaymentDate = "2026-12-10",
        remainingBalance = BigDecimal("3760.00"),
        totalPaid = BigDecimal("1880.00"),
        progressPercentage = BigDecimal("33.33"),
        colorHex = "#009C4A",
        notes = null,
        status = "ACTIVE",
        createdAt = "2026-08-01T10:00:00Z"
    )
    private val cmr = CreditCardItem(
        id = 20L,
        issuerName = "CMR Falabella",
        name = "CMR Visa",
        lastFourDigits = "4821",
        currency = "PEN",
        creditLimit = BigDecimal("4000.00"),
        usedAmount = BigDecimal("1000.00"),
        availableCredit = BigDecimal("3000.00"),
        utilizationPercentage = BigDecimal("25.00"),
        estimatedMonthlyDue = BigDecimal("250.00"),
        closingDay = 15,
        paymentDueDay = 5,
        nextClosingDate = "2026-12-15",
        nextPaymentDueDate = "2026-12-05",
        tea = BigDecimal("45.00"),
        colorHex = "#059669",
        status = "ACTIVE",
        createdAt = "2026-01-01T10:00:00Z"
    )
    private val overview = CreditsOverview(
        baseCurrency = "PEN",
        totalDebtInBaseCurrency = BigDecimal("4760.00"),
        totalLoansDebt = BigDecimal("3760.00"),
        totalCardsDebt = BigDecimal("1000.00"),
        monthlyCommitment = BigDecimal("720.00"),
        activeLoansCount = 1,
        activeCardsCount = 1,
        loans = listOf(loan),
        creditCards = listOf(cmr)
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loadAll loads loans and cards and simulator evaluates budget impact without saving`() = runTest {
        val creditRepo = mockk<CreditRepository>()
        val accRepo = mockk<AccountRepository>()
        val catRepo = mockk<CategoryRepository>()

        coEvery { creditRepo.getOverview() } returns AppResult.Success(overview)
        coEvery { accRepo.listAccounts(false) } returns AppResult.Success(AccountsSummary("PEN", BigDecimal("2500"), listOf(bcp)))
        coEvery { catRepo.listCategories("EXPENSE", false) } returns AppResult.Success(listOf(comprasCat))
        coEvery { catRepo.getPaymentMethods() } returns AppResult.Success(listOf(PaymentMethod(1, "BANK_TRANSFER", "Transferencia")))

        val simDto = CardPurchaseSimulation(
            cardId = 20L,
            cardName = "CMR Visa",
            currency = "PEN",
            purchaseAmount = BigDecimal("1200.00"),
            installments = 6,
            tea = BigDecimal.ZERO,
            monthlyInstallment = BigDecimal("200.00"),
            totalToPay = BigDecimal("1200.00"),
            totalInterest = BigDecimal.ZERO,
            currentUsedAmount = BigDecimal("1000.00"),
            projectedUsedAmount = BigDecimal("2200.00"),
            creditLimit = BigDecimal("4000.00"),
            currentAvailableCredit = BigDecimal("3000.00"),
            projectedAvailableCredit = BigDecimal("1800.00"),
            currentUtilizationPercentage = BigDecimal("25.00"),
            projectedUtilizationPercentage = BigDecimal("55.00"),
            exceedsCreditLimit = false,
            currentMonthlyCommitment = BigDecimal("720.00"),
            projectedMonthlyCommitment = BigDecimal("920.00"),
            baseCurrency = "PEN",
            budgetImpacts = listOf(
                SimulatedBudgetImpact(
                    budgetId = 1L,
                    budgetName = "Presupuesto mensual",
                    categoryName = null,
                    currency = "PEN",
                    budgetedAmount = BigDecimal("1000.00"),
                    currentSpent = BigDecimal("850.00"),
                    projectedSpent = BigDecimal("1050.00"),
                    currentPercentage = BigDecimal("85.00"),
                    projectedPercentage = BigDecimal("105.00"),
                    projectedRemaining = BigDecimal("-50.00"),
                    projectedAlertLevel = "EXCEEDED",
                    wouldExceed = true
                )
            ),
            verdict = "AVOID",
            headline = "Superaría tu presupuesto",
            recommendation = "Prueba dividirla en más cuotas."
        )
        coEvery {
            creditRepo.simulateCardPurchase(20L, BigDecimal("1200"), 6, BigDecimal.ZERO, 8L)
        } returns AppResult.Success(simDto)

        val vm = CreditsViewModel(
            creditsUseCase = ManageCreditsUseCase(creditRepo),
            accountsUseCase = ManageAccountsUseCase(accRepo),
            catalogsUseCase = ManageCategoriesAndCatalogsUseCase(catRepo),
            eventsBus = FinancialEventsBus()
        )
        advanceUntilIdle()

        val loaded = vm.uiState.value.contentState as UiState.Success
        assertEquals(1, loaded.data.loans.size)
        assertEquals(1, loaded.data.creditCards.size)
        assertEquals(BigDecimal("4760.00"), loaded.data.totalDebtInBaseCurrency)

        vm.openSimulator(cmr)
        vm.runPurchaseSimulation(20L, "1200", 6, "0", 8L)
        advanceUntilIdle()

        val result = vm.uiState.value.simulationResult
        assertNotNull(result)
        assertEquals("AVOID", result!!.verdict)
        assertTrue(result.budgetImpacts.first().wouldExceed)
        coVerify(exactly = 0) { creditRepo.registerCardPurchase(any(), any(), any(), any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun `buildLoanAmortizationSchedule generates full bank table matching remaining balance and insurance`() {
        val refinancedLoan = LoanItem(
            id = 99L,
            lenderName = "Interbank",
            name = "Crédito Refinanciado",
            productType = "Crédito Refinanciado",
            contractNumber = "236053625053",
            disbursementDate = "2026-10-06",
            currency = "PEN",
            principalAmount = BigDecimal("4251.25"),
            financedAmount = BigDecimal("5041.03"),
            insuranceAmount = BigDecimal("196.97"),
            totalInstallments = 30,
            paidInstallments = 1,
            remainingInstallments = 29,
            monthlyInstallment = BigDecimal("300.04"),
            tea = BigDecimal("59.73"),
            tem = BigDecimal("3.98"),
            tcea = BigDecimal("64.71"),
            paymentDay = 5,
            nextPaymentDate = "2026-12-05",
            remainingBalance = BigDecimal("8700.84"),
            totalPaid = BigDecimal("300.04"),
            progressPercentage = BigDecimal("3.33"),
            colorHex = "#009C4A",
            notes = null,
            status = "ACTIVE",
            createdAt = "2026-10-06T10:00:00Z"
        )

        val rows = buildLoanAmortizationSchedule(refinancedLoan, today = LocalDate.of(2026, 12, 1))

        assertEquals(30, rows.size)
        assertEquals(ScheduleRowStatus.PAID, rows[0].status)
        assertEquals("05/11/2026", rows[0].dueDateLabel)
        assertEquals(ScheduleRowStatus.NEXT, rows[1].status)
        assertEquals("05/12/2026", rows[1].dueDateLabel)
        assertEquals(ScheduleRowStatus.PENDING, rows[2].status)
        assertEquals(BigDecimal("0.00"), rows.last().remainingBalanceAfter)

        val pendingTotal = rows
            .filter { it.status != ScheduleRowStatus.PAID }
            .fold(BigDecimal.ZERO) { acc, r -> acc.add(r.quotaAmount) }
        assertEquals(BigDecimal("8700.84"), pendingTotal)

        val totalInsurance = rows.fold(BigDecimal.ZERO) { acc, r -> acc.add(r.insuranceAmount) }
        assertEquals(BigDecimal("196.97"), totalInsurance)

        rows.forEach { row ->
            val sumComponents = row.capitalAmount.add(row.interestAmount).add(row.insuranceAmount)
            assertEquals(row.quotaAmount, sumComponents)
        }

        // Verifica estado Vencida cuando la fecha actual supera el próximo vencimiento
        val overdueRows = buildLoanAmortizationSchedule(refinancedLoan, today = LocalDate.of(2026, 12, 10))
        assertEquals(ScheduleRowStatus.OVERDUE, overdueRows[1].status)
    }
}
