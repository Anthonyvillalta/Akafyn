package com.finanza.unit

import com.finanza.account.entity.AccountEntity
import com.finanza.account.entity.AccountStatus
import com.finanza.account.entity.AccountType
import com.finanza.account.repository.AccountRepository
import com.finanza.common.response.PageResponse
import com.finanza.credit.entity.CreditCardEntity
import com.finanza.credit.entity.CreditCardStatus
import com.finanza.credit.entity.LoanEntity
import com.finanza.credit.entity.LoanStatus
import com.finanza.credit.repository.CreditCardRepository
import com.finanza.credit.repository.LoanRepository
import com.finanza.notification.entity.NotificationEntity
import com.finanza.notification.entity.NotificationPreferenceEntity
import com.finanza.notification.entity.NotificationType
import com.finanza.notification.repository.NotificationPreferenceRepository
import com.finanza.notification.service.AlertEvaluationService
import com.finanza.notification.service.NotificationService
import com.finanza.recurring.entity.RecurringFrequency
import com.finanza.recurring.entity.RecurringTransactionEntity
import com.finanza.recurring.repository.RecurringTransactionRepository
import com.finanza.recurring.service.RecurringTransactionService
import com.finanza.user.repository.UserRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.LocalDate

class AlertEvaluationServiceTest {

    private val notificationService: NotificationService = mockk()
    private val preferenceRepository: NotificationPreferenceRepository = mockk()
    private val recurringRepository: RecurringTransactionRepository = mockk()
    private val recurringService = RecurringTransactionService(
        mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk(), mockk()
    )
    private val loanRepository: LoanRepository = mockk()
    private val creditCardRepository: CreditCardRepository = mockk()
    private val accountRepository: AccountRepository = mockk()
    private val userRepository: UserRepository = mockk()

    private val alertService = AlertEvaluationService(
        notificationService = notificationService,
        preferenceRepository = preferenceRepository,
        recurringRepository = recurringRepository,
        recurringService = recurringService,
        loanRepository = loanRepository,
        creditCardRepository = creditCardRepository,
        accountRepository = accountRepository,
        userRepository = userRepository
    )

    @Test
    fun `should notify 1 day before payment and when account is in negative balance`() {
        val today = LocalDate.of(2026, 12, 4)
        val prefs = NotificationPreferenceEntity(
            userId = 10L,
            recurringRemindersEnabled = true,
            creditPaymentAlertsEnabled = true,
            negativeBalanceAlertsEnabled = true,
            recurringReminderDaysBefore = 1
        )
        val loanTomorrow = LoanEntity(
            id = 50L,
            userId = 10L,
            lenderName = "Interbank",
            name = "Crédito Refinanciado",
            currency = "PEN",
            principalAmount = BigDecimal("4251.25"),
            totalInstallments = 30,
            paidInstallments = 1,
            monthlyInstallment = BigDecimal("300.04"),
            paymentDay = 5,
            nextPaymentDate = LocalDate.of(2026, 12, 5),
            remainingBalance = BigDecimal("8700.84"),
            status = LoanStatus.ACTIVE
        )
        val recurringTomorrow = RecurringTransactionEntity(
            id = 60L,
            userId = 10L,
            accountId = 1L,
            categoryId = 2L,
            transactionTypeId = 2,
            title = "Internet Claro",
            amount = BigDecimal("119.00"),
            currency = "PEN",
            frequency = RecurringFrequency.MONTHLY,
            startDate = LocalDate.of(2026, 11, 5),
            nextExecutionDate = LocalDate.of(2026, 12, 5),
            active = true
        )
        val negativeAccount = AccountEntity(
            id = 70L,
            userId = 10L,
            name = "BCP Corriente",
            accountType = AccountType.CHECKING,
            currency = "PEN",
            initialBalance = BigDecimal.ZERO,
            currentBalance = BigDecimal("-145.50"),
            allowNegative = true,
            status = AccountStatus.ACTIVE
        )

        every { preferenceRepository.findByUserId(10L) } returns prefs
        every { recurringRepository.findByUserIdOrderByActiveDescNextExecutionDateAsc(10L) } returns listOf(recurringTomorrow)
        every { loanRepository.findByUserIdAndStatusOrderByNextPaymentDateAsc(10L, LoanStatus.ACTIVE) } returns listOf(loanTomorrow)
        every { creditCardRepository.findByUserIdAndStatusOrderByNameAsc(10L, CreditCardStatus.ACTIVE) } returns emptyList()
        every { accountRepository.findByUserIdAndStatusOrderByNameAsc(10L, AccountStatus.ACTIVE) } returns listOf(negativeAccount)
        every {
            notificationService.dispatchOnceSince(any(), any(), any(), any(), any(), any(), any())
        } answers {
            NotificationEntity(
                id = 1L,
                userId = firstArg(),
                notificationType = secondArg(),
                title = thirdArg(),
                body = arg(3)
            )
        }
        every { notificationService.listNotifications(10L, true, 0, 20) } returns PageResponse(
            content = emptyList(),
            page = 0,
            size = 20,
            totalElements = 3L,
            totalPages = 1,
            hasNext = false,
            hasPrevious = false
        )

        val result = alertService.evaluateForUser(10L, today)

        assertEquals(3, result.generatedCount)
        verify(exactly = 1) {
            notificationService.dispatchOnceSince(
                userId = 10L,
                type = NotificationType.RECURRING_UPCOMING,
                title = match { it.contains("Internet Claro") },
                body = match { it.contains("Vence mañana") },
                referenceEntity = "RECURRING_TRANSACTION",
                referenceId = 60L,
                since = any()
            )
        }
        verify(exactly = 1) {
            notificationService.dispatchOnceSince(
                userId = 10L,
                type = NotificationType.PAYMENT_UPCOMING,
                title = match { it.contains("Cuota #2") && it.contains("Crédito Refinanciado") },
                body = match { it.contains("Vence mañana") && it.contains("300.04") },
                referenceEntity = "LOAN",
                referenceId = 50L,
                since = any()
            )
        }
        verify(exactly = 1) {
            notificationService.dispatchOnceSince(
                userId = 10L,
                type = NotificationType.NEGATIVE_BALANCE,
                title = match { it.contains("BCP Corriente") },
                body = match { it.contains("-145.50") },
                referenceEntity = "ACCOUNT_NEGATIVE",
                referenceId = 70L,
                since = any()
            )
        }
    }

    @Test
    fun `should notify 1 week before when user configures 7 days and skip disabled alert categories`() {
        val today = LocalDate.of(2026, 12, 1)
        val prefs = NotificationPreferenceEntity(
            userId = 10L,
            recurringRemindersEnabled = true,
            creditPaymentAlertsEnabled = true,
            negativeBalanceAlertsEnabled = false,
            recurringReminderDaysBefore = 7
        )
        val cardInOneWeek = CreditCardEntity(
            id = 80L,
            userId = 10L,
            issuerName = "CMR Falabella",
            name = "CMR Visa",
            currency = "PEN",
            creditLimit = BigDecimal("4000.00"),
            usedAmount = BigDecimal("950.00"),
            closingDay = 25,
            paymentDueDay = 8, // 8 Dic = 7 días después de 1 Dic
            status = CreditCardStatus.ACTIVE
        )

        every { preferenceRepository.findByUserId(10L) } returns prefs
        every { recurringRepository.findByUserIdOrderByActiveDescNextExecutionDateAsc(10L) } returns emptyList()
        every { loanRepository.findByUserIdAndStatusOrderByNextPaymentDateAsc(10L, LoanStatus.ACTIVE) } returns emptyList()
        every { creditCardRepository.findByUserIdAndStatusOrderByNameAsc(10L, CreditCardStatus.ACTIVE) } returns listOf(cardInOneWeek)
        every {
            notificationService.dispatchOnceSince(any(), any(), any(), any(), any(), any(), any())
        } answers {
            NotificationEntity(
                id = 2L,
                userId = firstArg(),
                notificationType = secondArg(),
                title = thirdArg(),
                body = arg(3)
            )
        }
        every { notificationService.listNotifications(10L, true, 0, 20) } returns PageResponse(
            content = emptyList(),
            page = 0,
            size = 20,
            totalElements = 1L,
            totalPages = 1,
            hasNext = false,
            hasPrevious = false
        )

        val result = alertService.evaluateForUser(10L, today)

        assertEquals(1, result.generatedCount)
        verify(exactly = 1) {
            notificationService.dispatchOnceSince(
                userId = 10L,
                type = NotificationType.PAYMENT_UPCOMING,
                title = match { it.contains("CMR Visa") },
                body = match { it.contains("Vence en 1 semana") },
                referenceEntity = "CREDIT_CARD",
                referenceId = 80L,
                since = any()
            )
        }
        verify(exactly = 0) { accountRepository.findByUserIdAndStatusOrderByNameAsc(any(), any()) }
    }

    @Test
    fun `shouldNotifyForLeadDays respects exact configured day plus urgent due reminders`() {
        assertTrue(alertService.shouldNotifyForLeadDays(diffDays = 1, configuredDaysBefore = 1))
        assertTrue(alertService.shouldNotifyForLeadDays(diffDays = 0, configuredDaysBefore = 1))
        assertFalse(alertService.shouldNotifyForLeadDays(diffDays = 3, configuredDaysBefore = 1))
        assertTrue(alertService.shouldNotifyForLeadDays(diffDays = 7, configuredDaysBefore = 7))
        assertFalse(alertService.shouldNotifyForLeadDays(diffDays = 5, configuredDaysBefore = 7))
        assertTrue(alertService.shouldNotifyForLeadDays(diffDays = -2, configuredDaysBefore = 1))
    }
}
