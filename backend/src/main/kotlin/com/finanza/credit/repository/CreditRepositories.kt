package com.finanza.credit.repository

import com.finanza.credit.entity.CardPurchaseStatus
import com.finanza.credit.entity.CreditCardEntity
import com.finanza.credit.entity.CreditCardPaymentEntity
import com.finanza.credit.entity.CreditCardPurchaseEntity
import com.finanza.credit.entity.CreditCardStatus
import com.finanza.credit.entity.LoanEntity
import com.finanza.credit.entity.LoanPaymentEntity
import com.finanza.credit.entity.LoanStatus
import org.springframework.data.jpa.repository.JpaRepository

interface LoanRepository : JpaRepository<LoanEntity, Long> {
    fun findByUserIdOrderByStatusAscNextPaymentDateAsc(userId: Long): List<LoanEntity>
    fun findByUserIdAndStatusOrderByNextPaymentDateAsc(userId: Long, status: LoanStatus): List<LoanEntity>
    fun findByIdAndUserId(id: Long, userId: Long): LoanEntity?
}

interface LoanPaymentRepository : JpaRepository<LoanPaymentEntity, Long> {
    fun findByLoanIdOrderByPaidAtDesc(loanId: Long): List<LoanPaymentEntity>
    fun findByLoanIdInOrderByPaidAtDesc(loanIds: Collection<Long>): List<LoanPaymentEntity>
}

interface CreditCardRepository : JpaRepository<CreditCardEntity, Long> {
    fun findByUserIdOrderByStatusAscNameAsc(userId: Long): List<CreditCardEntity>
    fun findByUserIdAndStatusOrderByNameAsc(userId: Long, status: CreditCardStatus): List<CreditCardEntity>
    fun findByIdAndUserId(id: Long, userId: Long): CreditCardEntity?
}

interface CreditCardPurchaseRepository : JpaRepository<CreditCardPurchaseEntity, Long> {
    fun findByCardIdOrderByStatusAscPurchaseDateDescIdDesc(cardId: Long): List<CreditCardPurchaseEntity>
    fun findByCardIdInOrderByStatusAscPurchaseDateDescIdDesc(cardIds: Collection<Long>): List<CreditCardPurchaseEntity>
    fun findByCardIdAndStatusOrderByPurchaseDateAscIdAsc(cardId: Long, status: CardPurchaseStatus): List<CreditCardPurchaseEntity>
}

interface CreditCardPaymentRepository : JpaRepository<CreditCardPaymentEntity, Long> {
    fun findByCardIdOrderByPaidAtDesc(cardId: Long): List<CreditCardPaymentEntity>
    fun findByCardIdInOrderByPaidAtDesc(cardIds: Collection<Long>): List<CreditCardPaymentEntity>
}
