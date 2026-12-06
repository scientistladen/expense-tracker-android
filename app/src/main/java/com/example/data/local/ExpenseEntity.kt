package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.util.DateUtils

/**
 * Entity representing a daily expense entry scoped to a specific date and month.
 */
@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = SubcategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["subcategoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["yearMonth"]),
        Index(value = ["dateKey"]),
        Index(value = ["categoryId"]),
        Index(value = ["subcategoryId"])
    ]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val taka: Int,
    val comment: String = "",
    val isPaid: Boolean = false,
    val dateKey: Int = DateUtils.currentDateKey(),
    val yearMonth: Int = DateUtils.yearMonthFromDateKey(dateKey),
    val categoryId: Long? = null,
    val subcategoryId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)
