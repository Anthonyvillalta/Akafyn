package com.finanza.transaction.repository

import com.finanza.transaction.entity.PaymentMethodEntity
import com.finanza.transaction.entity.TransactionEntity
import com.finanza.transaction.entity.TransactionStatus
import com.finanza.transaction.entity.TransactionTypeCode
import com.finanza.transaction.entity.TransactionTypeEntity
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Query
import java.math.BigDecimal
import java.time.Instant

interface TransactionTypeRepository : JpaRepository<TransactionTypeEntity, Short> {
    fun findByCode(code: TransactionTypeCode): TransactionTypeEntity?
}

interface PaymentMethodRepository : JpaRepository<PaymentMethodEntity, Short> {
    fun findByActiveTrueOrderByIdAsc(): List<PaymentMethodEntity>
    fun findByCode(code: String): PaymentMethodEntity?
}

interface TransactionRepository : JpaRepository<TransactionEntity, Long>, JpaSpecificationExecutor<TransactionEntity> {

    fun findByIdAndUserId(id: Long, userId: Long): TransactionEntity?

    fun findByTransferIdAndUserId(transferId: Long, userId: Long): List<TransactionEntity>

    fun findByUserIdAndAccountIdOrderByTransactionDateDesc(
        userId: Long,
        accountId: Long,
        pageable: Pageable
    ): Page<TransactionEntity>

    fun findByUserIdAndStatusOrderByTransactionDateAscIdAsc(
        userId: Long,
        status: TransactionStatus
    ): List<TransactionEntity>

    fun findByUserIdAndStatusAndTransactionDateGreaterThanEqualAndTransactionDateLessThanOrderByTransactionDateAscIdAsc(
        userId: Long,
        status: TransactionStatus,
        startDate: Instant,
        endExclusive: Instant
    ): List<TransactionEntity>

    @Query(
        "SELECT COALESCE(SUM(t.baseAmount), 0) FROM TransactionEntity t " +
            "WHERE t.userId = :userId AND t.status = :status " +
            "AND t.transactionTypeId = :typeId " +
            "AND t.transactionDate >= :startDate AND t.transactionDate < :endExclusive"
    )
    fun sumBaseAmountByTypeAndPeriod(
        userId: Long,
        typeId: Short,
        status: TransactionStatus,
        startDate: Instant,
        endExclusive: Instant
    ): BigDecimal

    @Query(
        "SELECT COALESCE(SUM(CASE WHEN tt.balanceSign > 0 THEN t.baseAmount WHEN tt.balanceSign < 0 THEN -t.baseAmount ELSE 0 END), 0) " +
            "FROM TransactionEntity t, TransactionTypeEntity tt " +
            "WHERE t.transactionTypeId = tt.id " +
            "AND t.userId = :userId AND t.status = :status " +
            "AND tt.code NOT IN (:excludedCodes) " +
            "AND t.transactionDate >= :afterExclusive"
    )
    fun sumSignedNonTransferBaseAmountFrom(
        userId: Long,
        status: TransactionStatus,
        excludedCodes: Collection<TransactionTypeCode>,
        afterExclusive: Instant
    ): BigDecimal

    @Query(
        "SELECT COALESCE(SUM(t.amount), 0) FROM TransactionEntity t " +
            "WHERE t.userId = :userId AND t.status = :status " +
            "AND t.transactionTypeId = :expenseTypeId " +
            "AND (:categoryId IS NULL OR t.categoryId = :categoryId) " +
            "AND t.currency = :currency " +
            "AND t.transactionDate >= :startDate AND t.transactionDate < :endExclusive"
    )
    fun sumExpenseAmountForBudget(
        userId: Long,
        expenseTypeId: Short,
        status: TransactionStatus,
        categoryId: Long?,
        currency: String,
        startDate: Instant,
        endExclusive: Instant
    ): BigDecimal
}
