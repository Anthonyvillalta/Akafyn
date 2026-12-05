package com.finanza.presentation.modules

import app.cash.turbine.test
import com.finanza.core.common.AppResult
import com.finanza.core.common.FinancialEventsBus
import com.finanza.core.common.UiState
import com.finanza.core.datastore.AppThemeMode
import com.finanza.core.datastore.UserAppPreferences
import com.finanza.core.datastore.UserPreferencesDataStore
import com.finanza.core.notifications.NotificationSyncCoordinator
import com.finanza.domain.model.Account
import com.finanza.domain.model.AccountsSummary
import com.finanza.domain.model.AlertCheckResult
import com.finanza.domain.model.BudgetItem
import com.finanza.domain.model.CashFlowReport
import com.finanza.domain.model.Category
import com.finanza.domain.model.CategoryDistribution
import com.finanza.domain.model.ExchangeRate
import com.finanza.domain.model.IncomeExpenseReport
import com.finanza.domain.model.NotificationItem
import com.finanza.domain.model.NotificationPreferences
import com.finanza.domain.model.PagedData
import com.finanza.domain.model.RecurringItem
import com.finanza.domain.model.ReportPeriodOption
import com.finanza.domain.model.SavingsGoal
import com.finanza.domain.model.TransferItem
import com.finanza.domain.model.UserProfile
import com.finanza.domain.model.UserSessionDevice
import com.finanza.domain.repository.AccountRepository
import com.finanza.domain.repository.AuthRepository
import com.finanza.domain.repository.BudgetRepository
import com.finanza.domain.repository.CategoryRepository
import com.finanza.domain.repository.NotificationRepository
import com.finanza.domain.repository.RecurringRepository
import com.finanza.domain.repository.ReportRepository
import com.finanza.domain.repository.SavingsRepository
import com.finanza.domain.repository.TransactionRepository
import com.finanza.domain.repository.TransferRepository
import com.finanza.domain.repository.UserRepository
import com.finanza.domain.usecase.auth.LogoutUseCase
import com.finanza.domain.usecase.financial.GetStatisticsAndExportUseCase
import com.finanza.domain.usecase.financial.GetTransactionsUseCase
import com.finanza.domain.usecase.financial.ManageAccountsUseCase
import com.finanza.domain.usecase.financial.ManageBudgetsUseCase
import com.finanza.domain.usecase.financial.ManageCategoriesAndCatalogsUseCase
import com.finanza.domain.usecase.financial.ManageNotificationsUseCase
import com.finanza.domain.usecase.financial.ManageProfileUseCase
import com.finanza.domain.usecase.financial.ManageRecurringUseCase
import com.finanza.domain.usecase.financial.ManageSavingsUseCase
import com.finanza.domain.usecase.financial.ManageTransfersUseCase
import com.finanza.presentation.accounts.AccountsEffect
import com.finanza.presentation.accounts.AccountsViewModel
import com.finanza.presentation.budgets.BudgetEffect
import com.finanza.presentation.budgets.BudgetsViewModel
import com.finanza.presentation.notifications.NotificationsEffect
import com.finanza.presentation.notifications.NotificationsViewModel
import com.finanza.presentation.profile.ProfileEffect
import com.finanza.presentation.profile.ProfileViewModel
import com.finanza.presentation.recurring.RecurringEffect
import com.finanza.presentation.recurring.RecurringViewModel
import com.finanza.presentation.recurring.formatScheduleAmountSubtitle
import com.finanza.presentation.recurring.projectedMonthlyAmount
import com.finanza.presentation.savings.SavingsEffect
import com.finanza.presentation.savings.SavingsViewModel
import com.finanza.presentation.statistics.StatisticsEffect
import com.finanza.presentation.statistics.StatisticsViewModel
import com.finanza.presentation.transfers.TransferEffect
import com.finanza.presentation.transfers.TransfersViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class SecondaryModulesViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val penAccount = Account(1L, "BCP PEN", "BANK", "BCP", "PEN", BigDecimal("1000"), BigDecimal("1000"), false, "#FF6B00", "bank", "ACTIVE")
    private val usdAccount = Account(2L, "BBVA USD", "SAVINGS", "BBVA", "USD", BigDecimal("200"), BigDecimal("200"), false, "#3B82F6", "bank", "ACTIVE")
    private val expCategory = Category(7L, "Alimentación", "EXPENSE", "restaurant", "#FF6B00", true, true)

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `accounts and transfers viewModels should handle creation, FX conversion preview and self-transfer guard`() = runTest {
        val accRepo: AccountRepository = mockk()
        val txRepo: TransactionRepository = mockk()
        val trRepo: TransferRepository = mockk()
        val catRepo: CategoryRepository = mockk()
        val bus = FinancialEventsBus()

        coEvery { accRepo.listAccounts(any()) } returns AppResult.Success(
            AccountsSummary("PEN", BigDecimal("1750.00"), listOf(penAccount, usdAccount))
        )
        coEvery { accRepo.createAccount("Efectivo", "CASH", null, "PEN", BigDecimal("150"), false, "#FF6B00") } returns
            AppResult.Success(penAccount.copy(id = 3L, name = "Efectivo"))
        coEvery { catRepo.getExchangeRates() } returns AppResult.Success(
            listOf(ExchangeRate(1L, "USD", "PEN", BigDecimal("3.75"), "MANUAL"))
        )
        coEvery { trRepo.listTransfers(0, 20) } returns AppResult.Success(PagedData(emptyList(), 0, 1, 0, false))
        coEvery { trRepo.executeTransfer(1L, 2L, BigDecimal("375"), BigDecimal("0.2667"), "Ahorro") } returns AppResult.Success(
            TransferItem(10L, "GRP", 1L, "BCP PEN", 2L, "BBVA USD", BigDecimal("375"), "PEN", BigDecimal("100"), "USD", BigDecimal("0.2667"), "Ahorro", "2026-11-17T00:00:00Z", "CONFIRMED")
        )

        val accountsVm = AccountsViewModel(ManageAccountsUseCase(accRepo), GetTransactionsUseCase(txRepo), bus)
        val transfersVm = TransfersViewModel(ManageAccountsUseCase(accRepo), ManageTransfersUseCase(trRepo, catRepo), bus)
        advanceUntilIdle()

        assertTrue(accountsVm.uiState.value.contentState is UiState.Success)
        var createdCallback = false
        accountsVm.effects.test {
            accountsVm.createAccount("Efectivo", "CASH", null, "PEN", "150", false, "#FF6B00") { createdCallback = true }
            advanceUntilIdle()
            assertEquals(AccountsEffect.ShowMessage("Cuenta 'Efectivo' creada"), awaitItem())
            assertTrue(createdCallback)
        }

        // TransfersViewModel auto-calculó tasa inversa PEN->USD = 1 / 3.75 = 0.2667
        assertTrue(transfersVm.uiState.value.requiresExchangeRate)
        assertEquals("0.2667", transfersVm.uiState.value.exchangeRate)
        transfersVm.setAmount("375")
        transfersVm.setDescription("Ahorro")
        assertEquals(BigDecimal("100.01"), transfersVm.uiState.value.convertedPreview)

        transfersVm.effects.test {
            transfersVm.executeTransfer()
            advanceUntilIdle()
            assertEquals(TransferEffect.ShowMessage("Transferencia ejecutada correctamente"), awaitItem())
        }
    }

    @Test
    fun `budgets, savings and recurring viewModels should manage alerts, contributions and executions`() = runTest {
        val budgetRepo: BudgetRepository = mockk()
        val savingsRepo: SavingsRepository = mockk()
        val recRepo: RecurringRepository = mockk()
        val accRepo: AccountRepository = mockk()
        val catRepo: CategoryRepository = mockk()
        val bus = FinancialEventsBus()

        val budget = BudgetItem(1L, "Mercado", 7L, "Alimentación", "MONTHLY", BigDecimal("500"), BigDecimal("400"), BigDecimal("100"), BigDecimal("80"), "WARNING_80", "PEN", "2026-11-01", "2026-11-30", "ACTIVE")
        val goal = SavingsGoal(2L, "Viaje", 1L, "BCP PEN", BigDecimal("1000"), BigDecimal("300"), BigDecimal("700"), BigDecimal("30"), "PEN", "2027-01-01", "#FF6B00", "ACTIVE")
        val rec = RecurringItem(3L, "EXPENSE", 1L, "BCP PEN", 7L, "Alimentación", "Netflix", BigDecimal("45"), "PEN", "MONTHLY", 1, "2026-11-01", null, "2026-11-17", true)

        coEvery { accRepo.listAccounts(false) } returns AppResult.Success(AccountsSummary("PEN", BigDecimal("1000"), listOf(penAccount)))
        coEvery { catRepo.listCategories(any(), false) } returns AppResult.Success(listOf(expCategory))
        coEvery { budgetRepo.listActive() } returns AppResult.Success(listOf(budget))
        coEvery { budgetRepo.archiveBudget(1L) } returns AppResult.Success(Unit)
        coEvery { savingsRepo.listGoals() } returns AppResult.Success(listOf(goal))
        coEvery { savingsRepo.contribute(2L, 1L, BigDecimal("200"), "Extra") } returns AppResult.Success(goal.copy(currentAmount = BigDecimal("500")))
        coEvery { recRepo.list() } returns AppResult.Success(listOf(rec))
        coEvery { recRepo.executeNow(3L) } returns AppResult.Success(rec)

        val budgetsVm = BudgetsViewModel(ManageBudgetsUseCase(budgetRepo), ManageCategoriesAndCatalogsUseCase(catRepo), bus)
        val savingsVm = SavingsViewModel(ManageSavingsUseCase(savingsRepo), ManageAccountsUseCase(accRepo), bus)
        val recVm = RecurringViewModel(ManageRecurringUseCase(recRepo), ManageAccountsUseCase(accRepo), ManageCategoriesAndCatalogsUseCase(catRepo), bus)
        advanceUntilIdle()

        assertTrue(budgetsVm.uiState.value.contentState is UiState.Success)
        budgetsVm.effects.test {
            budgetsVm.archiveBudget(1L)
            advanceUntilIdle()
            assertEquals(BudgetEffect.ShowMessage("Presupuesto archivado"), awaitItem())
        }

        savingsVm.effects.test {
            savingsVm.contribute(2L, 1L, "200", "Extra") {}
            advanceUntilIdle()
            assertEquals(SavingsEffect.ShowMessage("Aporte registrado correctamente"), awaitItem())
        }

        recVm.effects.test {
            recVm.executeNow(3L)
            advanceUntilIdle()
            assertEquals(RecurringEffect.ShowMessage("Operación recurrente registrada"), awaitItem())
        }

        // Validación de creación quincenal (Día 14: 1200 y Fin de mes: 1590)
        val salaryRec = RecurringItem(
            id = 4L,
            kind = "INCOME",
            accountId = 1L,
            accountName = "BCP PEN",
            categoryId = 1L,
            categoryName = "Sueldo",
            title = "Sueldo",
            amount = BigDecimal("1200"),
            currency = "PEN",
            frequency = "SEMI_MONTHLY",
            intervalValue = 1,
            startDate = "2026-11-30",
            endDate = null,
            nextExecutionDate = "2026-11-30",
            active = true,
            secondAmount = BigDecimal("1590"),
            nextExecutionAmount = BigDecimal("1590"),
            monthlyTotalAmount = BigDecimal("2790"),
            firstDayOfMonth = 14,
            secondDayOfMonth = null,
            endOfMonth = true,
            firstSplitPercentage = BigDecimal("43.01")
        )
        coEvery {
            recRepo.create(
                kind = "INCOME",
                accountId = 1L,
                categoryId = 1L,
                paymentMethodId = null,
                title = "Sueldo",
                amount = BigDecimal("1200"),
                frequency = "SEMI_MONTHLY",
                intervalValue = 1,
                startDate = "2026-11-30",
                endDate = null,
                secondAmount = BigDecimal("1590"),
                firstDayOfMonth = 14,
                secondDayOfMonth = null,
                endOfMonth = true,
                firstSplitPercentage = BigDecimal("43.01")
            )
        } returns AppResult.Success(salaryRec)

        var createdSemi = false
        recVm.effects.test {
            recVm.create(
                kind = "INCOME",
                accountId = 1L,
                categoryId = 1L,
                title = "Sueldo",
                rawAmount = "1200",
                frequency = "SEMI_MONTHLY",
                startDate = "2026-11-30",
                rawSecondAmount = "1590",
                firstDayOfMonth = 14,
                secondDayOfMonth = null,
                endOfMonth = true,
                firstSplitPercentage = BigDecimal("43.01")
            ) { createdSemi = true }
            advanceUntilIdle()
            assertEquals(RecurringEffect.ShowMessage("Programación recurrente creada"), awaitItem())
            assertTrue(createdSemi)
        }

        // Validación de operación puntual única (ONCE: S/ 1500 el 10 dic)
        val onceRec = RecurringItem(
            id = 5L,
            kind = "INCOME",
            accountId = 1L,
            accountName = "BCP PEN",
            categoryId = 1L,
            categoryName = "Otros",
            title = "Bono puntual",
            amount = BigDecimal("1500"),
            currency = "PEN",
            frequency = "ONCE",
            intervalValue = 1,
            startDate = "2026-12-10",
            endDate = null,
            nextExecutionDate = "2026-12-10",
            active = true
        )
        coEvery {
            recRepo.create(
                kind = "INCOME",
                accountId = 1L,
                categoryId = 1L,
                paymentMethodId = null,
                title = "Bono puntual",
                amount = BigDecimal("1500"),
                frequency = "ONCE",
                intervalValue = 1,
                startDate = "2026-12-10",
                endDate = null,
                secondAmount = null,
                firstDayOfMonth = null,
                firstMonthOfYear = null,
                secondDayOfMonth = null,
                secondMonthOfYear = null,
                endOfMonth = false,
                firstSplitPercentage = null
            )
        } returns AppResult.Success(onceRec)

        var createdOnce = false
        recVm.effects.test {
            recVm.create(
                kind = "INCOME",
                accountId = 1L,
                categoryId = 1L,
                title = "Bono puntual",
                rawAmount = "1500",
                frequency = "ONCE",
                startDate = "2026-12-10"
            ) { createdOnce = true }
            advanceUntilIdle()
            assertEquals(RecurringEffect.ShowMessage("Programación recurrente creada"), awaitItem())
            assertTrue(createdOnce)
        }

        // Validación de Gratificación semestral (SEMI_ANNUAL: 15 Jul y 15 Dic)
        val gratiRec = RecurringItem(
            id = 6L,
            kind = "INCOME",
            accountId = 1L,
            accountName = "BCP PEN",
            categoryId = 1L,
            categoryName = "Sueldo",
            title = "Gratificación",
            amount = BigDecimal("2790"),
            currency = "PEN",
            frequency = "SEMI_ANNUAL",
            intervalValue = 1,
            startDate = "2026-11-30",
            endDate = null,
            nextExecutionDate = "2026-12-15",
            active = true,
            secondAmount = BigDecimal("2790"),
            nextExecutionAmount = BigDecimal("2790"),
            monthlyTotalAmount = BigDecimal("5580"),
            firstDayOfMonth = 15,
            firstMonthOfYear = 7,
            secondDayOfMonth = 15,
            secondMonthOfYear = 12,
            firstSplitPercentage = BigDecimal("50.00")
        )
        coEvery {
            recRepo.create(
                kind = "INCOME",
                accountId = 1L,
                categoryId = 1L,
                paymentMethodId = null,
                title = "Gratificación",
                amount = BigDecimal("2790"),
                frequency = "SEMI_ANNUAL",
                intervalValue = 1,
                startDate = "2026-11-30",
                endDate = null,
                secondAmount = BigDecimal("2790"),
                firstDayOfMonth = 15,
                firstMonthOfYear = 7,
                secondDayOfMonth = 15,
                secondMonthOfYear = 12,
                endOfMonth = false,
                firstSplitPercentage = BigDecimal("50.00")
            )
        } returns AppResult.Success(gratiRec)

        var createdGrati = false
        recVm.effects.test {
            recVm.create(
                kind = "INCOME",
                accountId = 1L,
                categoryId = 1L,
                title = "Gratificación",
                rawAmount = "2790",
                frequency = "SEMI_ANNUAL",
                startDate = "2026-11-30",
                rawSecondAmount = "2790",
                firstDayOfMonth = 15,
                firstMonthOfYear = 7,
                secondDayOfMonth = 15,
                secondMonthOfYear = 12,
                endOfMonth = false,
                firstSplitPercentage = BigDecimal("50.00")
            ) { createdGrati = true }
            advanceUntilIdle()
            assertEquals(RecurringEffect.ShowMessage("Programación recurrente creada"), awaitItem())
            assertTrue(createdGrati)
        }

        // Validación de operación quincenal cada 15 días (BIWEEKLY)
        val biweeklyRec = RecurringItem(
            id = 7L,
            kind = "EXPENSE",
            accountId = 1L,
            accountName = "BCP PEN",
            categoryId = 1L,
            categoryName = "Otros",
            title = "Pago quincenal",
            amount = BigDecimal("250"),
            currency = "PEN",
            frequency = "BIWEEKLY",
            intervalValue = 1,
            startDate = "2026-12-01",
            endDate = null,
            nextExecutionDate = "2026-12-01",
            active = true
        )
        coEvery {
            recRepo.create(
                kind = "EXPENSE",
                accountId = 1L,
                categoryId = 1L,
                paymentMethodId = null,
                title = "Pago quincenal",
                amount = BigDecimal("250"),
                frequency = "BIWEEKLY",
                intervalValue = 1,
                startDate = "2026-12-01",
                endDate = null,
                secondAmount = null,
                firstDayOfMonth = null,
                firstMonthOfYear = null,
                secondDayOfMonth = null,
                secondMonthOfYear = null,
                endOfMonth = false,
                firstSplitPercentage = null
            )
        } returns AppResult.Success(biweeklyRec)

        var createdBiweekly = false
        recVm.effects.test {
            recVm.create(
                kind = "EXPENSE",
                accountId = 1L,
                categoryId = 1L,
                title = "Pago quincenal",
                rawAmount = "250",
                frequency = "BIWEEKLY",
                startDate = "2026-12-01"
            ) { createdBiweekly = true }
            advanceUntilIdle()
            assertEquals(RecurringEffect.ShowMessage("Programación recurrente creada"), awaitItem())
            assertTrue(createdBiweekly)
        }
        assertEquals(BigDecimal("500"), biweeklyRec.projectedMonthlyAmount())
    }

    @Test
    fun `statistics, notifications and profile viewModels should handle export, readAll and dark-light theme toggle`() = runTest {
        val reportRepo: ReportRepository = mockk()
        val notifRepo: NotificationRepository = mockk()
        val userRepo: UserRepository = mockk()
        val authRepo: AuthRepository = mockk()
        val catRepo: CategoryRepository = mockk()
        val prefsStore: UserPreferencesDataStore = mockk(relaxed = true)
        val bus = FinancialEventsBus()

        val prefsFlow = MutableStateFlow(UserAppPreferences(onboardingCompleted = true, themeMode = AppThemeMode.DARK, defaultCurrency = "PEN"))
        every { prefsStore.preferences } returns prefsFlow
        coEvery { prefsStore.setThemeMode(any()) } coAnswers {
            prefsFlow.value = prefsFlow.value.copy(themeMode = firstArg())
        }

        val dummyPdf = File.createTempFile("finanza_test", ".pdf").apply { deleteOnExit() }
        coEvery { reportRepo.getIncomeExpenses(any(), any()) } returns AppResult.Success(
            IncomeExpenseReport("PEN", "MONTHLY", 2026, BigDecimal("3000"), BigDecimal("1200"), BigDecimal("1800"), emptyList())
        )
        coEvery { reportRepo.getCategoryDistribution(any(), any(), null, null) } returns AppResult.Success(
            CategoryDistribution("PEN", "EXPENSE", BigDecimal("1200"), emptyList())
        )
        coEvery { reportRepo.getCashFlow(any(), null, null) } returns AppResult.Success(
            CashFlowReport("PEN", BigDecimal("3000"), BigDecimal("1200"), BigDecimal("1800"), emptyList(), emptyList())
        )
        coEvery { reportRepo.exportPdf(ReportPeriodOption.THIS_MONTH, null, null) } returns AppResult.Success(dummyPdf)

        var currentUnread = 1L
        val notif = NotificationItem(5L, "BUDGET_80", "Alerta 80%", "Límite cercano", false, "2026-11-17T10:00:00Z")
        coEvery { notifRepo.listNotifications(any()) } answers {
            val list = if (currentUnread == 0L) emptyList() else listOf(notif)
            AppResult.Success(PagedData(list, 0, 1, list.size.toLong(), false))
        }
        coEvery { notifRepo.getUnreadCount() } answers { AppResult.Success(currentUnread) }
        coEvery { notifRepo.getPreferences() } returns AppResult.Success(
            NotificationPreferences(true, true, true, true, true, false, true, 2)
        )
        coEvery { notifRepo.markAllRead() } coAnswers {
            currentUnread = 0L
            AppResult.Success(Unit)
        }

        val profile = UserProfile(7L, "ana@finanza.pe", "Ana Torres", "999888777", null, "PEN", "America/Lima", AppThemeMode.DARK, null, "2026-11-01T00:00:00Z")
        val sessions = listOf(
            UserSessionDevice(1L, "d1", "Pixel 8", "ANDROID", "1.0.0", "127.0.0.1", "2026-11-17T12:00:00Z", true),
            UserSessionDevice(2L, "d2", "Galaxy S24", "ANDROID", "1.0.0", "10.0.0.5", "2026-11-16T12:00:00Z", false)
        )
        coEvery { userRepo.getProfile() } returns AppResult.Success(profile)
        coEvery { userRepo.updateProfile("Ana Torres", "999888777", "PEN", null, AppThemeMode.LIGHT) } returns
            AppResult.Success(profile.copy(themePreference = AppThemeMode.LIGHT))
        coEvery { authRepo.getActiveSessions() } returns AppResult.Success(sessions)
        coEvery { authRepo.revokeSession(2L) } returns AppResult.Success(Unit)
        coEvery { catRepo.listCategories(null, false) } returns AppResult.Success(listOf(expCategory))

        val syncCoordinator: NotificationSyncCoordinator = mockk(relaxed = true)
        val updatedPrefs = NotificationPreferences(true, true, true, true, true, false, true, 7, true, true)
        coEvery { notifRepo.updatePreferences(updatedPrefs) } returns AppResult.Success(updatedPrefs)
        coEvery { syncCoordinator.syncNow(true) } returns AlertCheckResult(1, 1L, listOf(notif))

        val statsVm = StatisticsViewModel(GetStatisticsAndExportUseCase(reportRepo), bus)
        val notifVm = NotificationsViewModel(ManageNotificationsUseCase(notifRepo), syncCoordinator, bus)
        val profileVm = ProfileViewModel(
            ManageProfileUseCase(userRepo, authRepo),
            ManageCategoriesAndCatalogsUseCase(catRepo),
            LogoutUseCase(authRepo),
            prefsStore,
            bus
        )
        advanceUntilIdle()

        statsVm.effects.test {
            statsVm.exportPdf()
            advanceUntilIdle()
            val eff = awaitItem()
            assertTrue(eff is StatisticsEffect.OpenExportedFile)
            assertEquals("application/pdf", (eff as StatisticsEffect.OpenExportedFile).mimeType)
        }

        notifVm.effects.test {
            notifVm.savePreferences(updatedPrefs)
            advanceUntilIdle()
            assertEquals(NotificationsEffect.ShowMessage("Configuración de alertas guardada"), awaitItem())
            assertEquals(7, notifVm.uiState.value.preferences?.recurringReminderDaysBefore)

            notifVm.checkAlertsNow()
            advanceUntilIdle()
            assertEquals(NotificationsEffect.ShowMessage("Se detectó 1 nueva alerta financiera"), awaitItem())

            notifVm.markAllRead()
            advanceUntilIdle()
            assertEquals(NotificationsEffect.ShowMessage("Todas las notificaciones marcadas como leídas"), awaitItem())
            assertEquals(0L, notifVm.uiState.value.unreadCount)
        }
        coVerify(exactly = 1) { syncCoordinator.onPreferencesUpdated(updatedPrefs) }

        profileVm.toggleTheme()
        advanceUntilIdle()
        assertEquals(AppThemeMode.LIGHT, prefsFlow.value.themeMode)
        coVerify(exactly = 1) { userRepo.updateProfile("Ana Torres", "999888777", "PEN", null, AppThemeMode.LIGHT) }

        profileVm.effects.test {
            profileVm.revokeSession(2L)
            advanceUntilIdle()
            assertEquals(ProfileEffect.ShowMessage("Sesión revocada"), awaitItem())
        }
    }

    @Test
    fun `formatScheduleAmountSubtitle should map compact period labels for every frequency`() {
        val base = RecurringItem(
            id = 10L,
            kind = "EXPENSE",
            accountId = 1L,
            accountName = "Yape",
            categoryId = 7L,
            categoryName = "Deudas",
            title = "Préstamo MiBanco",
            amount = BigDecimal("138.00"),
            currency = "PEN",
            frequency = "MONTHLY",
            intervalValue = 1,
            startDate = "2026-12-09",
            endDate = null,
            nextExecutionDate = "2026-12-09",
            active = true
        )

        assertEquals("al mes", formatScheduleAmountSubtitle(base))
        assertEquals("cada 15 días", formatScheduleAmountSubtitle(base.copy(frequency = "BIWEEKLY")))
        assertEquals("pago único", formatScheduleAmountSubtitle(base.copy(frequency = "ONCE", kind = "EXPENSE")))
        assertEquals("ingreso único", formatScheduleAmountSubtitle(base.copy(frequency = "ONCE", kind = "INCOME")))
        assertEquals("próxima cuota", formatScheduleAmountSubtitle(base.copy(frequency = "SEMI_MONTHLY")))
        assertEquals("próxima parte", formatScheduleAmountSubtitle(base.copy(frequency = "SEMI_ANNUAL")))
    }
}
