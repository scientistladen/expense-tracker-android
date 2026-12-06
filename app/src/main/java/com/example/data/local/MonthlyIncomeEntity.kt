package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity for persisting Total Income separately for each month (YYYYMM).
 */
@Entity(tableName = "monthly_income")
data class MonthlyIncomeEntity(
    @PrimaryKey
    val yearMonth: Int,
    val totalIncome: Int = 0
)
