package com.finanza.common.idempotency

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import java.time.Instant

interface IdempotencyRepository : JpaRepository<IdempotencyEntity, Long> {
    fun findByUserIdAndIdempotencyKey(userId: Long, idempotencyKey: String): IdempotencyEntity?

    @Modifying
    @Query("DELETE FROM IdempotencyEntity i WHERE i.expiresAt < :cutoff")
    fun deleteExpired(cutoff: Instant): Int
}
