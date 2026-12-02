package com.finanza.transfer.repository

import com.finanza.transfer.entity.TransferEntity
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository

interface TransferRepository : JpaRepository<TransferEntity, Long> {
    fun findByUserIdOrderByTransferDateDesc(userId: Long, pageable: Pageable): Page<TransferEntity>
    fun findByIdAndUserId(id: Long, userId: Long): TransferEntity?
}
