package com.finanza.account.repository

import com.finanza.account.entity.AccountEntity
import com.finanza.account.entity.AccountStatus
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query

interface AccountRepository : JpaRepository<AccountEntity, Long> {
    fun findByUserIdOrderByStatusAscNameAsc(userId: Long): List<AccountEntity>
    fun findByUserIdAndStatusOrderByNameAsc(userId: Long, status: AccountStatus): List<AccountEntity>
    fun findByIdAndUserId(id: Long, userId: Long): AccountEntity?
    fun existsByUserIdAndNameIgnoreCase(userId: Long, name: String): Boolean
    fun existsByUserIdAndNameIgnoreCaseAndIdNot(userId: Long, name: String, id: Long): Boolean

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM AccountEntity a WHERE a.id = :id AND a.userId = :userId")
    fun findByIdAndUserIdForUpdate(id: Long, userId: Long): AccountEntity?
}
