package com.finanza.savings.repository

import com.finanza.savings.entity.SavingsContributionEntity
import com.finanza.savings.entity.SavingsGoalEntity
import com.finanza.savings.entity.SavingsGoalStatus
import jakarta.persistence.LockModeType
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query

interface SavingsGoalRepository : JpaRepository<SavingsGoalEntity, Long> {
    fun findByUserIdOrderByStatusAscCreatedAtDesc(userId: Long): List<SavingsGoalEntity>
    fun findByUserIdAndStatusOrderByCreatedAtDesc(userId: Long, status: SavingsGoalStatus): List<SavingsGoalEntity>
    fun findByIdAndUserId(id: Long, userId: Long): SavingsGoalEntity?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT g FROM SavingsGoalEntity g WHERE g.id = :id AND g.userId = :userId")
    fun findByIdAndUserIdForUpdate(id: Long, userId: Long): SavingsGoalEntity?
}

interface SavingsContributionRepository : JpaRepository<SavingsContributionEntity, Long> {
    fun findBySavingsGoalIdOrderByContributedAtDesc(savingsGoalId: Long, pageable: Pageable): Page<SavingsContributionEntity>
}
