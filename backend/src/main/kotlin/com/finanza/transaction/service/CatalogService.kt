package com.finanza.transaction.service

import com.finanza.transaction.dto.PaymentMethodDto
import com.finanza.transaction.dto.TransactionTypeDto
import com.finanza.transaction.repository.PaymentMethodRepository
import com.finanza.transaction.repository.TransactionTypeRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * Servicio de lectura de catálogos de tipos de transacción y métodos de pago.
 */
@Service
class CatalogService(
    private val paymentMethodRepository: PaymentMethodRepository,
    private val transactionTypeRepository: TransactionTypeRepository
) {

    @Transactional(readOnly = true)
    fun listPaymentMethods(): List<PaymentMethodDto> =
        paymentMethodRepository.findByActiveTrueOrderByIdAsc().map {
            PaymentMethodDto(
                id = requireNotNull(it.id),
                code = it.code,
                name = it.name
            )
        }

    @Transactional(readOnly = true)
    fun listTransactionTypes(): List<TransactionTypeDto> =
        transactionTypeRepository.findAll().sortedBy { it.id }.map {
            TransactionTypeDto(
                id = it.id,
                code = it.code.name,
                name = it.name,
                balanceSign = it.balanceSign.toInt(),
                countsInIncomeExpense = it.countsInIncomeExpense
            )
        }
}
