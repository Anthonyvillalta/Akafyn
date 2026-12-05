package com.finanza.personaldebt.repository

import com.finanza.personaldebt.entity.PersonalDebtEntity
import com.finanza.personaldebt.entity.PersonalDebtPaymentEntity
import com.finanza.personaldebt.entity.PersonalDebtStatus
import org.springframework.data.jpa.repository.JpaRepository

interface PersonalDebtRepository : JpaRepository<PersonalDebtEntity, Long> {
    fun findByUserIdOrderByStatusAscDueDateAscCreatedAtDesc(userId: Long): List<PersonalDebtEntity>
    fun findByUserIdAndStatusOrderByDueDateAsc(userId: Long, status: PersonalDebtStatus): List<PersonalDebtEntity>
    fun findByIdAndUserId(id: Long, userId: Long): PersonalDebtEntity?
}

interface PersonalDebtPaymentRepository : JpaRepository<PersonalDebtPaymentEntity, Long> {
    fun findByDebtIdOrderByPaidAtDesc(debtId: Long): List<PersonalDebtPaymentEntity>
    fun findByDebtIdInOrderByPaidAtDesc(debtIds: Collection<Long>): List<PersonalDebtPaymentEntity>
}
