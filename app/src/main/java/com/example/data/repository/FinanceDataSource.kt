package com.example.data.repository

import com.example.data.model.CategoryModel
import com.example.data.model.ExpenseModel
import com.example.data.model.SubcategoryModel
import com.example.data.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

sealed class MigrationOutcome {
    data object AlreadyMigrated : MigrationOutcome()
    data object CloudRestored : MigrationOutcome()
    data class UploadedLocalData(val expenseCount: Int, val incomeMonthCount: Int) : MigrationOutcome()
    data object SeededDefaults : MigrationOutcome()
}

interface FinanceDataSource {
    val syncErrors: Flow<String> get() = emptyFlow()

    fun observeUserProfile(userId: String): Flow<UserProfile?>
    fun observeCategories(userId: String): Flow<List<CategoryModel>>
    fun observeSubcategories(userId: String): Flow<List<SubcategoryModel>>
    fun observeExpensesForMonth(userId: String, yearMonth: Int): Flow<List<ExpenseModel>>
    fun observeIncomeForMonth(userId: String, yearMonth: Int): Flow<Int>

    suspend fun ensureInitializedAndMigrateLocalData(
        userId: String,
        displayName: String,
        email: String
    ): Result<MigrationOutcome>

    suspend fun insertExpense(
        userId: String,
        name: String,
        taka: Int,
        comment: String,
        paid: Boolean,
        dateKey: Int,
        categoryId: String?,
        subcategoryId: String? = null
    ): Result<String>

    suspend fun updateExpense(
        userId: String,
        id: String,
        name: String,
        taka: Int,
        comment: String,
        paid: Boolean,
        dateKey: Int,
        categoryId: String?,
        subcategoryId: String? = null
    ): Result<Unit>

    suspend fun updateExpenseStatus(userId: String, id: String, paid: Boolean): Result<Unit>
    suspend fun updateAllStatusForMonth(userId: String, yearMonth: Int, paid: Boolean): Result<Unit>
    suspend fun deleteExpenseById(userId: String, id: String): Result<Unit>
    suspend fun clearExpensesForMonth(userId: String, yearMonth: Int): Result<Unit>

    suspend fun setIncomeForMonth(userId: String, yearMonth: Int, income: Int): Result<Unit>

    suspend fun insertCategory(
        userId: String,
        name: String,
        colorHex: Long,
        iconKey: String,
        sortOrder: Int,
        initialServiceNames: List<String> = emptyList()
    ): Result<String>

    suspend fun updateCategory(userId: String, category: CategoryModel): Result<Unit>
    suspend fun updateCategoryActive(userId: String, id: String, active: Boolean): Result<Unit>
    suspend fun deleteCategoryById(userId: String, id: String): Result<Unit>

    suspend fun insertSubcategory(
        userId: String,
        categoryId: String,
        name: String,
        sortOrder: Int
    ): Result<String>

    suspend fun updateSubcategory(userId: String, subcategory: SubcategoryModel): Result<Unit>
    suspend fun updateSubcategoryActive(userId: String, id: String, active: Boolean): Result<Unit>
    suspend fun deleteSubcategoryById(userId: String, id: String): Result<Unit>
}
