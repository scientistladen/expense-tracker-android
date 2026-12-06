package com.example.data.repository

import com.example.data.local.CategoryDao
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseDao
import com.example.data.local.ExpenseEntity
import com.example.data.local.MonthlyIncomeDao
import com.example.data.local.MonthlyIncomeEntity
import com.example.data.local.SubcategoryDao
import com.example.data.local.SubcategoryEntity
import com.example.data.util.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Repository layer abstracting month-scoped expenses, monthly income, categories, and category services.
 */
class ExpenseRepository(
    private val expenseDao: ExpenseDao,
    private val monthlyIncomeDao: MonthlyIncomeDao,
    private val categoryDao: CategoryDao,
    private val subcategoryDao: SubcategoryDao
) {

    val allCategories: Flow<List<CategoryEntity>> = categoryDao.getAllCategories()

    val activeCategories: Flow<List<CategoryEntity>> = categoryDao.getActiveCategories()

    val allSubcategories: Flow<List<SubcategoryEntity>> = subcategoryDao.getAllSubcategories()

    fun getExpensesForMonth(yearMonth: Int): Flow<List<ExpenseEntity>> {
        return expenseDao.getExpensesForMonth(yearMonth)
    }

    fun getIncomeForMonth(yearMonth: Int): Flow<Int> {
        return monthlyIncomeDao.getIncomeForMonth(yearMonth).map { setting ->
            setting?.totalIncome ?: 0
        }
    }

    suspend fun insertExpense(
        name: String,
        taka: Int,
        comment: String,
        isPaid: Boolean,
        dateKey: Int,
        categoryId: Long?,
        subcategoryId: Long? = null
    ): Long {
        val entity = ExpenseEntity(
            name = name.trim(),
            taka = taka,
            comment = comment.trim(),
            isPaid = isPaid,
            dateKey = dateKey,
            yearMonth = DateUtils.yearMonthFromDateKey(dateKey),
            categoryId = categoryId,
            subcategoryId = subcategoryId
        )
        return expenseDao.insertExpense(entity)
    }

    suspend fun updateExpense(
        id: Long,
        name: String,
        taka: Int,
        comment: String,
        isPaid: Boolean,
        dateKey: Int,
        categoryId: Long?,
        subcategoryId: Long? = null
    ) {
        val entity = ExpenseEntity(
            id = id,
            name = name.trim(),
            taka = taka,
            comment = comment.trim(),
            isPaid = isPaid,
            dateKey = dateKey,
            yearMonth = DateUtils.yearMonthFromDateKey(dateKey),
            categoryId = categoryId,
            subcategoryId = subcategoryId
        )
        expenseDao.updateExpense(entity)
    }

    suspend fun updateExpenseStatus(id: Long, isPaid: Boolean) {
        expenseDao.updateExpenseStatus(id, isPaid)
    }

    suspend fun updateAllStatusForMonth(yearMonth: Int, isPaid: Boolean) {
        expenseDao.updateAllStatusForMonth(yearMonth, isPaid)
    }

    suspend fun deleteExpenseById(id: Long) {
        expenseDao.deleteExpenseById(id)
    }

    suspend fun clearExpensesForMonth(yearMonth: Int) {
        expenseDao.clearExpensesForMonth(yearMonth)
    }

    suspend fun setIncomeForMonth(yearMonth: Int, income: Int) {
        monthlyIncomeDao.setIncomeForMonth(
            MonthlyIncomeEntity(yearMonth = yearMonth, totalIncome = income)
        )
    }

    suspend fun insertCategory(
        name: String,
        colorHex: Long,
        iconKey: String,
        sortOrder: Int
    ): Long {
        return categoryDao.insertCategory(
            CategoryEntity(
                name = name.trim(),
                colorHex = colorHex,
                iconKey = iconKey,
                isActive = true,
                sortOrder = sortOrder
            )
        )
    }

    suspend fun updateCategory(category: CategoryEntity) {
        categoryDao.updateCategory(category.copy(name = category.name.trim()))
    }

    suspend fun updateCategoryActive(id: Long, isActive: Boolean) {
        categoryDao.updateCategoryActive(id, isActive)
    }

    suspend fun deleteCategoryById(id: Long) {
        categoryDao.deleteCategoryById(id)
    }

    suspend fun insertSubcategory(
        categoryId: Long,
        name: String,
        sortOrder: Int
    ): Long {
        return subcategoryDao.insertSubcategory(
            SubcategoryEntity(
                categoryId = categoryId,
                name = name.trim(),
                isActive = true,
                sortOrder = sortOrder
            )
        )
    }

    suspend fun updateSubcategory(subcategory: SubcategoryEntity) {
        subcategoryDao.updateSubcategory(subcategory.copy(name = subcategory.name.trim()))
    }

    suspend fun updateSubcategoryActive(id: Long, isActive: Boolean) {
        subcategoryDao.updateSubcategoryActive(id, isActive)
    }

    suspend fun deleteSubcategoryById(id: Long) {
        subcategoryDao.deleteSubcategoryById(id)
    }
}
