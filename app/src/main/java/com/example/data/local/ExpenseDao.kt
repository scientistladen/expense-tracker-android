package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for month-scoped daily expense operations.
 */
@Dao
interface ExpenseDao {

    @Query("SELECT * FROM expenses WHERE yearMonth = :yearMonth ORDER BY dateKey DESC, id DESC")
    fun getExpensesForMonth(yearMonth: Int): Flow<List<ExpenseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(expenses: List<ExpenseEntity>)

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Delete
    suspend fun deleteExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpenseById(id: Long)

    @Query("UPDATE expenses SET isPaid = :isPaid WHERE id = :id")
    suspend fun updateExpenseStatus(id: Long, isPaid: Boolean)

    @Query("UPDATE expenses SET isPaid = :isPaid WHERE yearMonth = :yearMonth")
    suspend fun updateAllStatusForMonth(yearMonth: Int, isPaid: Boolean)

    @Query("DELETE FROM expenses WHERE yearMonth = :yearMonth")
    suspend fun clearExpensesForMonth(yearMonth: Int)

    @Query("SELECT COUNT(*) FROM expenses WHERE yearMonth = :yearMonth")
    suspend fun getCountForMonth(yearMonth: Int): Int

    @Query("SELECT * FROM expenses ORDER BY dateKey DESC, id DESC")
    suspend fun getAllExpensesOnce(): List<ExpenseEntity>
}
