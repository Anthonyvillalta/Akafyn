package com.finanza.unit

import com.finanza.account.entity.AccountEntity
import com.finanza.account.entity.AccountStatus
import com.finanza.account.entity.AccountType
import com.finanza.account.repository.AccountRepository
import com.finanza.account.service.AccountService
import com.finanza.category.entity.CategoryEntity
import com.finanza.category.entity.FlowType
import com.finanza.category.repository.CategoryRepository
import com.finanza.common.audit.AuditService
import com.finanza.common.exception.BusinessRuleException
import com.finanza.common.exception.DuplicateResourceException
import com.finanza.common.exception.ErrorCode
import com.finanza.common.exception.InsufficientBalanceException
import com.finanza.currency.service.ExchangeRateService
import com.finanza.recurring.entity.RecurringFrequency
import com.finanza.recurring.service.RecurringTransactionService
import com.finanza.transaction.dto.CreateTransactionRequest
import com.finanza.transaction.entity.TransactionTypeCode
import com.finanza.transaction.entity.TransactionTypeEntity
import com.finanza.transaction.repository.TransactionRepository
import com.finanza.transaction.repository.TransactionTypeRepository
import com.finanza.transfer.dto.CreateTransferRequest
import com.finanza.transfer.repository.TransferRepository
import com.finanza.transfer.service.TransferService
import com.finanza.user.entity.UserEntity
import com.finanza.user.repository.UserRepository
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Optional

class FinancialRulesUnitTest {

    private val accountRepo: AccountRepository = mockk()
    private val userRepo: UserRepository = mockk()
    private val exchangeRateService: ExchangeRateService = mockk()
    private val auditService: AuditService = mockk()

    private val accountService = AccountService(accountRepo, userRepo, exchangeRateService, auditService)

    @Test
    fun `lockAndApplyBalanceDelta should reject negative balance when allowNegative is false`() {
        val acc = AccountEntity(
            id = 1L,
            userId = 10L,
            name = "BCP Soles",
            accountType = AccountType.BANK,
            currency = "PEN",
            initialBalance = BigDecimal("100.0000"),
            currentBalance = BigDecimal("100.0000"),
            allowNegative = false,
            status = AccountStatus.ACTIVE
        )
        every { accountRepo.findByIdAndUserIdForUpdate(1L, 10L) } returns acc

        assertThrows(InsufficientBalanceException::class.java) {
            accountService.lockAndApplyBalanceDelta(10L, 1L, BigDecimal("-150.0000"))
        }
    }

    @Test
    fun `lockAndApplyBalanceDelta should allow negative balance when allowNegative is true`() {
        val acc = AccountEntity(
            id = 2L,
            userId = 10L,
            name = "Tarjeta Crédito",
            accountType = AccountType.OTHER,
            currency = "PEN",
            initialBalance = BigDecimal("0.0000"),
            currentBalance = BigDecimal("0.0000"),
            allowNegative = true,
            status = AccountStatus.ACTIVE
        )
        every { accountRepo.findByIdAndUserIdForUpdate(2L, 10L) } returns acc
        every { accountRepo.save(any()) } answers { firstArg() }

        val updated = accountService.lockAndApplyBalanceDelta(10L, 2L, BigDecimal("-250.0000"))
        assertEquals(BigDecimal("-250.0000"), updated.currentBalance)
    }

    @Test
    fun `createAccount should reject duplicate account name per user`() {
        every { accountRepo.existsByUserIdAndNameIgnoreCase(10L, "Yape") } returns true

        assertThrows(DuplicateResourceException::class.java) {
            accountService.createAccount(
                10L,
                com.finanza.account.dto.CreateAccountRequest(
                    name = "Yape",
                    accountType = AccountType.DIGITAL_WALLET
                ),
                null,
                null
            )
        }
    }

    @Test
    fun `transferService should reject self-transfer and insufficient funds`() {
        val transferRepo: TransferRepository = mockk()
        val txRepo: TransactionRepository = mockk()
        val txTypeRepo: TransactionTypeRepository = mockk()

        val transferService = TransferService(
            transferRepo, accountRepo, accountService, txRepo, txTypeRepo, userRepo, exchangeRateService, auditService
        )

        val sameAccEx = assertThrows(BusinessRuleException::class.java) {
            transferService.executeTransfer(
                10L,
                CreateTransferRequest(sourceAccountId = 1L, destinationAccountId = 1L, amount = BigDecimal("50")),
                null,
                null
            )
        }
        assertEquals(ErrorCode.SAME_ACCOUNT_TRANSFER, sameAccEx.errorCode)

        val src = AccountEntity(
            id = 1L, userId = 10L, name = "Origen", accountType = AccountType.BANK,
            currency = "PEN", initialBalance = BigDecimal("20.0000"), currentBalance = BigDecimal("20.0000")
        )
        val dst = AccountEntity(
            id = 2L, userId = 10L, name = "Destino", accountType = AccountType.SAVINGS,
            currency = "PEN", initialBalance = BigDecimal("0.0000"), currentBalance = BigDecimal("0.0000")
        )
        every { userRepo.findById(10L) } returns Optional.of(UserEntity(id = 10L, email = "a@b.pe", passwordHash = "h", fullName = "A"))
        every { accountRepo.findByIdAndUserIdForUpdate(1L, 10L) } returns src
        every { accountRepo.findByIdAndUserIdForUpdate(2L, 10L) } returns dst

        assertThrows(InsufficientBalanceException::class.java) {
            transferService.executeTransfer(
                10L,
                CreateTransferRequest(sourceAccountId = 1L, destinationAccountId = 2L, amount = BigDecimal("100")),
                null,
                null
            )
        }
    }

    @Test
    fun `transferService should convert multi-currency transfer accurately and write paired ledger entries`() {
        val transferRepo: TransferRepository = mockk()
        val txRepo: TransactionRepository = mockk()
        val txTypeRepo: TransactionTypeRepository = mockk()
        val transferService = TransferService(
            transferRepo, accountRepo, accountService, txRepo, txTypeRepo, userRepo, exchangeRateService, auditService
        )

        val srcUsd = AccountEntity(
            id = 1L, userId = 10L, name = "USD", accountType = AccountType.BANK,
            currency = "USD", initialBalance = BigDecimal("200.0000"), currentBalance = BigDecimal("200.0000")
        )
        val dstPen = AccountEntity(
            id = 2L, userId = 10L, name = "PEN", accountType = AccountType.BANK,
            currency = "PEN", initialBalance = BigDecimal("100.0000"), currentBalance = BigDecimal("100.0000")
        )
        every { userRepo.findById(10L) } returns Optional.of(UserEntity(id = 10L, email = "a@b.pe", passwordHash = "h", fullName = "A"))
        every { accountRepo.findByIdAndUserIdForUpdate(1L, 10L) } returns srcUsd
        every { accountRepo.findByIdAndUserIdForUpdate(2L, 10L) } returns dstPen
        every { exchangeRateService.resolveRate("USD", "PEN", BigDecimal("3.80")) } returns BigDecimal("3.80000000")
        every { exchangeRateService.resolveRate("USD", "PEN") } returns BigDecimal("3.75000000")
        every { exchangeRateService.resolveRate("PEN", "PEN") } returns BigDecimal("1.00000000")
        every { accountRepo.save(any()) } answers { firstArg() }
        every { transferRepo.save(any()) } answers {
            val t = firstArg<com.finanza.transfer.entity.TransferEntity>()
            com.finanza.transfer.entity.TransferEntity(
                id = 55L, userId = t.userId, sourceAccountId = t.sourceAccountId, destinationAccountId = t.destinationAccountId,
                transferGroupId = t.transferGroupId, sourceAmount = t.sourceAmount, sourceCurrency = t.sourceCurrency,
                destinationAmount = t.destinationAmount, destinationCurrency = t.destinationCurrency,
                exchangeRate = t.exchangeRate, description = t.description, transferDate = t.transferDate
            )
        }
        every { txTypeRepo.findByCode(TransactionTypeCode.TRANSFER_OUT) } returns TransactionTypeEntity(3, TransactionTypeCode.TRANSFER_OUT, "Out", -1, false)
        every { txTypeRepo.findByCode(TransactionTypeCode.TRANSFER_IN) } returns TransactionTypeEntity(4, TransactionTypeCode.TRANSFER_IN, "In", 1, false)
        every { txRepo.save(any()) } answers { firstArg() }
        every { auditService.record(any(), any(), any(), any(), any(), any(), any(), any()) } just runs

        val dto = transferService.executeTransfer(
            10L,
            CreateTransferRequest(sourceAccountId = 1L, destinationAccountId = 2L, amount = BigDecimal("50"), exchangeRate = BigDecimal("3.80")),
            null,
            null
        )

        assertEquals(BigDecimal("150.0000"), srcUsd.currentBalance)
        assertEquals(BigDecimal("290.0000"), dstPen.currentBalance)
        assertEquals(BigDecimal("190.0000"), dto.destinationAmount)
        assertEquals(BigDecimal("3.80000000"), dto.exchangeRate)
    }

    @Test
    fun `recurring next execution date calculation should cover all frequencies`() {
        val service = RecurringTransactionService(
            mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk()
        )
        val base = LocalDate.of(2026, 1, 15)
        assertEquals(LocalDate.of(2026, 1, 18), service.calculateNextDate(base, RecurringFrequency.DAILY, 3))
        assertEquals(LocalDate.of(2026, 1, 29), service.calculateNextDate(base, RecurringFrequency.WEEKLY, 2))
        assertEquals(LocalDate.of(2026, 1, 30), service.calculateNextDate(base, RecurringFrequency.BIWEEKLY, 1))
        assertEquals(LocalDate.of(2026, 2, 14), service.calculateNextDate(LocalDate.of(2026, 1, 30), RecurringFrequency.BIWEEKLY, 1))
        assertEquals(LocalDate.of(2026, 2, 14), service.calculateNextDate(base, RecurringFrequency.BIWEEKLY, 2))
        assertEquals(LocalDate.of(2026, 2, 15), service.calculateNextDate(base, RecurringFrequency.MONTHLY, 1))
        assertEquals(LocalDate.of(2027, 1, 15), service.calculateNextDate(base, RecurringFrequency.YEARLY, 1))

        val biweeklyRule = com.finanza.recurring.entity.RecurringTransactionEntity(
            id = 77L,
            userId = 10L,
            accountId = 1L,
            categoryId = 2L,
            transactionTypeId = 2,
            title = "Pago quincenal",
            amount = BigDecimal("250.0000"),
            currency = "PEN",
            frequency = RecurringFrequency.BIWEEKLY,
            intervalValue = 1,
            startDate = LocalDate.of(2026, 12, 1),
            nextExecutionDate = LocalDate.of(2026, 12, 1)
        )
        assertEquals(LocalDate.of(2026, 12, 16), service.calculateNextDate(LocalDate.of(2026, 12, 1), biweeklyRule))
        assertEquals(LocalDate.of(2026, 12, 31), service.calculateNextDate(LocalDate.of(2026, 12, 16), biweeklyRule))
        assertEquals(BigDecimal("250.0000"), service.resolveAmountForDate(biweeklyRule, LocalDate.of(2026, 12, 16)))
    }

    @Test
    fun `semi-monthly salary split on day 14 and real end of month should alternate amounts and respect February`() {
        val service = RecurringTransactionService(
            mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk()
        )
        val salaryRule = com.finanza.recurring.entity.RecurringTransactionEntity(
            id = 99L,
            userId = 10L,
            accountId = 1L,
            categoryId = 2L,
            transactionTypeId = 1,
            title = "Sueldo",
            amount = BigDecimal("1200.0000"),
            secondAmount = BigDecimal("1590.0000"),
            currency = "PEN",
            frequency = RecurringFrequency.SEMI_MONTHLY,
            intervalValue = 1,
            firstDayOfMonth = 14,
            secondDayOfMonth = null,
            endOfMonth = true,
            firstSplitPercentage = BigDecimal("43.01"),
            startDate = LocalDate.of(2026, 11, 30),
            nextExecutionDate = LocalDate.of(2026, 11, 30)
        )

        // Nov 30 -> 2da quincena (Fin de mes: 1590) -> siguiente: Dic 14 (1200) -> Dic 31 (1590)
        assertEquals(LocalDate.of(2026, 11, 30), service.resolveInitialSemiMonthlyDate(LocalDate.of(2026, 11, 30), 14, null, true))
        assertEquals(BigDecimal("1590.0000"), service.resolveAmountForDate(salaryRule, LocalDate.of(2026, 11, 30)))
        assertEquals("Fin de mes", service.resolveSlotLabel(salaryRule, LocalDate.of(2026, 11, 30)))

        val dec14 = service.calculateNextDate(LocalDate.of(2026, 11, 30), salaryRule)
        assertEquals(LocalDate.of(2026, 12, 14), dec14)
        assertEquals(BigDecimal("1200.0000"), service.resolveAmountForDate(salaryRule, dec14))
        assertEquals("1ra quincena", service.resolveSlotLabel(salaryRule, dec14))

        val dec31 = service.calculateNextDate(dec14, salaryRule)
        assertEquals(LocalDate.of(2026, 12, 31), dec31)
        assertEquals(BigDecimal("1590.0000"), service.resolveAmountForDate(salaryRule, dec31))

        // Febrero no bisiesto (28) y Marzo vuelve al 31 sin correrse al 28
        val feb14 = LocalDate.of(2027, 2, 14)
        val feb28 = service.calculateNextDate(feb14, salaryRule)
        assertEquals(LocalDate.of(2027, 2, 28), feb28)
        assertEquals(BigDecimal("1590.0000"), service.resolveAmountForDate(salaryRule, feb28))

        val mar14 = service.calculateNextDate(feb28, salaryRule)
        assertEquals(LocalDate.of(2027, 3, 14), mar14)
        val mar31 = service.calculateNextDate(mar14, salaryRule)
        assertEquals(LocalDate.of(2027, 3, 31), mar31)

        // Febrero bisiesto 2028 -> 29 de febrero
        val feb29Leap = service.calculateNextDate(LocalDate.of(2028, 2, 14), salaryRule)
        assertEquals(LocalDate.of(2028, 2, 29), feb29Leap)
    }

    @Test
    fun `monthly end-of-month rule should never drift to day 28 after February`() {
        val service = RecurringTransactionService(
            mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk()
        )
        val monthlyEndRule = com.finanza.recurring.entity.RecurringTransactionEntity(
            id = 100L,
            userId = 10L,
            accountId = 1L,
            categoryId = 2L,
            transactionTypeId = 2,
            title = "Alquiler",
            amount = BigDecimal("950.0000"),
            frequency = RecurringFrequency.MONTHLY,
            intervalValue = 1,
            endOfMonth = true,
            startDate = LocalDate.of(2027, 1, 31),
            nextExecutionDate = LocalDate.of(2027, 1, 31)
        )
        val feb = service.calculateNextDate(LocalDate.of(2027, 1, 31), monthlyEndRule)
        val mar = service.calculateNextDate(feb, monthlyEndRule)
        val apr = service.calculateNextDate(mar, monthlyEndRule)
        assertEquals(LocalDate.of(2027, 2, 28), feb)
        assertEquals(LocalDate.of(2027, 3, 31), mar)
        assertEquals(LocalDate.of(2027, 4, 30), apr)
    }

    @Test
    fun `semi-annual Grati and CTS schedules should alternate the two annual dates and amounts accurately`() {
        val service = RecurringTransactionService(
            mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk()
        )
        // Gratificación: 15 Julio (2790) y 15 Diciembre (3000)
        val grati = com.finanza.recurring.entity.RecurringTransactionEntity(
            id = 101L,
            userId = 10L,
            accountId = 1L,
            categoryId = 2L,
            transactionTypeId = 1,
            title = "Gratificación",
            amount = BigDecimal("2790.0000"),
            secondAmount = BigDecimal("3000.0000"),
            currency = "PEN",
            frequency = RecurringFrequency.SEMI_ANNUAL,
            intervalValue = 1,
            firstDayOfMonth = 15,
            firstMonthOfYear = 7,
            secondDayOfMonth = 15,
            secondMonthOfYear = 12,
            startDate = LocalDate.of(2026, 11, 30),
            nextExecutionDate = LocalDate.of(2026, 12, 15)
        )
        assertEquals(LocalDate.of(2026, 12, 15), service.resolveInitialSemiAnnualDate(LocalDate.of(2026, 11, 30), 7, 15, 12, 15))
        assertEquals(BigDecimal("3000.0000"), service.resolveAmountForDate(grati, LocalDate.of(2026, 12, 15)))
        assertEquals("2da parte (Dic)", service.resolveSlotLabel(grati, LocalDate.of(2026, 12, 15)))

        val nextJul = service.calculateNextDate(LocalDate.of(2026, 12, 15), grati)
        assertEquals(LocalDate.of(2027, 7, 15), nextJul)
        assertEquals(BigDecimal("2790.0000"), service.resolveAmountForDate(grati, nextJul))
        assertEquals("1ra parte (Jul)", service.resolveSlotLabel(grati, nextJul))

        val nextDec = service.calculateNextDate(nextJul, grati)
        assertEquals(LocalDate.of(2027, 12, 15), nextDec)

        // CTS: 15 Mayo y 15 Noviembre
        assertEquals(LocalDate.of(2027, 5, 15), service.resolveInitialSemiAnnualDate(LocalDate.of(2026, 11, 30), 5, 15, 11, 15))
        assertEquals(LocalDate.of(2027, 11, 15), service.calculateNextSemiAnnualDate(LocalDate.of(2027, 5, 15), 5, 15, 11, 15))
        assertEquals(LocalDate.of(2028, 5, 15), service.calculateNextSemiAnnualDate(LocalDate.of(2027, 11, 15), 5, 15, 11, 15))
    }

    @Test
    fun `one-time ONCE scheduled income should execute once and auto-deactivate`() {
        val recRepo: com.finanza.recurring.repository.RecurringTransactionRepository = mockk()
        val execRepo: com.finanza.recurring.repository.RecurringExecutionRepository = mockk()
        val txTypeRepo: TransactionTypeRepository = mockk()
        val txService: com.finanza.transaction.service.TransactionService = mockk()
        val notifService: com.finanza.notification.service.NotificationService = mockk(relaxed = true)
        val service = RecurringTransactionService(
            recRepo, execRepo, mockk(), mockk(), mockk(), txTypeRepo, txService, notifService, auditService
        )
        val onceRule = com.finanza.recurring.entity.RecurringTransactionEntity(
            id = 202L,
            userId = 10L,
            accountId = 1L,
            categoryId = 2L,
            transactionTypeId = 1,
            title = "Bono único",
            amount = BigDecimal("1500.0000"),
            currency = "PEN",
            frequency = RecurringFrequency.ONCE,
            intervalValue = 1,
            startDate = LocalDate.of(2026, 12, 10),
            nextExecutionDate = LocalDate.of(2026, 12, 10),
            active = true
        )
        every { recRepo.findById(202L) } returns Optional.of(onceRule)
        every { execRepo.existsByRecurringTransactionIdAndScheduledDate(202L, LocalDate.of(2026, 12, 10)) } returns false
        every { txTypeRepo.findById(1) } returns Optional.of(TransactionTypeEntity(1, TransactionTypeCode.INCOME, "Ingreso", 1, true))
        every { execRepo.saveAndFlush(any()) } answers { firstArg() }
        every { execRepo.save(any()) } answers { firstArg() }
        every { recRepo.save(any()) } answers { firstArg() }
        every { txService.createIncomeOrExpense(any(), any(), any(), any()) } returns mockk {
            every { id } returns 888L
        }

        val executed = service.executeSingleSlot(202L, LocalDate.of(2026, 12, 10))
        assertEquals(true, executed)
        assertEquals(false, onceRule.active)
    }

    @Test
    fun `manual executeNow should support custom amount and alternate payment account without altering base schedule`() {
        val recRepo: com.finanza.recurring.repository.RecurringTransactionRepository = mockk()
        val execRepo: com.finanza.recurring.repository.RecurringExecutionRepository = mockk()
        val accRepo: AccountRepository = mockk()
        val catRepo: CategoryRepository = mockk()
        val txTypeRepo: TransactionTypeRepository = mockk()
        val txService: com.finanza.transaction.service.TransactionService = mockk()
        val notifService: com.finanza.notification.service.NotificationService = mockk(relaxed = true)
        val service = RecurringTransactionService(
            recRepo, execRepo, accRepo, catRepo, mockk(), txTypeRepo, txService, notifService, auditService
        )

        val billRule = com.finanza.recurring.entity.RecurringTransactionEntity(
            id = 303L,
            userId = 10L,
            accountId = 1L,
            categoryId = 7L,
            transactionTypeId = 2,
            title = "Recibo de luz",
            amount = BigDecimal("120.0000"),
            currency = "PEN",
            frequency = RecurringFrequency.MONTHLY,
            intervalValue = 1,
            firstDayOfMonth = 10,
            startDate = LocalDate.of(2026, 12, 10),
            nextExecutionDate = LocalDate.of(2026, 12, 10),
            active = true
        )
        val altAccount = AccountEntity(
            id = 2L,
            userId = 10L,
            name = "Yape",
            accountType = AccountType.DIGITAL_WALLET,
            currency = "PEN",
            initialBalance = BigDecimal("500.0000"),
            currentBalance = BigDecimal("500.0000"),
            allowNegative = false,
            status = AccountStatus.ACTIVE
        )
        val baseAccount = AccountEntity(
            id = 1L,
            userId = 10L,
            name = "BCP",
            accountType = AccountType.BANK,
            currency = "PEN",
            initialBalance = BigDecimal("1000.0000"),
            currentBalance = BigDecimal("1000.0000"),
            allowNegative = false,
            status = AccountStatus.ACTIVE
        )
        val capturedReq = slot<CreateTransactionRequest>()

        every { recRepo.findByIdAndUserId(303L, 10L) } returns billRule
        every { execRepo.existsByRecurringTransactionIdAndScheduledDate(303L, LocalDate.of(2026, 12, 10)) } returns false
        every { accRepo.findByIdAndUserId(2L, 10L) } returns altAccount
        every { accRepo.findByIdAndUserId(1L, 10L) } returns baseAccount
        every { catRepo.findById(7L) } returns Optional.of(
            CategoryEntity(id = 7L, name = "Servicios", flowType = FlowType.EXPENSE, isSystem = true, active = true)
        )
        every { txTypeRepo.findById(2) } returns Optional.of(
            TransactionTypeEntity(2, TransactionTypeCode.EXPENSE, "Gasto", -1, true)
        )
        every { txService.createIncomeOrExpense(10L, capture(capturedReq), any(), any()) } returns mockk {
            every { id } returns 999L
        }
        every { execRepo.saveAndFlush(any()) } answers { firstArg() }
        every { recRepo.save(any()) } answers { firstArg() }
        every { execRepo.findByRecurringTransactionIdOrderByScheduledDateDesc(303L) } returns emptyList()

        val result = service.executeNow(
            userId = 10L,
            id = 303L,
            override = com.finanza.recurring.dto.ExecuteRecurringRequest(
                amount = BigDecimal("148.50"),
                accountId = 2L,
                paymentMethodId = 4,
                notes = "Recibo diciembre con mora"
            )
        )

        assertEquals(2L, capturedReq.captured.accountId)
        assertEquals(BigDecimal("148.5000"), capturedReq.captured.amount)
        assertEquals(4.toShort(), capturedReq.captured.paymentMethodId)
        assertEquals("Recibo diciembre con mora", capturedReq.captured.notes)
        assertEquals(LocalDate.of(2027, 1, 10), result.nextExecutionDate)
        // La regla base conserva su cuenta y monto por defecto
        assertEquals(1L, billRule.accountId)
        assertEquals(BigDecimal("120.0000"), billRule.amount)
    }
}
