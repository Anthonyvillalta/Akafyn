package com.finanza.recurring.repository

import com.finanza.recurring.entity.RecurringExecutionEntity
import com.finanza.recurring.entity.RecurringExecutionStatus
import com.finanza.recurring.entity.RecurringTransactionEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.time.LocalDate

interface RecurringTransactionRepository : JpaRepository<RecurringTransactionEntity, Long> {
    fun findByUserIdOrderByActiveDescNextExecutionDateAsc(userId: Long): List<RecurringTransactionEntity>
    fun findByIdAndUserId(id: Long, userId: Long): RecurringTransactionEntity?
    fun findByActiveTrueAndNextExecutionDateLessThanEqual(date: LocalDate): List<RecurringTransactionEntity>
    fun findByUserIdAndActiveTrueAndNextExecutionDateLessThanEqual(
        userId: Long,
        date: LocalDate
    ): List<RecurringTransactionEntity>
    fun findByActiveTrueAndNextExecutionDateBetween(startDate: LocalDate, endDate: LocalDate): List<RecurringTransactionEntity>
}

interface RecurringExecutionRepository : JpaRepository<RecurringExecutionEntity, Long> {
    fun existsByRecurringTransactionIdAndScheduledDate(recurringTransactionId: Long, scheduledDate: LocalDate): Boolean
    fun existsByRecurringTransactionIdAndExecutionStatus(
        recurringTransactionId: Long,
        executionStatus: RecurringExecutionStatus
    ): Boolean
    @Query(
        "select distinct e.recurringTransactionId from RecurringExecutionEntity e " +
            "where e.recurringTransactionId in :ids and e.executionStatus = :status"
    )
    fun findRecurringIdsByStatus(ids: Collection<Long>, status: RecurringExecutionStatus): Set<Long>
    fun findByRecurringTransactionIdOrderByScheduledDateDesc(recurringTransactionId: Long): List<RecurringExecutionEntity>
}
