package com.finanza.transaction.repository

import com.finanza.transaction.entity.TransactionEntity
import com.finanza.transaction.entity.TransactionStatus
import jakarta.persistence.criteria.Predicate
import org.springframework.data.jpa.domain.Specification
import java.time.Instant

data class TransactionFilterCriteria(
    val userId: Long,
    val accountId: Long? = null,
    val categoryId: Long? = null,
    val transactionTypeIds: List<Short>? = null,
    val paymentMethodId: Short? = null,
    val status: TransactionStatus? = null,
    val from: Instant? = null,
    val to: Instant? = null,
    val search: String? = null
)

object TransactionSpecifications {

    fun withFilter(criteria: TransactionFilterCriteria): Specification<TransactionEntity> =
        Specification { root, _, cb ->
            val predicates = mutableListOf<Predicate>()
            predicates += cb.equal(root.get<Long>("userId"), criteria.userId)

            criteria.accountId?.let { predicates += cb.equal(root.get<Long>("accountId"), it) }
            criteria.categoryId?.let { predicates += cb.equal(root.get<Long>("categoryId"), it) }
            criteria.paymentMethodId?.let { predicates += cb.equal(root.get<Short>("paymentMethodId"), it) }
            criteria.status?.let { predicates += cb.equal(root.get<TransactionStatus>("status"), it) }

            val typeIds = criteria.transactionTypeIds
            if (!typeIds.isNullOrEmpty()) {
                predicates += root.get<Short>("transactionTypeId").`in`(typeIds)
            }

            criteria.from?.let { predicates += cb.greaterThanOrEqualTo(root.get("transactionDate"), it) }
            criteria.to?.let { predicates += cb.lessThanOrEqualTo(root.get("transactionDate"), it) }

            val term = criteria.search?.trim()?.lowercase()
            if (!term.isNullOrBlank()) {
                val pattern = "%$term%"
                predicates += cb.or(
                    cb.like(cb.lower(root.get("description")), pattern),
                    cb.like(cb.lower(cb.coalesce(root.get("sourceOrMerchant"), "")), pattern),
                    cb.like(cb.lower(cb.coalesce(root.get("notes"), "")), pattern)
                )
            }

            cb.and(*predicates.toTypedArray())
        }
}
