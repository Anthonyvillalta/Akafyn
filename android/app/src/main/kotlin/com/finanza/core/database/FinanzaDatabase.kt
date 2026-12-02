package com.finanza.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.finanza.core.database.dao.AccountDao
import com.finanza.core.database.dao.BudgetDao
import com.finanza.core.database.dao.CategoryDao
import com.finanza.core.database.dao.NotificationDao
import com.finanza.core.database.dao.SavingsGoalDao
import com.finanza.core.database.dao.TransactionDao
import com.finanza.core.database.entity.AccountRoomEntity
import com.finanza.core.database.entity.BudgetRoomEntity
import com.finanza.core.database.entity.CategoryRoomEntity
import com.finanza.core.database.entity.NotificationRoomEntity
import com.finanza.core.database.entity.SavingsGoalRoomEntity
import com.finanza.core.database.entity.TransactionRoomEntity

@Database(
    entities = [
        AccountRoomEntity::class,
        CategoryRoomEntity::class,
        TransactionRoomEntity::class,
        BudgetRoomEntity::class,
        SavingsGoalRoomEntity::class,
        NotificationRoomEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(BigDecimalTypeConverter::class)
abstract class FinanzaDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun notificationDao(): NotificationDao

    suspend fun clearAllUserCaches() {
        accountDao().clearAll()
        categoryDao().clearAll()
        transactionDao().clearAll()
        budgetDao().clearAll()
        savingsGoalDao().clearAll()
        notificationDao().clearAll()
    }
}
