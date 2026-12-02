package com.finanza.budget.repository

import com.finanza.budget.entity.BudgetAlertLogEntity
import com.finanza.budget.entity.BudgetEntity
import com.finanza.budget.entity.BudgetStatus
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.time.LocalDate

interface BudgetRepository : JpaRepository<BudgetEntity, Long> {
    fun findByUserIdAndStatusOrderByStartDateDesc(userId: Long, status: BudgetStatus): List<BudgetEntity>
    fun findByUserIdOrderByStartDateDesc(userId: Long): List<BudgetEntity>
    fun findByIdAndUserId(id: Long, userId: Long): BudgetEntity?

    @Query(
        "SELECT b FROM BudgetEntity b WHERE b.userId = :userId AND b.status = :status " +
            "AND b.startDate <= :date AND b.endDate >= :date " +
            "AND (b.categoryId IS NULL OR b.categoryId = :categoryId)"
    )
    fun findMatchingActiveBudgets(
        userId: Long,
        status: BudgetStatus,
        date: LocalDate,
        categoryId: Long?
    ): List<BudgetEntity>
}

interface BudgetAlertLogRepository : JpaRepository<BudgetAlertLogEntity, Long> {
    fun existsByBudgetIdAndThresholdPercent(budgetId: Long, thresholdPercent: Int): Boolean
}
