package com.finanza.transaction.dto

data class PaymentMethodDto(
    val id: Short,
    val code: String,
    val name: String
)

data class TransactionTypeDto(
    val id: Short,
    val code: String,
    val name: String,
    val balanceSign: Int,
    val countsInIncomeExpense: Boolean
)
