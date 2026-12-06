package com.example.ui.viewmodel

import androidx.compose.runtime.Immutable
import com.example.data.model.CategoryModel
import com.example.data.model.ExpenseModel
import com.example.data.model.SubcategoryModel
import com.example.data.model.UserProfile
import com.example.data.util.DateUtils

/**
 * Top-level bottom navigation destinations.
 */
enum class AppTab {
    EXPENSES,
    TRACKING,
    SETTINGS
}

/**
 * Payment status filter mode for the Expense list.
 */
enum class ExpenseFilter {
    ALL,
    PENDING,
    PAID
}

/**
 * Pre-resolved immutable UI row for an expense entry, avoiding map lookups and
 * currency formatter allocations during LazyColumn scroll.
 */
@Immutable
data class ExpenseRowUiItem(
    val expense: ExpenseModel,
    val categoryName: String,
    val categoryColorHex: Long,
    val categoryIconKey: String,
    val subcategoryName: String?,
    val formattedTaka: String,
    val shortDateLabel: String
) {
    val categoryAndServiceLabel: String
        get() = if (subcategoryName != null) "$categoryName • $subcategoryName" else categoryName
}

/**
 * Daily group of expenses under a single calendar date header.
 */
@Immutable
data class DailyExpenseSection(
    val dateKey: Int,
    val dateLabel: String,
    val dayTotal: Int,
    val formattedDayTotal: String,
    val items: List<ExpenseRowUiItem>
)

/**
 * Category-level summary for the active month in Tracking.
 */
@Immutable
data class CategoryBreakdownItem(
    val categoryId: String?,
    val categoryName: String,
    val colorHex: Long,
    val iconKey: String,
    val totalAmount: Int,
    val formattedTotalAmount: String,
    val paidAmount: Int,
    val pendingAmount: Int,
    val count: Int,
    val sharePercentage: Float
)

/**
 * Precomputed chip metadata for horizontal category filter scrolling.
 */
@Immutable
data class CategoryFilterChipItem(
    val id: String,
    val name: String,
    val colorHex: Long,
    val iconKey: String
)

/**
 * Pre-grouped Category + its Services list for smooth Settings scrolling.
 */
@Immutable
data class SettingsCategoryItem(
    val category: CategoryModel,
    val services: List<SubcategoryModel>
)

/**
 * Complete immutable UI State representing the signed-in account, active month,
 * precomputed daily sections, category breakdowns, settings items, and dialogs.
 */
@Immutable
data class ExpenseUiState(
    val userId: String = "",
    val accountDisplayName: String = "",
    val accountEmail: String = "",
    val userProfile: UserProfile? = null,
    val isSyncingMigration: Boolean = false,
    val selectedYearMonth: Int = DateUtils.currentYearMonth(),
    val selectedMonthLabel: String = DateUtils.formatMonthYear(DateUtils.currentYearMonth()),
    val selectedShortMonthLabel: String = DateUtils.formatShortMonth(DateUtils.currentYearMonth()),
    val isCurrentMonth: Boolean = true,
    val expenses: List<ExpenseModel> = emptyList(),
    val trackingExpenses: List<ExpenseRowUiItem> = emptyList(),
    val dailySections: List<DailyExpenseSection> = emptyList(),
    val categoryBreakdowns: List<CategoryBreakdownItem> = emptyList(),
    val categoryFilterChips: List<CategoryFilterChipItem> = emptyList(),
    val hasUncategorizedExpenses: Boolean = false,
    val categories: List<CategoryModel> = emptyList(),
    val subcategories: List<SubcategoryModel> = emptyList(),
    val settingsCategoryItems: List<SettingsCategoryItem> = emptyList(),
    val categoryMap: Map<String, CategoryModel> = emptyMap(),
    val subcategoriesByCategory: Map<String, List<SubcategoryModel>> = emptyMap(),
    val totalIncome: Int = 0,
    val totalExpense: Int = 0,
    val remaining: Int = 0,
    val pendingCost: Int = 0,
    val paidCost: Int = 0,
    val balance: Int = 0,
    val totalCount: Int = 0,
    val pendingCount: Int = 0,
    val paidCount: Int = 0,
    val paidPercentage: Float = 0f,
    val selectedTab: AppTab = AppTab.EXPENSES,
    val selectedFilter: ExpenseFilter = ExpenseFilter.ALL,
    val selectedCategoryFilterId: String? = null, // null = All, "__uncategorized__" = Uncategorized, else category doc ID
    val searchQuery: String = "",
    val isAddExpenseDialogOpen: Boolean = false,
    val expenseToEdit: ExpenseModel? = null,
    val isEditIncomeDialogOpen: Boolean = false,
    val isDeleteAllConfirmDialogOpen: Boolean = false,
    val isMonthPickerOpen: Boolean = false,
    val isAddCategoryDialogOpen: Boolean = false,
    val categoryToEdit: CategoryModel? = null,
    val categoryToDelete: CategoryModel? = null,
    val parentCategoryForNewSubcategory: CategoryModel? = null,
    val subcategoryToEdit: SubcategoryModel? = null,
    val subcategoryToDelete: SubcategoryModel? = null,
    val expenseToDelete: ExpenseModel? = null,
    val isSignOutConfirmDialogOpen: Boolean = false,
    val isLoading: Boolean = false,
    val message: String? = null
) {
    companion object {
        const val UNCATEGORIZED_FILTER_ID = "__uncategorized__"
    }
}
