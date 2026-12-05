package com.finanza.unit

import com.finanza.notification.service.AlertEvaluationService
import com.finanza.recurring.entity.RecurringFrequency
import com.finanza.recurring.entity.RecurringTransactionEntity
import com.finanza.recurring.repository.RecurringTransactionRepository
import com.finanza.recurring.service.RecurringAutoExecutionService
import com.finanza.recurring.service.RecurringScheduler
import com.finanza.recurring.service.RecurringTransactionService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.LocalDate

class RecurringAutoExecutionServiceTest {

    private fun sampleRecurring(
        id: Long,
        userId: Long = 1L,
        nextDate: LocalDate,
        frequency: RecurringFrequency = RecurringFrequency.MONTHLY
    ) = RecurringTransactionEntity(
        id = id,
        userId = userId,
        accountId = 10L,
        categoryId = 20L,
        transactionTypeId = 2,
        title = "Préstamo MiBanco",
        amount = BigDecimal("138.00"),
        currency = "PEN",
        frequency = frequency,
        intervalValue = 1,
        startDate = nextDate,
        nextExecutionDate = nextDate,
        active = true
    )

    @Test
    fun `processDueForUser exits after single query when nothing is due`() {
        val repo: RecurringTransactionRepository = mockk()
        val recService: RecurringTransactionService = mockk()
        val service = RecurringAutoExecutionService(repo, recService)
        val today = LocalDate.of(2026, 12, 5)

        every { repo.findByUserIdAndActiveTrueAndNextExecutionDateLessThanEqual(1L, today) } returns emptyList()

        val executed = service.processDueForUser(1L, today)

        assertEquals(0, executed)
        verify(exactly = 1) { repo.findByUserIdAndActiveTrueAndNextExecutionDateLessThanEqual(1L, today) }
        verify(exactly = 0) { recService.executeSingleSlot(any(), any()) }
    }

    @Test
    fun `processDueForUser catches up multiple overdue slots safely and stops when caught up`() {
        val repo: RecurringTransactionRepository = mockk()
        val recService: RecurringTransactionService = mockk()
        val service = RecurringAutoExecutionService(repo, recService)
        val today = LocalDate.of(2026, 12, 5)

        val item = sampleRecurring(id = 7L, userId = 1L, nextDate = LocalDate.of(2026, 12, 4), frequency = RecurringFrequency.DAILY)

        every { repo.findByUserIdAndActiveTrueAndNextExecutionDateLessThanEqual(1L, today) } answers {
            if (!item.nextExecutionDate.isAfter(today)) listOf(item) else emptyList()
        }
        every { recService.executeSingleSlot(7L, any()) } answers {
            val slotDate = secondArg<LocalDate>()
            item.nextExecutionDate = slotDate.plusDays(1)
            true
        }

        val executed = service.processDueForUser(1L, today)

        assertEquals(2, executed)
        verify(exactly = 1) { recService.executeSingleSlot(7L, LocalDate.of(2026, 12, 4)) }
        verify(exactly = 1) { recService.executeSingleSlot(7L, LocalDate.of(2026, 12, 5)) }
        assertEquals(LocalDate.of(2026, 12, 6), item.nextExecutionDate)
    }

    @Test
    fun `processDueForUser does not loop or throw when slot is already claimed or errors`() {
        val repo: RecurringTransactionRepository = mockk()
        val recService: RecurringTransactionService = mockk()
        val service = RecurringAutoExecutionService(repo, recService)
        val today = LocalDate.of(2026, 12, 5)

        val claimed = sampleRecurring(id = 8L, userId = 1L, nextDate = today)
        val failing = sampleRecurring(id = 9L, userId = 1L, nextDate = today)

        every { repo.findByUserIdAndActiveTrueAndNextExecutionDateLessThanEqual(1L, today) } returns listOf(claimed, failing)
        every { recService.executeSingleSlot(8L, today) } returns false
        every { recService.executeSingleSlot(9L, today) } throws IllegalStateException("Transient DB error")

        val executed = service.processDueForUser(1L, today)

        assertEquals(0, executed)
        verify(exactly = 1) { recService.executeSingleSlot(8L, today) }
        verify(exactly = 1) { recService.executeSingleSlot(9L, today) }
    }

    @Test
    fun `scheduler triggers catch-up on startup and before upcoming reminders`() {
        val autoService: RecurringAutoExecutionService = mockk()
        val alertService: AlertEvaluationService = mockk()
        val scheduler = RecurringScheduler(autoService, alertService)

        every { autoService.processAllDue(any()) } returns 1
        every { alertService.evaluateAllUsers(any()) } returns 2

        scheduler.catchUpOnStartup()
        scheduler.processDueRecurrences()
        scheduler.sendUpcomingReminders()

        verify(exactly = 3) { autoService.processAllDue(any()) }
        verify(exactly = 1) { alertService.evaluateAllUsers(any()) }
    }
}
