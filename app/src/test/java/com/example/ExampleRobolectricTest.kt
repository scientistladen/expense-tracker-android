package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.ExpenseEntity
import com.example.data.repository.ExpenseRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun read_string_from_context() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Expense Tracker", appName)
    }

    @Test
    fun test_empty_start_and_clear_all_preserves_income() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val repository = ExpenseRepository(
                expenseDao = db.expenseDao(),
                monthlyIncomeDao = db.monthlyIncomeDao(),
                categoryDao = db.categoryDao(),
                subcategoryDao = db.subcategoryDao()
            )

            val ym = 202612
            // Fresh install starts completely empty with 0 income
            assertTrue(repository.getExpensesForMonth(ym).first().isEmpty())
            assertEquals(0, repository.getIncomeForMonth(ym).first())

            // User sets income and adds daily expenses
            repository.setIncomeForMonth(ym, 25000)
            val id1 = repository.insertExpense("Rent", 8000, "Monthly", isPaid = true, dateKey = 20261201, categoryId = null)
            repository.insertExpense("Groceries", 2500, "", isPaid = false, dateKey = 20261205, categoryId = null)
            assertEquals(2, repository.getExpensesForMonth(ym).first().size)

            // Delete individual expense leaves remaining expense
            repository.deleteExpenseById(id1)
            assertEquals(1, repository.getExpensesForMonth(ym).first().size)

            // Clear month expenses removes everything and preserves Total Income
            repository.clearExpensesForMonth(ym)
            assertTrue(repository.getExpensesForMonth(ym).first().isEmpty())
            assertEquals(25000, repository.getIncomeForMonth(ym).first())
        } finally {
            db.close()
        }
    }

    @Test
    fun test_spreadsheet_calculations() {
        val expenses = listOf(
            ExpenseEntity(id = 1, name = "Atiq Inv.", taka = 3050, comment = "", isPaid = false),
            ExpenseEntity(id = 2, name = "Shamol", taka = 500, comment = "", isPaid = false),
            ExpenseEntity(id = 3, name = "Akash", taka = 500, comment = "", isPaid = false),
            ExpenseEntity(id = 4, name = "Khair", taka = 925, comment = "", isPaid = false),
            ExpenseEntity(id = 5, name = "House Rent", taka = 2500, comment = "", isPaid = false),
            ExpenseEntity(id = 6, name = "Store Rent", taka = 1000, comment = "Approx", isPaid = false),
            ExpenseEntity(id = 7, name = "Office Meal", taka = 1725, comment = "Approx", isPaid = false),
            ExpenseEntity(id = 8, name = "Al Baraka", taka = 3785, comment = "", isPaid = false),
            ExpenseEntity(id = 9, name = "Home Sent", taka = 0, comment = "", isPaid = false),
            ExpenseEntity(id = 10, name = "Tarun", taka = 500, comment = "", isPaid = false),
            ExpenseEntity(id = 11, name = "Saddam", taka = 200, comment = "", isPaid = false)
        )

        val totalIncome = 18600
        val totalExpense = expenses.sumOf { it.taka }
        val remaining = totalIncome - totalExpense
        val pendingCost = expenses.filter { !it.isPaid }.sumOf { it.taka }
        val paidCost = expenses.filter { it.isPaid }.sumOf { it.taka }
        val balance = totalIncome - paidCost

        // Verify spreadsheet values
        assertEquals(14685, totalExpense)
        assertEquals(3915, remaining)
        assertEquals(14685, pendingCost)
        assertEquals(0, paidCost)
        assertEquals(18600, balance)

        // Simulate paying "House Rent" (2500) and "Office Meal" (1725)
        val updatedExpenses = expenses.map {
            if (it.name == "House Rent" || it.name == "Office Meal") it.copy(isPaid = true) else it
        }

        val updatedPaidCost = updatedExpenses.filter { it.isPaid }.sumOf { it.taka }
        val updatedPendingCost = updatedExpenses.filter { !it.isPaid }.sumOf { it.taka }
        val updatedBalance = totalIncome - updatedPaidCost

        assertEquals(4225, updatedPaidCost) // 2500 + 1725
        assertEquals(10460, updatedPendingCost) // 14685 - 4225
        assertEquals(14375, updatedBalance) // 18600 - 4225
    }
}
