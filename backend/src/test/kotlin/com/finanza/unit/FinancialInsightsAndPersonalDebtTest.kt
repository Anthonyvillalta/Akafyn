package com.finanza.unit

import com.finanza.account.entity.AccountEntity
import com.finanza.account.entity.AccountStatus
import com.finanza.account.entity.AccountType
import com.finanza.account.repository.AccountRepository
import com.finanza.category.entity.CategoryEntity
import com.finanza.category.entity.FlowType
import com.finanza.category.repository.CategoryRepository
import com.finanza.common.audit.AuditService
import com.finanza.currency.service.ExchangeRateService
import com.finanza.notification.service.NotificationService
import com.finanza.personaldebt.dto.RecordPersonalDebtPaymentRequest
import com.finanza.personaldebt.entity.PersonalDebtDirection
import com.finanza.personaldebt.entity.PersonalDebtEntity
import com.finanza.personaldebt.entity.PersonalDebtStatus
import com.finanza.personaldebt.repository.PersonalDebtPaymentRepository
import com.finanza.personaldebt.repository.PersonalDebtRepository
import com.finanza.personaldebt.service.PersonalDebtService
import com.finanza.report.dto.CalendarEventDirection
import com.finanza.report.dto.CalendarEventSource
import com.finanza.report.dto.CalendarProjectionEventDto
import com.finanza.report.service.FinancialInsightsService
import com.finanza.transaction.dto.TransactionDto
import com.finanza.transaction.service.TransactionService
import com.finanza.user.repository.UserRepository
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.LocalDate

class FinancialInsightsAndPersonalDebtTest {

    private fun buildInsightsService() = FinancialInsightsService(
        userRepository = mockk(),
        accountService = mockk(),
        recurringRepository = mockk(),
        recurringService = mockk(),
        loanRepository = mockk(),
        creditCardRepository = mockk(),
        creditCardPurchaseRepository = mockk(),
        personalDebtRepository = mockk(),
        transactionRepository = mockk(),
        transactionTypeRepository = mockk(),
        categoryRepository = mockk(),
        budgetRepository = mockk(),
        exchangeRateService = mockk()
    )

    @Test
    fun `computeCalendarMetrics should calculate Safe-to-Spend until next income and detect negative dip`() {
        val service = buildInsightsService()
        val today = LocalDate.of(2026, 12, 5)
        val endDate = today.plusDays(15)

        val events = listOf(
            CalendarProjectionEventDto(
                source = CalendarEventSource.LOAN,
                sourceId = 1L,
                date = LocalDate.of(2026, 12, 8),
                title = "Préstamo MiBanco",
                subtitle = "Cuota #4",
                direction = CalendarEventDirection.EXPENSE,
                amount = BigDecimal("400.00"),
                currency = "PEN",
                amountInBaseCurrency = BigDecimal("400.00")
            ),
            CalendarProjectionEventDto(
                source = CalendarEventSource.RECURRING,
                sourceId = 2L,
                date = LocalDate.of(2026, 12, 10),
                title = "Sueldo",
                subtitle = "1ra quincena",
                direction = CalendarEventDirection.INCOME,
                amount = BigDecimal("1500.00"),
                currency = "PEN",
                amountInBaseCurrency = BigDecimal("1500.00")
            ),
            CalendarProjectionEventDto(
                source = CalendarEventSource.CREDIT_CARD,
                sourceId = 3L,
                date = LocalDate.of(2026, 12, 15),
                title = "Tarjeta BCP",
                subtitle = "Vencimiento",
                direction = CalendarEventDirection.EXPENSE,
                amount = BigDecimal("800.00"),
                currency = "PEN",
                amountInBaseCurrency = BigDecimal("800.00")
            )
        )

        // Saldo inicial: 1000. Antes del ingreso del día 10 (5 días), hay 400 comprometidos => Safe-to-Spend = 600 (120/día)
        val projection = service.computeCalendarMetrics(
            baseCurrency = "PEN",
            today = today,
            endDate = endDate,
            horizonDays = 15,
            currentLiquidBalance = BigDecimal("1000.00"),
            events = events
        )

        assertEquals(0, BigDecimal("400.00").compareTo(projection.committedUntilNextIncome))
        assertEquals(0, BigDecimal("600.00").compareTo(projection.safeToSpend))
        assertEquals(0, BigDecimal("120.00").compareTo(projection.dailySafeToSpend))
        assertEquals(LocalDate.of(2026, 12, 10), projection.nextIncomeDate)
        assertEquals(5, projection.daysUntilNextIncome)
        assertFalse(projection.willDropBelowZero)
        assertEquals(0, BigDecimal("600.00").compareTo(projection.lowestProjectedBalance))
        assertEquals(LocalDate.of(2026, 12, 8), projection.lowestProjectedDate)
    }

    @Test
    fun `calculateFinancialHealthScore should reward strong savings and penalize deficit and negative accounts`() {
        val service = buildInsightsService()

        val (highScore, highLabel) = service.calculateFinancialHealthScore(
            currentIncome = BigDecimal("5000.00"),
            currentExpense = BigDecimal("3000.00"),
            savingsRatePct = BigDecimal("40.0"),
            debtToIncomePct = BigDecimal("10.0"),
            antSharePct = BigDecimal("6.0"),
            hasNegativeAccount = false,
            hasActiveBudgets = true
        )
        assertTrue(highScore >= 90)
        assertEquals("Excelente", highLabel)

        val (lowScore, lowLabel) = service.calculateFinancialHealthScore(
            currentIncome = BigDecimal("2000.00"),
            currentExpense = BigDecimal("2400.00"),
            savingsRatePct = BigDecimal("-20.0"),
            debtToIncomePct = BigDecimal("50.0"),
            antSharePct = BigDecimal("25.0"),
            hasNegativeAccount = true,
            hasActiveBudgets = false
        )
        assertTrue(lowScore < 35)
        assertEquals("Riesgo", lowLabel)
    }

    @Test
    fun `recordPayment on receivable personal debt should create linked income transaction and settle when paid off`() {
        val debtRepo: PersonalDebtRepository = mockk()
        val payRepo: PersonalDebtPaymentRepository = mockk()
        val accRepo: AccountRepository = mockk()
        val catRepo: CategoryRepository = mockk()
        val userRepo: UserRepository = mockk()
        val fxService: ExchangeRateService = mockk()
        val txService: TransactionService = mockk()
        val notifService: NotificationService = mockk()
        val auditService: AuditService = mockk()

        val service = PersonalDebtService(
            debtRepo, payRepo, accRepo, catRepo, userRepo, fxService, txService, notifService, auditService
        )

        val debt = PersonalDebtEntity(
            id = 42L,
            userId = 1L,
            direction = PersonalDebtDirection.RECEIVABLE,
            counterpartyName = "Carlos",
            concept = "Almuerzo grupal",
            currency = "PEN",
            originalAmount = BigDecimal("120.00"),
            remainingAmount = BigDecimal("120.00"),
            status = PersonalDebtStatus.OPEN
        )
        val yape = AccountEntity(
            id = 5L,
            userId = 1L,
            name = "Yape",
            accountType = AccountType.DIGITAL_WALLET,
            currency = "PEN",
            initialBalance = BigDecimal("500.00"),
            currentBalance = BigDecimal("500.00"),
            status = AccountStatus.ACTIVE
        )
        val incomeCat = CategoryEntity(
            id = 9L,
            userId = null,
            name = "Otros ingresos",
            flowType = FlowType.INCOME,
            isSystem = true
        )
        val fakeTx = mockk<TransactionDto>()
        every { fakeTx.id } returns 999L

        every { debtRepo.findByIdAndUserId(42L, 1L) } returns debt
        every { accRepo.findByIdAndUserId(5L, 1L) } returns yape
        every { catRepo.findAvailableForUser(1L, FlowType.INCOME, true) } returns listOf(incomeCat)
        every { txService.createIncomeOrExpense(1L, any(), null, "AKAFYN-PERSONAL-DEBT") } returns fakeTx
        every { payRepo.save(any()) } answers { firstArg() }
        every { debtRepo.save(any()) } answers { firstArg() }
        every { notifService.dispatch(any(), any(), any(), any(), any(), any()) } returns mockk()
        every { accRepo.findByUserIdOrderByStatusAscNameAsc(1L) } returns listOf(yape)
        every { payRepo.findByDebtIdOrderByPaidAtDesc(42L) } returns emptyList()
        every { auditService.record(any(), any(), any(), any(), any(), any(), any(), any()) } just runs

        val updated = service.recordPayment(
            userId = 1L,
            debtId = 42L,
            request = RecordPersonalDebtPaymentRequest(
                amount = BigDecimal("120.00"),
                accountId = 5L,
                notes = "Yapeó completo"
            )
        )

        assertEquals(PersonalDebtStatus.SETTLED, updated.status)
        assertEquals(0, BigDecimal.ZERO.compareTo(updated.remainingAmount))
        verify(exactly = 1) { txService.createIncomeOrExpense(1L, any(), null, "AKAFYN-PERSONAL-DEBT") }
    }
}
