package com.finanza.presentation.payments

import com.finanza.core.common.AppResult
import com.finanza.core.common.FinancialEventsBus
import com.finanza.domain.model.Account
import com.finanza.domain.model.AccountsSummary
import com.finanza.domain.model.Category
import com.finanza.domain.model.DashboardSummary
import com.finanza.domain.model.PagedData
import com.finanza.domain.model.PaymentMethod
import com.finanza.domain.model.RecurringItem
import com.finanza.domain.model.ReportPeriodOption
import com.finanza.domain.model.TransactionItem
import com.finanza.domain.repository.AccountRepository
import com.finanza.domain.repository.CategoryRepository
import com.finanza.domain.repository.CreditRepository
import com.finanza.domain.repository.RecurringRepository
import com.finanza.domain.repository.ReportRepository
import com.finanza.domain.repository.TransactionRepository
import com.finanza.domain.usecase.financial.CreateTransactionUseCase
import com.finanza.domain.usecase.financial.GetDashboardUseCase
import com.finanza.domain.usecase.financial.GetTransactionsUseCase
import com.finanza.domain.usecase.financial.ManageAccountsUseCase
import com.finanza.domain.usecase.financial.ManageCategoriesAndCatalogsUseCase
import com.finanza.domain.usecase.financial.ManageCreditsUseCase
import com.finanza.domain.usecase.financial.ManageRecurringUseCase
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class PayViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val bcp = Account(1L, "BCP Soles", "BANK", "BCP", "PEN", BigDecimal("500.00"), BigDecimal("500.00"), false, "#0047BA", "bank", "ACTIVE")
    private val yape = Account(2L, "Yape", "DIGITAL_WALLET", "Yape", "PEN", BigDecimal("250.00"), BigDecimal("250.00"), false, "#7C3AED", "wallet", "ACTIVE")

    private val servicesCat = Category(10L, "Servicios del hogar", "EXPENSE", "bolt", "#0284C7", true, true)
    private val foodCat = Category(11L, "Alimentación", "EXPENSE", "food", "#E11D48", true, true)
    private val salaryCat = Category(12L, "Sueldo", "INCOME", "salary", "#059669", true, true)

    private val yapeMethod = PaymentMethod(1, "YAPE", "Yape")

    private val billExpense = RecurringItem(
        id = 100L,
        kind = "EXPENSE",
        accountId = 1L,
        accountName = "BCP Soles",
        categoryId = 10L,
        categoryName = "Servicios del hogar",
        title = "Recibo de luz",
        amount = BigDecimal("120.00"),
        currency = "PEN",
        frequency = "MONTHLY",
        intervalValue = 1,
        startDate = "2026-12-01",
        endDate = null,
        nextExecutionDate = "2026-12-10",
        active = true
    )

    private val salaryIncome = RecurringItem(
        id = 101L,
        kind = "INCOME",
        accountId = 1L,
        accountName = "BCP Soles",
        categoryId = 12L,
        categoryName = "Sueldo",
        title = "Sueldo mensual",
        amount = BigDecimal("3000.00"),
        currency = "PEN",
        frequency = "SEMI_MONTHLY",
        intervalValue = 1,
        startDate = "2026-12-01",
        endDate = null,
        nextExecutionDate = "2026-12-14",
        active = true
    )

    private val sampleDashboard = DashboardSummary(
        baseCurrency = "PEN",
        period = "THIS_MONTH",
        startDate = "2026-12-01",
        endDate = "2026-12-31",
        totalAccountsBalance = BigDecimal("750.00"),
        totalSavingsBalance = BigDecimal.ZERO,
        totalNetWorth = BigDecimal("750.00"),
        totalIncome = BigDecimal("3000.00"),
        totalExpense = BigDecimal("320.00"),
        periodBalance = BigDecimal("2680.00"),
        balanceEvolution = emptyList(),
        recentTransactions = emptyList(),
        expensesByCategory = emptyList(),
        incomeVsExpenseComparison = emptyList(),
        accounts = listOf(bcp, yape),
        savingsGoals = emptyList()
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(
        txRepo: TransactionRepository = mockk(relaxed = true),
        recRepo: RecurringRepository = mockk(relaxed = true)
    ): PayViewModel {
        val accRepo = mockk<AccountRepository>()
        val catRepo = mockk<CategoryRepository>()
        val repRepo = mockk<ReportRepository>()
        val creditRepo = mockk<CreditRepository>()
        coEvery { creditRepo.getOverview() } returns AppResult.Error("sin créditos")

        coEvery { accRepo.listAccounts(false) } returns AppResult.Success(
            AccountsSummary("PEN", BigDecimal("750.00"), listOf(bcp, yape))
        )
        coEvery { catRepo.listCategories("EXPENSE", false) } returns AppResult.Success(
            listOf(servicesCat, foodCat, salaryCat)
        )
        coEvery { catRepo.getPaymentMethods() } returns AppResult.Success(listOf(yapeMethod))
        coEvery { recRepo.list() } returns AppResult.Success(listOf(billExpense, salaryIncome))
        coEvery {
            txRepo.listTransactions(
                accountId = null,
                categoryId = null,
                types = listOf("EXPENSE"),
                status = "CONFIRMED",
                search = null,
                page = 0,
                size = 20
            )
        } returns AppResult.Success(PagedData(emptyList(), 0, 1, 0, false))
        coEvery { repRepo.getDashboard(ReportPeriodOption.THIS_MONTH, null, null) } returns AppResult.Success(sampleDashboard)

        return PayViewModel(
            manageAccountsUseCase = ManageAccountsUseCase(accRepo),
            catalogsUseCase = ManageCategoriesAndCatalogsUseCase(catRepo),
            createTransactionUseCase = CreateTransactionUseCase(txRepo),
            getTransactionsUseCase = GetTransactionsUseCase(txRepo),
            recurringUseCase = ManageRecurringUseCase(recRepo),
            creditsUseCase = ManageCreditsUseCase(creditRepo),
            getDashboardUseCase = GetDashboardUseCase(repRepo),
            eventsBus = FinancialEventsBus()
        )
    }

    @Test
    fun `loadAll filters only EXPENSE pending bills and EXPENSE categories`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(1, state.pendingBills.size)
        assertEquals("Recibo de luz", state.pendingBills.first().title)
        assertEquals(2, state.expenseCategories.size)
        assertTrue(state.expenseCategories.all { it.flowType == "EXPENSE" })
        assertEquals(BigDecimal("320.00"), state.paidThisMonthTotal)
    }

    @Test
    fun `direct payment blocks insufficient balance and creates voucher on valid payment`() = runTest {
        val txRepo = mockk<TransactionRepository>(relaxed = true)
        val recRepo = mockk<RecurringRepository>(relaxed = true)
        coEvery {
            txRepo.createTransaction(
                kind = "EXPENSE",
                accountId = 2L,
                categoryId = 10L,
                paymentMethodId = 1,
                amount = BigDecimal("85.50"),
                description = "Recibo de luz",
                sourceOrMerchant = "Luz del Sur",
                notes = null,
                transactionDateIso = null
            )
        } returns AppResult.Success(
            TransactionItem(
                id = 500L,
                referenceCode = "PAY-00500",
                typeCode = "EXPENSE",
                typeName = "Gasto",
                balanceSign = -1,
                accountId = 2L,
                accountName = "Yape",
                categoryId = 10L,
                categoryName = "Servicios del hogar",
                categoryColorHex = "#0284C7",
                paymentMethodId = 1,
                paymentMethodName = "Yape",
                transferId = null,
                amount = BigDecimal("85.50"),
                currency = "PEN",
                baseAmount = BigDecimal("85.50"),
                description = "Recibo de luz",
                sourceOrMerchant = "Luz del Sur",
                notes = null,
                hasReceipt = false,
                transactionDate = "2026-12-01T16:40:00Z",
                status = "CONFIRMED",
                voidReason = null
            )
        )

        val vm = createViewModel(txRepo = txRepo, recRepo = recRepo)
        advanceUntilIdle()

        vm.openDirectPaySheet(payServicePresets.first { it.key == "luz" })
        assertTrue(vm.uiState.value.showDirectPaySheet)
        vm.selectAccount(2L) // Yape balance = 250
        vm.setAmount("300")
        assertTrue(vm.uiState.value.hasInsufficientBalanceForDirectPay)

        vm.submitDirectPayment()
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.formError)
        assertNull(vm.uiState.value.completedVoucher)
        assertTrue(vm.uiState.value.showDirectPaySheet)

        vm.setAmount("85.50")
        vm.setMerchant("Luz del Sur")
        vm.submitDirectPayment()
        advanceUntilIdle()

        val voucher = vm.uiState.value.completedVoucher
        assertNotNull(voucher)
        assertEquals(false, vm.uiState.value.showDirectPaySheet)
        assertEquals("Recibo de luz", voucher!!.title)
        assertEquals("Yape", voucher.accountName)
        assertEquals(BigDecimal("164.50"), voucher.remainingAccountBalance)
        assertEquals("PAY-00500", voucher.referenceCode)

        vm.startAnotherPayment()
        assertNull(vm.uiState.value.completedVoucher)
        assertTrue(vm.uiState.value.showDirectPaySheet)
    }

    @Test
    fun `confirmBillPayment passes custom amount and alternate account to recurring executeNow`() = runTest {
        val recRepo = mockk<RecurringRepository>(relaxed = true)
        coEvery {
            recRepo.executeNow(
                id = 100L,
                amount = BigDecimal("148.50"),
                accountId = 2L,
                paymentMethodId = 1,
                notes = "Recibo diciembre"
            )
        } returns AppResult.Success(billExpense.copy(nextExecutionDate = "2027-01-10"))

        val vm = createViewModel(recRepo = recRepo)
        advanceUntilIdle()

        vm.openBillPaymentSheet(billExpense)
        vm.setBillAmount("148.50")
        vm.selectBillAccount(2L)
        vm.setBillNotes("Recibo diciembre")
        vm.confirmBillPayment()
        advanceUntilIdle()

        coVerify(exactly = 1) {
            recRepo.executeNow(
                id = 100L,
                amount = BigDecimal("148.50"),
                accountId = 2L,
                paymentMethodId = 1,
                notes = "Recibo diciembre"
            )
        }
        val voucher = vm.uiState.value.completedVoucher
        assertNotNull(voucher)
        assertEquals(BigDecimal("148.50"), voucher!!.amount)
        assertEquals("Yape", voucher.accountName)
        assertTrue(voucher.isScheduledBill)
        assertNotNull(voucher.nextDueDateLabel)
    }
}
