package com.finanza.presentation.dashboard

import app.cash.turbine.test
import com.finanza.core.common.AppResult
import com.finanza.core.common.FinancialEventsBus
import com.finanza.core.common.UiState
import com.finanza.core.security.SessionManager
import com.finanza.core.security.SessionModel
import com.finanza.domain.model.Account
import com.finanza.domain.model.AccountsSummary
import com.finanza.domain.model.BalancePoint
import com.finanza.domain.model.Category
import com.finanza.domain.model.DashboardSummary
import com.finanza.domain.model.PagedData
import com.finanza.domain.model.PaymentMethod
import com.finanza.domain.model.ReportPeriodOption
import com.finanza.domain.model.TransactionItem
import com.finanza.domain.repository.AccountRepository
import com.finanza.domain.repository.CategoryRepository
import com.finanza.domain.repository.NotificationRepository
import com.finanza.domain.repository.ReportRepository
import com.finanza.domain.repository.TransactionRepository
import com.finanza.domain.usecase.financial.CreateTransactionUseCase
import com.finanza.domain.usecase.financial.GetDashboardUseCase
import com.finanza.domain.usecase.financial.GetTransactionsUseCase
import com.finanza.domain.usecase.financial.ManageAccountsUseCase
import com.finanza.domain.usecase.financial.ManageCategoriesAndCatalogsUseCase
import com.finanza.domain.usecase.financial.ManageNotificationsUseCase
import com.finanza.domain.usecase.financial.VoidTransactionUseCase
import com.finanza.presentation.transactions.TransactionEffect
import com.finanza.presentation.transactions.TransactionsViewModel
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardAndTransactionsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `dashboardViewModel should load dynamic summary and switch period`() = runTest {
        val reportRepository: ReportRepository = mockk()
        val notificationRepository: NotificationRepository = mockk()
        val sessionManager: SessionManager = mockk()
        val eventsBus = FinancialEventsBus()

        coEvery { sessionManager.currentSession() } returns SessionModel(
            accessToken = "at",
            fullName = "Anthony",
            email = "anthony@finanza.pe"
        )
        coEvery { notificationRepository.getUnreadCount() } returns AppResult.Success(3L)

        val monthSummary = sampleSummary(ReportPeriodOption.THIS_MONTH.apiValue, "2500.00")
        val weekSummary = sampleSummary(ReportPeriodOption.THIS_WEEK.apiValue, "480.00")

        coEvery { reportRepository.getDashboard(ReportPeriodOption.THIS_MONTH, null, null) } returns AppResult.Success(monthSummary)
        coEvery { reportRepository.getDashboard(ReportPeriodOption.THIS_WEEK, null, null) } returns AppResult.Success(weekSummary)

        val vm = DashboardViewModel(
            getDashboardUseCase = GetDashboardUseCase(reportRepository),
            notificationsUseCase = ManageNotificationsUseCase(notificationRepository),
            sessionManager = sessionManager,
            eventsBus = eventsBus
        )
        advanceUntilIdle()

        assertEquals("Anthony", vm.uiState.value.userName)
        assertEquals(3L, vm.uiState.value.unreadNotifications)
        assertTrue(vm.uiState.value.contentState is UiState.Success)
        assertEquals(
            BigDecimal("2500.00"),
            (vm.uiState.value.contentState as UiState.Success).data.totalNetWorth
        )

        vm.selectPeriod(ReportPeriodOption.THIS_WEEK)
        advanceUntilIdle()

        assertEquals(ReportPeriodOption.THIS_WEEK, vm.uiState.value.selectedPeriod)
        assertEquals(
            BigDecimal("480.00"),
            (vm.uiState.value.contentState as UiState.Success).data.totalNetWorth
        )
    }

    @Test
    fun `transactionsViewModel should filter visible categories on kind switch and submit quick transaction`() = runTest {
        val txRepository: TransactionRepository = mockk()
        val accountRepository: AccountRepository = mockk()
        val categoryRepository: CategoryRepository = mockk()
        val eventsBus = FinancialEventsBus()

        val account = Account(
            id = 1L,
            name = "BCP Soles",
            accountType = "SAVINGS",
            institutionName = "BCP",
            currency = "PEN",
            initialBalance = BigDecimal("1000.00"),
            currentBalance = BigDecimal("1000.00"),
            allowNegative = false,
            colorHex = "#FF6B00",
            iconName = "wallet",
            status = "ACTIVE"
        )
        val expenseCat = Category(10L, "Alimentación", "EXPENSE", "restaurant", "#FF6B00", true, true)
        val incomeCat = Category(20L, "Sueldo", "INCOME", "work", "#10B981", true, true)
        val method = PaymentMethod(1, "YAPE", "Yape")

        val createdTx = TransactionItem(
            id = 55L,
            referenceCode = "TX-55",
            typeCode = "INCOME",
            typeName = "Ingreso",
            balanceSign = 1,
            accountId = 1L,
            accountName = "BCP Soles",
            categoryId = 20L,
            categoryName = "Sueldo",
            categoryColorHex = "#10B981",
            paymentMethodId = 1,
            paymentMethodName = "Yape",
            transferId = null,
            amount = BigDecimal("3500.00"),
            currency = "PEN",
            baseAmount = BigDecimal("3500.00"),
            description = "Pago quincenal",
            sourceOrMerchant = "Empresa SAC",
            notes = null,
            hasReceipt = false,
            transactionDate = "2026-11-17T10:00:00Z",
            status = "CONFIRMED",
            voidReason = null
        )

        coEvery { accountRepository.listAccounts(false) } returns AppResult.Success(
            AccountsSummary("PEN", BigDecimal("1000.00"), listOf(account))
        )
        coEvery { categoryRepository.listCategories(null, false) } returns AppResult.Success(listOf(expenseCat, incomeCat))
        coEvery { categoryRepository.getPaymentMethods() } returns AppResult.Success(listOf(method))
        coEvery {
            txRepository.listTransactions(any(), any(), any(), any(), any(), any(), any())
        } returns AppResult.Success(PagedData(listOf(createdTx), 0, 1, 1L, false))
        coEvery {
            txRepository.createTransaction("INCOME", 1L, 20L, 1, BigDecimal("3500.00"), "Pago quincenal", null, null, null)
        } returns AppResult.Success(createdTx)

        val vm = TransactionsViewModel(
            getTransactionsUseCase = GetTransactionsUseCase(txRepository),
            createTransactionUseCase = CreateTransactionUseCase(txRepository),
            voidTransactionUseCase = VoidTransactionUseCase(txRepository),
            manageAccountsUseCase = ManageAccountsUseCase(accountRepository),
            catalogsUseCase = ManageCategoriesAndCatalogsUseCase(categoryRepository),
            eventsBus = eventsBus
        )
        advanceUntilIdle()

        assertEquals(listOf(expenseCat), vm.quickState.value.visibleCategories)
        assertEquals(10L, vm.quickState.value.selectedCategoryId)

        vm.setKind("INCOME")
        assertEquals(listOf(incomeCat), vm.quickState.value.visibleCategories)
        assertEquals(20L, vm.quickState.value.selectedCategoryId)

        vm.setAmount("3500.00")
        vm.setDescription("Pago quincenal")

        vm.effects.test {
            vm.submitQuickTransaction()
            advanceUntilIdle()
            assertEquals(TransactionEffect.ShowMessage("Movimiento registrado correctamente"), awaitItem())
            assertEquals(TransactionEffect.SavedAndClose, awaitItem())
            assertFalse(vm.quickState.value.isSubmitting)
        }
        coVerify(exactly = 1) {
            txRepository.createTransaction("INCOME", 1L, 20L, 1, BigDecimal("3500.00"), "Pago quincenal", null, null, null)
        }
    }

    @Test
    fun `submitQuickTransaction completes and buffers SavedAndClose without blocking on slow collector`() = runTest {
        val txRepository: TransactionRepository = mockk()
        val accountRepository: AccountRepository = mockk()
        val categoryRepository: CategoryRepository = mockk()
        val eventsBus = FinancialEventsBus()

        val account = Account(1L, "BCP Soles", "SAVINGS", "BCP", "PEN", BigDecimal("500.00"), BigDecimal("500.00"), false, "#002A8D", "wallet", "ACTIVE")
        val expenseCat = Category(10L, "Alimentación", "EXPENSE", "restaurant", "#FF6B00", true, true)
        val createdTx = TransactionItem(
            id = 77L,
            referenceCode = "TX-77",
            typeCode = "EXPENSE",
            typeName = "Gasto",
            balanceSign = -1,
            accountId = 1L,
            accountName = "BCP Soles",
            categoryId = 10L,
            categoryName = "Alimentación",
            categoryColorHex = "#FF6B00",
            paymentMethodId = null,
            paymentMethodName = null,
            transferId = null,
            amount = BigDecimal("25.00"),
            currency = "PEN",
            baseAmount = BigDecimal("25.00"),
            description = "Almuerzo",
            sourceOrMerchant = null,
            notes = null,
            hasReceipt = false,
            transactionDate = "2026-12-01T19:00:00Z",
            status = "CONFIRMED",
            voidReason = null
        )

        coEvery { accountRepository.listAccounts(false) } returns AppResult.Success(AccountsSummary("PEN", BigDecimal("500.00"), listOf(account)))
        coEvery { categoryRepository.listCategories(null, false) } returns AppResult.Success(listOf(expenseCat))
        coEvery { categoryRepository.getPaymentMethods() } returns AppResult.Success(emptyList())
        coEvery { txRepository.listTransactions(any(), any(), any(), any(), any(), any(), any()) } returns AppResult.Success(PagedData(emptyList(), 0, 1, 0L, false))
        coEvery { txRepository.createTransaction("EXPENSE", 1L, 10L, null, BigDecimal("25.00"), "Almuerzo", null, null, null) } returns AppResult.Success(createdTx)

        val vm = TransactionsViewModel(
            getTransactionsUseCase = GetTransactionsUseCase(txRepository),
            createTransactionUseCase = CreateTransactionUseCase(txRepository),
            voidTransactionUseCase = VoidTransactionUseCase(txRepository),
            manageAccountsUseCase = ManageAccountsUseCase(accountRepository),
            catalogsUseCase = ManageCategoriesAndCatalogsUseCase(categoryRepository),
            eventsBus = eventsBus
        )
        advanceUntilIdle()

        vm.setAmount("25.00")
        vm.setDescription("Almuerzo")

        // Emite ambos efectos sin esperar a un colector bloqueado y libera isSubmitting de inmediato
        vm.effects.test {
            vm.submitQuickTransaction()
            advanceUntilIdle()
            assertFalse(vm.quickState.value.isSubmitting)
            val first = awaitItem()
            val second = awaitItem()
            assertEquals(TransactionEffect.ShowMessage("Movimiento registrado correctamente"), first)
            assertEquals(TransactionEffect.SavedAndClose, second)
        }
    }

    private fun sampleSummary(period: String, netWorth: String) = DashboardSummary(
        baseCurrency = "PEN",
        period = period,
        startDate = "2026-11-01",
        endDate = "2026-11-30",
        totalAccountsBalance = BigDecimal(netWorth),
        totalSavingsBalance = BigDecimal.ZERO,
        totalNetWorth = BigDecimal(netWorth),
        totalIncome = BigDecimal("4000.00"),
        totalExpense = BigDecimal("1500.00"),
        periodBalance = BigDecimal("2500.00"),
        balanceEvolution = listOf(BalancePoint("17 Nov", "2026-11-17", BigDecimal(netWorth))),
        recentTransactions = emptyList(),
        expensesByCategory = emptyList(),
        incomeVsExpenseComparison = emptyList(),
        accounts = emptyList(),
        savingsGoals = emptyList()
    )
}
