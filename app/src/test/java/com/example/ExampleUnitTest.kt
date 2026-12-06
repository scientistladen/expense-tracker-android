package com.example

import com.example.data.model.CategoryModel
import com.example.data.model.ExpenseModel
import com.example.data.model.SubcategoryModel
import com.example.data.model.UserProfile
import com.example.data.repository.FinanceDataSource
import com.example.data.repository.MigrationOutcome
import com.example.data.util.DateUtils
import com.example.ui.viewmodel.ExpenseTrackerViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying monthly income/expense isolation, daily date grouping,
 * category & subcategory management, and DateUtils conversions with cloud domain models.
 */
class ExampleUnitTest {

  @Test
  fun dateUtils_monthShiftAndUtcRoundTrip_isAccurate() {
    assertEquals(202701, DateUtils.shiftYearMonth(202612, 1))
    assertEquals(202512, DateUtils.shiftYearMonth(202601, -1))
    assertEquals(202612, DateUtils.yearMonthFromDateKey(20261205))

    val millis = DateUtils.dateKeyToUtcMillis(20261205)
    assertEquals(20261205, DateUtils.utcMillisToDateKey(millis))
  }

  @Test
  fun monthlySeparation_dailyGrouping_andSubcategoryServices_workAccurately() = runBlocking {
    val uid = "user_test_1"
    val repository = FakeFinanceDataSource()

    // Fresh month starts empty with 0 income
    assertTrue(repository.observeExpensesForMonth(uid, 202612).first().isEmpty())
    assertEquals(0, repository.observeIncomeForMonth(uid, 202612).first())

    // Add categories & services in Settings
    val foodCatId = repository.insertCategory(uid, "Food", 0xFFF2B8B5, "restaurant", 0).getOrThrow()
    val rentCatId = repository.insertCategory(uid, "Rent", 0xFFD0BCFF, "home", 1).getOrThrow()
    val lunchServiceId = repository.insertSubcategory(uid, foodCatId, "Lunch", 0).getOrThrow()
    val breakfastServiceId = repository.insertSubcategory(uid, foodCatId, "Breakfast", 1).getOrThrow()
    val houseRentServiceId = repository.insertSubcategory(uid, rentCatId, "House Rent", 0).getOrThrow()

    // Set separate incomes for Dec 2026 and Jan 2027
    repository.setIncomeForMonth(uid, 202612, 30000)
    repository.setIncomeForMonth(uid, 202701, 35000)

    // Add daily expenses linked to categories & services
    repository.insertExpense(uid, "Breakfast", 150, "", true, 20261205, foodCatId, breakfastServiceId)
    repository.insertExpense(uid, "Lunch", 350, "", false, 20261205, foodCatId, lunchServiceId)
    repository.insertExpense(uid, "House Rent", 8000, "", true, 20261201, rentCatId, houseRentServiceId)
    repository.insertExpense(uid, "January Rent", 8500, "", false, 20270101, rentCatId, houseRentServiceId)

    val decExpenses = repository.observeExpensesForMonth(uid, 202612).first()
    val janExpenses = repository.observeExpensesForMonth(uid, 202701).first()
    val categories = repository.observeCategories(uid).first()
    val subcategories = repository.observeSubcategories(uid).first()

    assertEquals(3, decExpenses.size)
    assertEquals(1, janExpenses.size)
    assertEquals(30000, repository.observeIncomeForMonth(uid, 202612).first())
    assertEquals(35000, repository.observeIncomeForMonth(uid, 202701).first())
    assertEquals(2, subcategories.count { it.categoryId == foodCatId })

    // Verify daily grouping, precomputed UI row items, category breakdown, and settings grouping
    val decState = ExpenseTrackerViewModel.buildExpenseUiState(
      userId = uid,
      yearMonth = 202612,
      categories = categories,
      subcategories = subcategories,
      expenses = decExpenses,
      totalIncome = 30000
    )

    assertEquals(2, decState.dailySections.size)
    assertEquals(20261205, decState.dailySections[0].dateKey)
    assertEquals(500, decState.dailySections[0].dayTotal)
    assertEquals("৳ 500", decState.dailySections[0].formattedDayTotal)
    assertEquals("Lunch", decState.subcategoriesByCategory[foodCatId]?.firstOrNull { it.id == lunchServiceId }?.name)
    assertEquals(2, decState.settingsCategoryItems.size)
    assertEquals(3, decState.trackingExpenses.size)

    assertEquals(2, decState.categoryBreakdowns.size)
    assertEquals("Rent", decState.categoryBreakdowns[0].categoryName)
    assertEquals(8000, decState.categoryBreakdowns[0].totalAmount)
    assertEquals("৳ 8,000", decState.categoryBreakdowns[0].formattedTotalAmount)

    // Deleting Lunch service keeps Lunch expense intact with null subcategoryId
    repository.deleteSubcategoryById(uid, lunchServiceId)
    val decAfterSubDelete = repository.observeExpensesForMonth(uid, 202612).first()
    assertNull(decAfterSubDelete.first { it.name == "Lunch" }.subcategoryId)
    assertEquals(foodCatId, decAfterSubDelete.first { it.name == "Lunch" }.categoryId)

    // Deleting Food category keeps expenses as Uncategorized & cascades subcategories
    repository.deleteCategoryById(uid, foodCatId)
    val decAfterCatDelete = repository.observeExpensesForMonth(uid, 202612).first()
    assertEquals(3, decAfterCatDelete.size)
    assertNull(decAfterCatDelete.first { it.name == "Lunch" }.categoryId)
    assertEquals(0, repository.observeSubcategories(uid).first().count { it.categoryId == foodCatId })

    // Clearing Dec 2026 expenses preserves Dec income and Jan 2027 data
    repository.clearExpensesForMonth(uid, 202612)
    assertTrue(repository.observeExpensesForMonth(uid, 202612).first().isEmpty())
    assertEquals(30000, repository.observeIncomeForMonth(uid, 202612).first())
    assertEquals(1, repository.observeExpensesForMonth(uid, 202701).first().size)
  }

  private class FakeFinanceDataSource : FinanceDataSource {
    private val profiles = MutableStateFlow<Map<String, UserProfile>>(emptyMap())
    private val categories = MutableStateFlow<List<Pair<String, CategoryModel>>>(emptyList())
    private val subcategories = MutableStateFlow<List<Pair<String, SubcategoryModel>>>(emptyList())
    private val expenses = MutableStateFlow<List<Pair<String, ExpenseModel>>>(emptyList())
    private val incomes = MutableStateFlow<Map<Pair<String, Int>, Int>>(emptyMap())
    private var idSeq = 1

    override fun observeUserProfile(userId: String): Flow<UserProfile?> =
      profiles.map { it[userId] }

    override fun observeCategories(userId: String): Flow<List<CategoryModel>> =
      categories.map { list ->
        list.filter { it.first == userId }.map { it.second }.sortedBy { it.sortOrder }
      }

    override fun observeSubcategories(userId: String): Flow<List<SubcategoryModel>> =
      subcategories.map { list ->
        list.filter { it.first == userId }.map { it.second }.sortedBy { it.sortOrder }
      }

    override fun observeExpensesForMonth(userId: String, yearMonth: Int): Flow<List<ExpenseModel>> =
      expenses.map { list ->
        list.filter { it.first == userId && it.second.yearMonth == yearMonth }
          .map { it.second }
          .sortedWith(compareByDescending<ExpenseModel> { it.dateKey }.thenByDescending { it.id })
      }

    override fun observeIncomeForMonth(userId: String, yearMonth: Int): Flow<Int> =
      incomes.map { it[userId to yearMonth] ?: 0 }

    override suspend fun ensureInitializedAndMigrateLocalData(
      userId: String,
      displayName: String,
      email: String
    ): Result<MigrationOutcome> {
      profiles.value = profiles.value + (
        userId to UserProfile(
          id = userId,
          userId = userId,
          displayName = displayName,
          email = email,
          localMigrated = true
        )
      )
      return Result.success(MigrationOutcome.AlreadyMigrated)
    }

    override suspend fun insertExpense(
      userId: String,
      name: String,
      taka: Int,
      comment: String,
      paid: Boolean,
      dateKey: Int,
      categoryId: String?,
      subcategoryId: String?
    ): Result<String> {
      val id = "exp_${idSeq++}"
      val model = ExpenseModel(
        id = id,
        name = name.trim(),
        taka = taka,
        comment = comment.trim(),
        paid = paid,
        dateKey = dateKey,
        yearMonth = DateUtils.yearMonthFromDateKey(dateKey),
        categoryId = categoryId,
        subcategoryId = subcategoryId
      )
      expenses.value = expenses.value + (userId to model)
      return Result.success(id)
    }

    override suspend fun updateExpense(
      userId: String,
      id: String,
      name: String,
      taka: Int,
      comment: String,
      paid: Boolean,
      dateKey: Int,
      categoryId: String?,
      subcategoryId: String?
    ): Result<Unit> {
      expenses.value = expenses.value.map { (uid, exp) ->
        if (uid == userId && exp.id == id) {
          uid to exp.copy(
            name = name.trim(),
            taka = taka,
            comment = comment.trim(),
            paid = paid,
            dateKey = dateKey,
            yearMonth = DateUtils.yearMonthFromDateKey(dateKey),
            categoryId = categoryId,
            subcategoryId = subcategoryId
          )
        } else {
          uid to exp
        }
      }
      return Result.success(Unit)
    }

    override suspend fun updateExpenseStatus(userId: String, id: String, paid: Boolean): Result<Unit> {
      expenses.value = expenses.value.map { (uid, exp) ->
        if (uid == userId && exp.id == id) uid to exp.copy(paid = paid) else uid to exp
      }
      return Result.success(Unit)
    }

    override suspend fun updateAllStatusForMonth(userId: String, yearMonth: Int, paid: Boolean): Result<Unit> {
      expenses.value = expenses.value.map { (uid, exp) ->
        if (uid == userId && exp.yearMonth == yearMonth) uid to exp.copy(paid = paid) else uid to exp
      }
      return Result.success(Unit)
    }

    override suspend fun deleteExpenseById(userId: String, id: String): Result<Unit> {
      expenses.value = expenses.value.filterNot { it.first == userId && it.second.id == id }
      return Result.success(Unit)
    }

    override suspend fun clearExpensesForMonth(userId: String, yearMonth: Int): Result<Unit> {
      expenses.value = expenses.value.filterNot { it.first == userId && it.second.yearMonth == yearMonth }
      return Result.success(Unit)
    }

    override suspend fun setIncomeForMonth(userId: String, yearMonth: Int, income: Int): Result<Unit> {
      incomes.value = incomes.value + ((userId to yearMonth) to income)
      return Result.success(Unit)
    }

    override suspend fun insertCategory(
      userId: String,
      name: String,
      colorHex: Long,
      iconKey: String,
      sortOrder: Int,
      initialServiceNames: List<String>
    ): Result<String> {
      val catId = "cat_${idSeq++}"
      categories.value = categories.value + (
        userId to CategoryModel(
          id = catId,
          name = name.trim(),
          colorHex = colorHex,
          iconKey = iconKey,
          active = true,
          sortOrder = sortOrder
        )
      )
      initialServiceNames.forEachIndexed { index, svc ->
        insertSubcategory(userId, catId, svc, index)
      }
      return Result.success(catId)
    }

    override suspend fun updateCategory(userId: String, category: CategoryModel): Result<Unit> {
      categories.value = categories.value.map { (uid, cat) ->
        if (uid == userId && cat.id == category.id) uid to category else uid to cat
      }
      return Result.success(Unit)
    }

    override suspend fun updateCategoryActive(userId: String, id: String, active: Boolean): Result<Unit> {
      categories.value = categories.value.map { (uid, cat) ->
        if (uid == userId && cat.id == id) uid to cat.copy(active = active) else uid to cat
      }
      return Result.success(Unit)
    }

    override suspend fun deleteCategoryById(userId: String, id: String): Result<Unit> {
      categories.value = categories.value.filterNot { it.first == userId && it.second.id == id }
      subcategories.value = subcategories.value.filterNot { it.first == userId && it.second.categoryId == id }
      expenses.value = expenses.value.map { (uid, exp) ->
        if (uid == userId && exp.categoryId == id) {
          uid to exp.copy(categoryId = null, subcategoryId = null)
        } else {
          uid to exp
        }
      }
      return Result.success(Unit)
    }

    override suspend fun insertSubcategory(
      userId: String,
      categoryId: String,
      name: String,
      sortOrder: Int
    ): Result<String> {
      val subId = "sub_${idSeq++}"
      subcategories.value = subcategories.value + (
        userId to SubcategoryModel(
          id = subId,
          categoryId = categoryId,
          name = name.trim(),
          active = true,
          sortOrder = sortOrder
        )
      )
      return Result.success(subId)
    }

    override suspend fun updateSubcategory(userId: String, subcategory: SubcategoryModel): Result<Unit> {
      subcategories.value = subcategories.value.map { (uid, sub) ->
        if (uid == userId && sub.id == subcategory.id) uid to subcategory else uid to sub
      }
      return Result.success(Unit)
    }

    override suspend fun updateSubcategoryActive(userId: String, id: String, active: Boolean): Result<Unit> {
      subcategories.value = subcategories.value.map { (uid, sub) ->
        if (uid == userId && sub.id == id) uid to sub.copy(active = active) else uid to sub
      }
      return Result.success(Unit)
    }

    override suspend fun deleteSubcategoryById(userId: String, id: String): Result<Unit> {
      subcategories.value = subcategories.value.filterNot { it.first == userId && it.second.id == id }
      expenses.value = expenses.value.map { (uid, exp) ->
        if (uid == userId && exp.subcategoryId == id) uid to exp.copy(subcategoryId = null) else uid to exp
      }
      return Result.success(Unit)
    }
  }
}
