package com.finanza.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.math.BigDecimal

@Entity(tableName = "accounts")
data class AccountRoomEntity(
    @PrimaryKey val id: Long,
    val name: String,
    val accountType: String,
    val institutionName: String?,
    val currency: String,
    val initialBalance: BigDecimal,
    val currentBalance: BigDecimal,
    val allowNegative: Boolean,
    val colorHex: String,
    val iconName: String,
    val status: String,
    val updatedAt: String
)

@Entity(tableName = "categories")
data class CategoryRoomEntity(
    @PrimaryKey val id: Long,
    val name: String,
    val flowType: String,
    val iconName: String,
    val colorHex: String,
    val isSystem: Boolean,
    val active: Boolean
)

@Entity(tableName = "transactions")
data class TransactionRoomEntity(
    @PrimaryKey val id: Long,
    val referenceCode: String,
    val typeCode: String,
    val typeName: String,
    val balanceSign: Int,
    val accountId: Long,
    val accountName: String,
    val categoryId: Long?,
    val categoryName: String?,
    val categoryColorHex: String?,
    val categoryIconName: String?,
    val paymentMethodId: Short?,
    val paymentMethodName: String?,
    val amount: BigDecimal,
    val currency: String,
    val baseAmount: BigDecimal,
    val description: String,
    val sourceOrMerchant: String?,
    val notes: String?,
    val hasReceipt: Boolean,
    val transactionDate: String,
    val status: String
)

@Entity(tableName = "budgets")
data class BudgetRoomEntity(
    @PrimaryKey val id: Long,
    val name: String,
    val categoryId: Long?,
    val categoryName: String?,
    val periodType: String,
    val budgetedAmount: BigDecimal,
    val spentAmount: BigDecimal,
    val remainingAmount: BigDecimal,
    val percentageUsed: BigDecimal,
    val alertLevel: String,
    val currency: String,
    val startDate: String,
    val endDate: String,
    val status: String
)

@Entity(tableName = "savings_goals")
data class SavingsGoalRoomEntity(
    @PrimaryKey val id: Long,
    val name: String,
    val linkedAccountId: Long?,
    val linkedAccountName: String?,
    val targetAmount: BigDecimal,
    val currentAmount: BigDecimal,
    val remainingAmount: BigDecimal,
    val progressPercentage: BigDecimal,
    val currency: String,
    val targetDate: String?,
    val iconName: String,
    val colorHex: String,
    val status: String
)

@Entity(tableName = "notifications")
data class NotificationRoomEntity(
    @PrimaryKey val id: Long,
    val notificationType: String,
    val title: String,
    val body: String,
    val referenceEntity: String?,
    val referenceId: Long?,
    val isRead: Boolean,
    val createdAt: String
)
