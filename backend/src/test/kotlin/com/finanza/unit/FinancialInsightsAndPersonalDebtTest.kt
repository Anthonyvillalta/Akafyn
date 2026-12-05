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
import com.finanza.personaldebt.dto.CreatePersonalDebtRequest
import com.finanza.personaldebt.dto.ExtendPersonalDebtRequest
import com.finanza.personaldebt.dto.RecordPersonalDebtPaymentRequest
import com.finanza.personaldebt.entity.PersonalDebtDirection
import com.finanza.personaldebt.entity.PersonalDebtEntity
import com.finanza.personaldebt.entity.PersonalDebtInterestPeriod
import com.finanza.personaldebt.entity.PersonalDebtStatus
import com.finanza.personaldebt.repository.PersonalDebtPaymentRepository
import com.finanza.personaldebt.repository.PersonalDebtRepository
import com.finanza.personaldebt.service.PersonalDebtService
import com.finanza.report.dto.CalendarEventDirection
import com.finanza.report.dto.CalendarEventSource
import com.finanza.report.dto.CalendarProjectionEventDto
import com.finanza.report.service.FinancialInsightsService
import com.finanza.transaction.dto.CreateTransactionRequest
import com.finanza.transaction.dto.EntryKind
import com.finanza.transaction.dto.TransactionDto
import com.finanza.transaction.service.TransactionService
import com.finanza.user.repository.UserRepository
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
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

    @Test
    fun `createDebt with 20 pct monthly interest on 1000 PEN should compute 1200 total and auto-calculate due date`() {
        val debtRepo: PersonalDebtRepository = mockk()
        val service = PersonalDebtService(
            debtRepo, mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk(relaxed = true)
        )
        every { debtRepo.save(any()) } answers {
            val e = firstArg<PersonalDebtEntity>()
            PersonalDebtEntity(
                id = 101L,
                userId = e.userId,
                direction = e.direction,
                counterpartyName = e.counterpartyName,
                concept = e.concept,
                currency = e.currency,
                originalAmount = e.originalAmount,
                interestRatePct = e.interestRatePct,
                interestPeriod = e.interestPeriod,
                termCount = e.termCount,
                termDays = e.termDays,
                interestAmount = e.interestAmount,
                startDate = e.startDate,
                remainingAmount = e.remainingAmount,
                dueDate = e.dueDate,
                status = e.status
            )
        }

        val start = LocalDate.of(2026, 12, 5)
        val created = service.createDebt(
            userId = 1L,
            request = CreatePersonalDebtRequest(
                direction = PersonalDebtDirection.RECEIVABLE,
                counterpartyName = "Luis Torres",
                concept = "Préstamo capital",
                currency = "PEN",
                amount = BigDecimal("1000.00"),
                interestRatePct = BigDecimal("20"),
                interestPeriod = PersonalDebtInterestPeriod.MONTHLY,
                termCount = 1,
                startDate = start
            )
        )

        assertEquals(0, BigDecimal("1000.00").compareTo(created.originalAmount))
        assertEquals(0, BigDecimal("200.00").compareTo(created.interestAmount))
        assertEquals(0, BigDecimal("1200.00").compareTo(created.totalAmount))
        assertEquals(0, BigDecimal("1200.00").compareTo(created.remainingAmount))
        assertEquals(LocalDate.of(2027, 1, 5), created.dueDate)
        assertEquals(PersonalDebtInterestPeriod.MONTHLY, created.interestPeriod)
    }

    @Test
    fun `createDebt should support biweekly, weekly and fixed-days interest calculations`() {
        val debtRepo: PersonalDebtRepository = mockk()
        val service = PersonalDebtService(
            debtRepo, mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk(relaxed = true)
        )
        var seq = 200L
        every { debtRepo.save(any()) } answers {
            val e = firstArg<PersonalDebtEntity>()
            seq++
            PersonalDebtEntity(
                id = seq,
                userId = e.userId,
                direction = e.direction,
                counterpartyName = e.counterpartyName,
                concept = e.concept,
                currency = e.currency,
                originalAmount = e.originalAmount,
                interestRatePct = e.interestRatePct,
                interestPeriod = e.interestPeriod,
                termCount = e.termCount,
                termDays = e.termDays,
                interestAmount = e.interestAmount,
                startDate = e.startDate,
                remainingAmount = e.remainingAmount,
                dueDate = e.dueDate,
                status = e.status
            )
        }

        val start = LocalDate.of(2026, 12, 1)

        // 15% quincenal x 2 quincenas = 30% -> 1,300 (+30 días)
        val biweekly = service.createDebt(
            1L,
            CreatePersonalDebtRequest(
                direction = PersonalDebtDirection.RECEIVABLE,
                counterpartyName = "Ana",
                concept = "Préstamo quincenal",
                amount = BigDecimal("1000"),
                interestRatePct = BigDecimal("15"),
                interestPeriod = PersonalDebtInterestPeriod.BIWEEKLY,
                termCount = 2,
                startDate = start
            )
        )
        assertEquals(0, BigDecimal("300.00").compareTo(biweekly.interestAmount))
        assertEquals(0, BigDecimal("1300.00").compareTo(biweekly.totalAmount))
        assertEquals(LocalDate.of(2026, 12, 31), biweekly.dueDate)

        // 10% semanal x 3 semanas = 30% -> 1,300 (+21 días)
        val weekly = service.createDebt(
            1L,
            CreatePersonalDebtRequest(
                direction = PersonalDebtDirection.PAYABLE,
                counterpartyName = "Pedro",
                concept = "Préstamo semanal",
                amount = BigDecimal("1000"),
                interestRatePct = BigDecimal("10"),
                interestPeriod = PersonalDebtInterestPeriod.WEEKLY,
                termCount = 3,
                startDate = start
            )
        )
        assertEquals(0, BigDecimal("300.00").compareTo(weekly.interestAmount))
        assertEquals(LocalDate.of(2026, 12, 22), weekly.dueDate)

        // Tasa única 20% por 12 días -> 1,200 (+12 días)
        val fixedDays = service.createDebt(
            1L,
            CreatePersonalDebtRequest(
                direction = PersonalDebtDirection.RECEIVABLE,
                counterpartyName = "Rosa",
                concept = "Préstamo express",
                amount = BigDecimal("1000"),
                interestRatePct = BigDecimal("20"),
                interestPeriod = PersonalDebtInterestPeriod.FIXED,
                termDays = 12,
                startDate = start
            )
        )
        assertEquals(0, BigDecimal("200.00").compareTo(fixedDays.interestAmount))
        assertEquals(0, BigDecimal("1200.00").compareTo(fixedDays.totalAmount))
        assertEquals(LocalDate.of(2026, 12, 13), fixedDays.dueDate)
    }

    @Test
    fun `createDebt with disbursement account should deduct capital on RECEIVABLE`() {
        val debtRepo: PersonalDebtRepository = mockk()
        val accRepo: AccountRepository = mockk()
        val catRepo: CategoryRepository = mockk()
        val txService: TransactionService = mockk()
        val service = PersonalDebtService(
            debtRepo, mockk(), accRepo, catRepo, mockk(), mockk(), txService, mockk(), mockk(relaxed = true)
        )

        val yape = AccountEntity(
            id = 5L,
            userId = 1L,
            name = "Yape",
            accountType = AccountType.DIGITAL_WALLET,
            currency = "PEN",
            initialBalance = BigDecimal("2000.00"),
            currentBalance = BigDecimal("2000.00"),
            status = AccountStatus.ACTIVE
        )
        val expenseCat = CategoryEntity(id = 3L, userId = null, name = "Deudas", flowType = FlowType.EXPENSE, isSystem = true)
        val fakeTx = mockk<TransactionDto>()
        every { fakeTx.id } returns 555L
        val txReqSlot = slot<CreateTransactionRequest>()

        every { accRepo.findByIdAndUserId(5L, 1L) } returns yape
        every { catRepo.findAvailableForUser(1L, FlowType.EXPENSE, true) } returns listOf(expenseCat)
        every { txService.createIncomeOrExpense(1L, capture(txReqSlot), null, "AKAFYN-PERSONAL-DEBT") } returns fakeTx
        every { debtRepo.save(any()) } answers {
            val e = firstArg<PersonalDebtEntity>()
            PersonalDebtEntity(
                id = 301L,
                userId = e.userId,
                direction = e.direction,
                counterpartyName = e.counterpartyName,
                concept = e.concept,
                currency = e.currency,
                originalAmount = e.originalAmount,
                interestRatePct = e.interestRatePct,
                interestPeriod = e.interestPeriod,
                termCount = e.termCount,
                termDays = e.termDays,
                interestAmount = e.interestAmount,
                startDate = e.startDate,
                remainingAmount = e.remainingAmount,
                dueDate = e.dueDate,
                disbursementAccountId = e.disbursementAccountId,
                disbursementTransactionId = e.disbursementTransactionId,
                status = e.status
            )
        }

        val created = service.createDebt(
            1L,
            CreatePersonalDebtRequest(
                direction = PersonalDebtDirection.RECEIVABLE,
                counterpartyName = "Marco",
                concept = "Préstamo 15 días",
                amount = BigDecimal("1000"),
                interestRatePct = BigDecimal("15"),
                interestPeriod = PersonalDebtInterestPeriod.BIWEEKLY,
                termCount = 1,
                disbursementAccountId = 5L
            )
        )

        assertEquals(EntryKind.EXPENSE, txReqSlot.captured.kind)
        assertEquals(0, BigDecimal("1000.00").compareTo(txReqSlot.captured.amount))
        assertEquals(5L, created.disbursementAccountId)
        assertEquals("Yape", created.disbursementAccountName)
        assertEquals(0, BigDecimal("1150.00").compareTo(created.totalAmount))
    }

    @Test
    fun `extendDebt should add extra period interest and advance due date`() {
        val debtRepo: PersonalDebtRepository = mockk()
        val payRepo: PersonalDebtPaymentRepository = mockk()
        val accRepo: AccountRepository = mockk()
        val notifService: NotificationService = mockk()
        val service = PersonalDebtService(
            debtRepo, payRepo, accRepo, mockk(), mockk(), mockk(), mockk(), notifService, mockk(relaxed = true)
        )

        val debt = PersonalDebtEntity(
            id = 77L,
            userId = 1L,
            direction = PersonalDebtDirection.RECEIVABLE,
            counterpartyName = "Jorge",
            concept = "Préstamo mensual",
            currency = "PEN",
            originalAmount = BigDecimal("1000.00"),
            interestRatePct = BigDecimal("20.0000"),
            interestPeriod = PersonalDebtInterestPeriod.MONTHLY,
            termCount = 1,
            termDays = 30,
            interestAmount = BigDecimal("200.00"),
            startDate = LocalDate.of(2026, 11, 5),
            remainingAmount = BigDecimal("1000.00"), // ya abonó los S/ 200 de interés del primer mes
            dueDate = LocalDate.of(2026, 12, 5),
            status = PersonalDebtStatus.OPEN
        )

        every { debtRepo.findByIdAndUserId(77L, 1L) } returns debt
        every { debtRepo.save(any()) } answers { firstArg() }
        every { notifService.dispatch(any(), any(), any(), any(), any(), any()) } returns mockk()
        every { accRepo.findByUserIdOrderByStatusAscNameAsc(1L) } returns emptyList()
        every { payRepo.findByDebtIdOrderByPaidAtDesc(77L) } returns emptyList()

        val extended = service.extendDebt(
            userId = 1L,
            debtId = 77L,
            request = ExtendPersonalDebtRequest(extraPeriods = 1)
        )

        assertEquals(0, BigDecimal("400.00").compareTo(extended.interestAmount))
        assertEquals(0, BigDecimal("1200.00").compareTo(extended.remainingAmount))
        assertEquals(0, BigDecimal("1400.00").compareTo(extended.totalAmount))
        assertEquals(2, extended.termCount)
        assertEquals(LocalDate.of(2027, 1, 5), extended.dueDate)
    }

    @Test
    fun `recordPayment with renewAfterPayment for interest-only should keep 1000 principal and generate next month 200 interest`() {
        val debtRepo: PersonalDebtRepository = mockk()
        val payRepo: PersonalDebtPaymentRepository = mockk()
        val accRepo: AccountRepository = mockk()
        val catRepo: CategoryRepository = mockk()
        val txService: TransactionService = mockk()
        val notifService: NotificationService = mockk()
        val service = PersonalDebtService(
            debtRepo, payRepo, accRepo, catRepo, mockk(), mockk(), txService, notifService, mockk(relaxed = true)
        )

        val debt = PersonalDebtEntity(
            id = 88L,
            userId = 1L,
            direction = PersonalDebtDirection.PAYABLE,
            counterpartyName = "Prestamista Juan",
            concept = "Préstamo capital trabajo",
            currency = "PEN",
            originalAmount = BigDecimal("1000.00"),
            interestRatePct = BigDecimal("20.0000"),
            interestPeriod = PersonalDebtInterestPeriod.MONTHLY,
            termCount = 1,
            termDays = 30,
            interestAmount = BigDecimal("200.00"),
            remainingPrincipal = BigDecimal("1000.00"),
            startDate = LocalDate.of(2026, 12, 5),
            remainingAmount = BigDecimal("1200.00"),
            dueDate = LocalDate.of(2027, 1, 5),
            status = PersonalDebtStatus.OPEN
        )

        every { debtRepo.findByIdAndUserId(88L, 1L) } returns debt
        every { payRepo.save(any()) } answers { firstArg() }
        every { debtRepo.save(any()) } answers { firstArg() }
        every { notifService.dispatch(any(), any(), any(), any(), any(), any()) } returns mockk()
        every { accRepo.findByUserIdOrderByStatusAscNameAsc(1L) } returns emptyList()
        every { payRepo.findByDebtIdOrderByPaidAtDesc(88L) } returns emptyList()

        // Solo paga S/ 200 de interés y renueva el mes entrante
        val afterMonth1 = service.recordPayment(
            userId = 1L,
            debtId = 88L,
            request = RecordPersonalDebtPaymentRequest(
                amount = BigDecimal("200.00"),
                accountId = null,
                renewAfterPayment = true,
                notes = "Solo intereses mes 1"
            )
        )

        assertEquals(PersonalDebtStatus.OPEN, afterMonth1.status)
        assertEquals(0, BigDecimal("1000.00").compareTo(afterMonth1.remainingPrincipal))
        assertEquals(0, BigDecimal("200.00").compareTo(afterMonth1.pendingInterestAmount))
        assertEquals(0, BigDecimal("1200.00").compareTo(afterMonth1.remainingAmount))
        assertEquals(0, BigDecimal("400.00").compareTo(afterMonth1.interestAmount))
        assertEquals(LocalDate.of(2027, 2, 5), afterMonth1.dueDate)
        assertEquals(2, afterMonth1.termCount)

        // Mes 2: paga S/ 500 (S/ 200 interés + S/ 300 capital) y renueva -> capital baja a S/ 700, nuevo interés = S/ 140, pendiente = S/ 840
        val afterMonth2 = service.recordPayment(
            userId = 1L,
            debtId = 88L,
            request = RecordPersonalDebtPaymentRequest(
                amount = BigDecimal("500.00"),
                accountId = null,
                renewAfterPayment = true,
                notes = "Interés + abono capital"
            )
        )

        assertEquals(PersonalDebtStatus.OPEN, afterMonth2.status)
        assertEquals(0, BigDecimal("700.00").compareTo(afterMonth2.remainingPrincipal))
        assertEquals(0, BigDecimal("140.00").compareTo(afterMonth2.pendingInterestAmount))
        assertEquals(0, BigDecimal("840.00").compareTo(afterMonth2.remainingAmount))
        assertEquals(LocalDate.of(2027, 3, 5), afterMonth2.dueDate)
    }
}
