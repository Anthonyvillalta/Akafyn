package com.finanza.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.finanza.core.database.entity.AccountRoomEntity
import com.finanza.core.database.entity.BudgetRoomEntity
import com.finanza.core.database.entity.CategoryRoomEntity
import com.finanza.core.database.entity.NotificationRoomEntity
import com.finanza.core.database.entity.SavingsGoalRoomEntity
import com.finanza.core.database.entity.TransactionRoomEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY status ASC, name ASC")
    fun observeAll(): Flow<List<AccountRoomEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<AccountRoomEntity>)

    @Query("DELETE FROM accounts")
    suspend fun clearAll()
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories WHERE active = 1 ORDER BY isSystem DESC, name ASC")
    fun observeActive(): Flow<List<CategoryRoomEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CategoryRoomEntity>)

    @Query("DELETE FROM categories")
    suspend fun clearAll()
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY transactionDate DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int = 50): Flow<List<TransactionRoomEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<TransactionRoomEntity>)

    @Query("DELETE FROM transactions")
    suspend fun clearAll()
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets WHERE status = 'ACTIVE' ORDER BY startDate DESC")
    fun observeActive(): Flow<List<BudgetRoomEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<BudgetRoomEntity>)

    @Query("DELETE FROM budgets")
    suspend fun clearAll()
}

@Dao
interface SavingsGoalDao {
    @Query("SELECT * FROM savings_goals ORDER BY status ASC, id DESC")
    fun observeAll(): Flow<List<SavingsGoalRoomEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<SavingsGoalRoomEntity>)

    @Query("DELETE FROM savings_goals")
    suspend fun clearAll()
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<NotificationRoomEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<NotificationRoomEntity>)

    @Query("DELETE FROM notifications")
    suspend fun clearAll()
}
