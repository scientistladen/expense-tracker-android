package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * User-managed expense category configured from Settings.
 */
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val colorHex: Long = 0xFFD0BCFF,
    val iconKey: String = "category",
    val isActive: Boolean = true,
    val sortOrder: Int = 0
)
