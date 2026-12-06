package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for per-month income persistence.
 */
@Dao
interface MonthlyIncomeDao {

    @Query("SELECT * FROM monthly_income WHERE yearMonth = :yearMonth LIMIT 1")
    fun getIncomeForMonth(yearMonth: Int): Flow<MonthlyIncomeEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setIncomeForMonth(income: MonthlyIncomeEntity)

    @Query("DELETE FROM monthly_income WHERE yearMonth = :yearMonth")
    suspend fun clearIncomeForMonth(yearMonth: Int)

    @Query("SELECT * FROM monthly_income")
    suspend fun getAllIncomesOnce(): List<MonthlyIncomeEntity>
}
