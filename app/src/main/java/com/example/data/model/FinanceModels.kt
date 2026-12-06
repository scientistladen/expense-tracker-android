package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.example.data.util.DateUtils
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@Immutable
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val localMigrated: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class CategoryModel(
    @DocumentId val id: String = "",
    val name: String = "",
    val colorHex: Long = 0xFFD0BCFF,
    val iconKey: String = "category",
    val active: Boolean = true,
    val sortOrder: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class SubcategoryModel(
    @DocumentId val id: String = "",
    val categoryId: String = "",
    val name: String = "",
    val active: Boolean = true,
    val sortOrder: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class MonthlyIncomeModel(
    @DocumentId val id: String = "",
    val yearMonth: Int = 0,
    val totalIncome: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class ExpenseModel(
    @DocumentId val id: String = "",
    val name: String = "",
    val taka: Int = 0,
    val comment: String = "",
    val paid: Boolean = false,
    val dateKey: Int = DateUtils.currentDateKey(),
    val yearMonth: Int = DateUtils.yearMonthFromDateKey(dateKey),
    val categoryId: String? = null,
    val subcategoryId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
