package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CategoryModel
import com.example.data.model.ExpenseModel
import com.example.data.model.SubcategoryModel
import com.example.data.model.UserProfile
import com.example.data.repository.FinanceDataSource
import com.example.data.repository.MigrationOutcome
import com.example.data.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

/**
 * ViewModel scoped to the signed-in [currentUserId] managing cloud-synced monthly income,
 * daily expenses, categories, services, and background UI state preparation for smooth scrolling.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ExpenseTrackerViewModel(
    private val currentUserId: String,
    private val accountDisplayName: String,
    private val accountEmail: String,
    private val repository: FinanceDataSource
) : ViewModel() {

    private data class FilterState(
        val selectedTab: AppTab = AppTab.EXPENSES,
        val selectedFilter: ExpenseFilter = ExpenseFilter.ALL,
        val selectedCategoryFilterId: String? = null,
        val searchQuery: String = ""
    )

    private data class DialogState(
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
        val isSyncingMigration: Boolean = false,
        val message: String? = null
    )

    private data class CloudSnapshot(
        val profile: UserProfile?,
        val categories: List<CategoryModel>,
        val subcategories: List<SubcategoryModel>,
        val expenses: List<ExpenseModel>,
        val totalIncome: Int
    )

    private val _selectedYearMonth = MutableStateFlow(DateUtils.currentYearMonth())
    private val _filterState = MutableStateFlow(FilterState())
    private val _dialogState = MutableStateFlow(DialogState())

    private val monthExpensesFlow = _selectedYearMonth.flatMapLatest { ym ->
        repository.observeExpensesForMonth(currentUserId, ym)
    }

    private val monthIncomeFlow = _selectedYearMonth.flatMapLatest { ym ->
        repository.observeIncomeForMonth(currentUserId, ym)
    }

    init {
        viewModelScope.launch {
            repository.syncErrors.collect { errMsg ->
                _dialogState.update { it.copy(message = errMsg) }
            }
        }
        viewModelScope.launch {
            _dialogState.update { it.copy(isSyncingMigration = true) }
            val result = repository.ensureInitializedAndMigrateLocalData(
                userId = currentUserId,
                displayName = accountDisplayName,
                email = accountEmail
            )
            result.fold(
                onSuccess = { outcome ->
                    val statusMsg = when (outcome) {
                        is MigrationOutcome.UploadedLocalData -> {
                            if (outcome.expenseCount > 0 || outcome.incomeMonthCount > 0) {
                                "Backed up ${outcome.expenseCount} expense(s) & ${outcome.incomeMonthCount} month(s) to cloud."
                            } else {
                                null
                            }
                        }
                        MigrationOutcome.CloudRestored -> "Restored your saved data from the cloud."
                        MigrationOutcome.AlreadyMigrated,
                        MigrationOutcome.SeededDefaults -> null
                    }
                    _dialogState.update { it.copy(isSyncingMigration = false, message = statusMsg ?: it.message) }
                },
                onFailure = { error ->
                    _dialogState.update {
                        it.copy(
                            isSyncingMigration = false,
                            message = error.localizedMessage ?: "Cloud sync setup failed."
                        )
                    }
                }
            )
        }
    }

    private val cloudDataFlow = combine(
        repository.observeUserProfile(currentUserId),
        repository.observeCategories(currentUserId),
        repository.observeSubcategories(currentUserId),
        monthExpensesFlow,
        monthIncomeFlow
    ) { profile, categories, subcategories, expenses, totalIncome ->
        CloudSnapshot(
            profile = profile,
            categories = categories,
            subcategories = subcategories,
            expenses = expenses,
            totalIncome = totalIncome
        )
    }

    val uiState: StateFlow<ExpenseUiState> = combine(
        _selectedYearMonth,
        cloudDataFlow,
        _filterState,
        _dialogState
    ) { yearMonth, cloud, filters, dialogs ->
        buildExpenseUiState(
            userId = currentUserId,
            fallbackDisplayName = accountDisplayName,
            fallbackEmail = accountEmail,
            yearMonth = yearMonth,
            profile = cloud.profile,
            categories = cloud.categories,
            subcategories = cloud.subcategories,
            expenses = cloud.expenses,
            totalIncome = cloud.totalIncome,
            selectedTab = filters.selectedTab,
            selectedFilter = filters.selectedFilter,
            selectedCategoryFilterId = filters.selectedCategoryFilterId,
            searchQuery = filters.searchQuery,
            isAddExpenseDialogOpen = dialogs.isAddExpenseDialogOpen,
            expenseToEdit = dialogs.expenseToEdit,
            isEditIncomeDialogOpen = dialogs.isEditIncomeDialogOpen,
            isDeleteAllConfirmDialogOpen = dialogs.isDeleteAllConfirmDialogOpen,
            isMonthPickerOpen = dialogs.isMonthPickerOpen,
            isAddCategoryDialogOpen = dialogs.isAddCategoryDialogOpen,
            categoryToEdit = dialogs.categoryToEdit,
            categoryToDelete = dialogs.categoryToDelete,
            parentCategoryForNewSubcategory = dialogs.parentCategoryForNewSubcategory,
            subcategoryToEdit = dialogs.subcategoryToEdit,
            subcategoryToDelete = dialogs.subcategoryToDelete,
            expenseToDelete = dialogs.expenseToDelete,
            isSignOutConfirmDialogOpen = dialogs.isSignOutConfirmDialogOpen,
            isSyncingMigration = dialogs.isSyncingMigration,
            message = dialogs.message
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ExpenseUiState(
                userId = currentUserId,
                accountDisplayName = accountDisplayName,
                accountEmail = accountEmail,
                isSyncingMigration = true
            )
        )

    // --- Navigation & Month Selection ---

    fun onTabSelected(tab: AppTab) {
        _filterState.update { it.copy(selectedTab = tab) }
    }

    fun selectMonth(yearMonth: Int) {
        _selectedYearMonth.value = yearMonth
        _dialogState.update { it.copy(isMonthPickerOpen = false) }
    }

    fun goToPreviousMonth() {
        _selectedYearMonth.update { DateUtils.shiftYearMonth(it, -1) }
    }

    fun goToNextMonth() {
        _selectedYearMonth.update { DateUtils.shiftYearMonth(it, 1) }
    }

    fun goToCurrentMonth() {
        _selectedYearMonth.value = DateUtils.currentYearMonth()
        _dialogState.update { it.copy(isMonthPickerOpen = false) }
    }

    // --- Filters & Search ---

    fun onFilterSelected(filter: ExpenseFilter) {
        _filterState.update { it.copy(selectedFilter = filter) }
    }

    fun onCategoryFilterSelected(categoryId: String?) {
        _filterState.update { it.copy(selectedCategoryFilterId = categoryId) }
    }

    fun onSearchQueryChanged(query: String) {
        _filterState.update { it.copy(searchQuery = query) }
    }

    // --- Dialog Open / Close ---

    fun openAddExpenseDialog() {
        _dialogState.update { it.copy(isAddExpenseDialogOpen = true, expenseToEdit = null) }
    }

    fun closeAddExpenseDialog() {
        _dialogState.update { it.copy(isAddExpenseDialogOpen = false) }
    }

    fun openEditExpenseDialog(expense: ExpenseModel) {
        _dialogState.update { it.copy(expenseToEdit = expense, isAddExpenseDialogOpen = false) }
    }

    fun closeEditExpenseDialog() {
        _dialogState.update { it.copy(expenseToEdit = null) }
    }

    fun openEditIncomeDialog() {
        _dialogState.update { it.copy(isEditIncomeDialogOpen = true) }
    }

    fun closeEditIncomeDialog() {
        _dialogState.update { it.copy(isEditIncomeDialogOpen = false) }
    }

    fun openDeleteConfirmDialog(expense: ExpenseModel) {
        _dialogState.update { it.copy(expenseToDelete = expense) }
    }

    fun closeDeleteConfirmDialog() {
        _dialogState.update { it.copy(expenseToDelete = null) }
    }

    fun openDeleteAllConfirmDialog() {
        _dialogState.update { it.copy(isDeleteAllConfirmDialogOpen = true) }
    }

    fun closeDeleteAllConfirmDialog() {
        _dialogState.update { it.copy(isDeleteAllConfirmDialogOpen = false) }
    }

    fun openMonthPicker() {
        _dialogState.update { it.copy(isMonthPickerOpen = true) }
    }

    fun closeMonthPicker() {
        _dialogState.update { it.copy(isMonthPickerOpen = false) }
    }

    fun openAddCategoryDialog() {
        _dialogState.update { it.copy(isAddCategoryDialogOpen = true, categoryToEdit = null) }
    }

    fun closeAddCategoryDialog() {
        _dialogState.update { it.copy(isAddCategoryDialogOpen = false) }
    }

    fun openEditCategoryDialog(category: CategoryModel) {
        _dialogState.update { it.copy(categoryToEdit = category, isAddCategoryDialogOpen = false) }
    }

    fun closeEditCategoryDialog() {
        _dialogState.update { it.copy(categoryToEdit = null) }
    }

    fun openDeleteCategoryDialog(category: CategoryModel) {
        _dialogState.update { it.copy(categoryToDelete = category) }
    }

    fun closeDeleteCategoryDialog() {
        _dialogState.update { it.copy(categoryToDelete = null) }
    }

    fun openAddSubcategoryDialog(parentCategory: CategoryModel) {
        _dialogState.update {
            it.copy(
                parentCategoryForNewSubcategory = parentCategory,
                subcategoryToEdit = null
            )
        }
    }

    fun closeAddSubcategoryDialog() {
        _dialogState.update { it.copy(parentCategoryForNewSubcategory = null) }
    }

    fun openEditSubcategoryDialog(subcategory: SubcategoryModel) {
        _dialogState.update {
            it.copy(
                subcategoryToEdit = subcategory,
                parentCategoryForNewSubcategory = null
            )
        }
    }

    fun closeEditSubcategoryDialog() {
        _dialogState.update { it.copy(subcategoryToEdit = null) }
    }

    fun openDeleteSubcategoryDialog(subcategory: SubcategoryModel) {
        _dialogState.update { it.copy(subcategoryToDelete = subcategory) }
    }

    fun closeDeleteSubcategoryDialog() {
        _dialogState.update { it.copy(subcategoryToDelete = null) }
    }

    fun openSignOutConfirmDialog() {
        _dialogState.update { it.copy(isSignOutConfirmDialogOpen = true) }
    }

    fun closeSignOutConfirmDialog() {
        _dialogState.update { it.copy(isSignOutConfirmDialogOpen = false) }
    }

    // --- Expense Operations ---

    fun toggleExpenseStatus(expenseId: String, paid: Boolean) {
        viewModelScope.launch {
            repository.updateExpenseStatus(currentUserId, expenseId, paid).onFailure { err ->
                _dialogState.update { it.copy(message = err.localizedMessage) }
            }
        }
    }

    fun setAllExpensesPaidStatus(paid: Boolean) {
        val ym = _selectedYearMonth.value
        viewModelScope.launch {
            repository.updateAllStatusForMonth(currentUserId, ym, paid).onFailure { err ->
                _dialogState.update { it.copy(message = err.localizedMessage) }
            }
        }
    }

    fun addExpense(
        name: String,
        taka: Int,
        comment: String,
        paid: Boolean,
        dateKey: Int,
        categoryId: String?,
        subcategoryId: String? = null
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.insertExpense(
                userId = currentUserId,
                name = name,
                taka = taka,
                comment = comment,
                paid = paid,
                dateKey = dateKey,
                categoryId = categoryId,
                subcategoryId = subcategoryId
            ).onSuccess {
                val entryMonth = DateUtils.yearMonthFromDateKey(dateKey)
                if (_selectedYearMonth.value != entryMonth) {
                    _selectedYearMonth.value = entryMonth
                }
                _dialogState.update { it.copy(isAddExpenseDialogOpen = false) }
            }.onFailure { err ->
                _dialogState.update { it.copy(message = err.localizedMessage) }
            }
        }
    }

    fun updateExpense(
        id: String,
        name: String,
        taka: Int,
        comment: String,
        paid: Boolean,
        dateKey: Int,
        categoryId: String?,
        subcategoryId: String? = null
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.updateExpense(
                userId = currentUserId,
                id = id,
                name = name,
                taka = taka,
                comment = comment,
                paid = paid,
                dateKey = dateKey,
                categoryId = categoryId,
                subcategoryId = subcategoryId
            ).onSuccess {
                val entryMonth = DateUtils.yearMonthFromDateKey(dateKey)
                if (_selectedYearMonth.value != entryMonth) {
                    _selectedYearMonth.value = entryMonth
                }
                _dialogState.update { it.copy(expenseToEdit = null) }
            }.onFailure { err ->
                _dialogState.update { it.copy(message = err.localizedMessage) }
            }
        }
    }

    fun deleteExpense(id: String) {
        viewModelScope.launch {
            repository.deleteExpenseById(currentUserId, id).onSuccess {
                _dialogState.update { it.copy(expenseToDelete = null) }
            }.onFailure { err ->
                _dialogState.update { it.copy(expenseToDelete = null, message = err.localizedMessage) }
            }
        }
    }

    fun deleteAllExpensesForCurrentMonth() {
        val ym = _selectedYearMonth.value
        viewModelScope.launch {
            repository.clearExpensesForMonth(currentUserId, ym).onSuccess {
                _dialogState.update { it.copy(isDeleteAllConfirmDialogOpen = false) }
            }.onFailure { err ->
                _dialogState.update {
                    it.copy(isDeleteAllConfirmDialogOpen = false, message = err.localizedMessage)
                }
            }
        }
    }

    // --- Monthly Income Operations ---

    fun updateIncome(newIncome: Int) {
        val ym = _selectedYearMonth.value
        viewModelScope.launch {
            repository.setIncomeForMonth(currentUserId, ym, newIncome).onSuccess {
                _dialogState.update { it.copy(isEditIncomeDialogOpen = false) }
            }.onFailure { err ->
                _dialogState.update { it.copy(message = err.localizedMessage) }
            }
        }
    }

    // --- Category Operations (Settings) ---

    fun addCategory(
        name: String,
        colorHex: Long,
        iconKey: String,
        initialServiceNames: List<String> = emptyList()
    ) {
        if (name.isBlank()) return
        val nextSortOrder = (uiState.value.categories.maxOfOrNull { it.sortOrder } ?: -1) + 1
        viewModelScope.launch {
            repository.insertCategory(
                userId = currentUserId,
                name = name,
                colorHex = colorHex,
                iconKey = iconKey,
                sortOrder = nextSortOrder,
                initialServiceNames = initialServiceNames
            ).onSuccess {
                _dialogState.update { it.copy(isAddCategoryDialogOpen = false) }
            }.onFailure { err ->
                _dialogState.update { it.copy(message = err.localizedMessage) }
            }
        }
    }

    fun updateCategory(category: CategoryModel, newName: String, newColorHex: Long, newIconKey: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            repository.updateCategory(
                userId = currentUserId,
                category = category.copy(
                    name = newName,
                    colorHex = newColorHex,
                    iconKey = newIconKey
                )
            ).onSuccess {
                _dialogState.update { it.copy(categoryToEdit = null) }
            }.onFailure { err ->
                _dialogState.update { it.copy(message = err.localizedMessage) }
            }
        }
    }

    fun toggleCategoryActive(categoryId: String, active: Boolean) {
        viewModelScope.launch {
            repository.updateCategoryActive(currentUserId, categoryId, active).onFailure { err ->
                _dialogState.update { it.copy(message = err.localizedMessage) }
            }
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            repository.deleteCategoryById(currentUserId, categoryId).onSuccess {
                _dialogState.update { it.copy(categoryToDelete = null) }
            }.onFailure { err ->
                _dialogState.update { it.copy(categoryToDelete = null, message = err.localizedMessage) }
            }
        }
    }

    // --- Service / Subcategory Operations (Settings) ---

    fun addSubcategory(categoryId: String, name: String) {
        if (name.isBlank()) return
        val existing = uiState.value.subcategoriesByCategory[categoryId].orEmpty()
        val nextSortOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
        viewModelScope.launch {
            repository.insertSubcategory(
                userId = currentUserId,
                categoryId = categoryId,
                name = name,
                sortOrder = nextSortOrder
            ).onSuccess {
                _dialogState.update { it.copy(parentCategoryForNewSubcategory = null) }
            }.onFailure { err ->
                _dialogState.update { it.copy(message = err.localizedMessage) }
            }
        }
    }

    fun updateSubcategory(subcategory: SubcategoryModel, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            repository.updateSubcategory(currentUserId, subcategory.copy(name = newName))
                .onSuccess {
                    _dialogState.update { it.copy(subcategoryToEdit = null) }
                }.onFailure { err ->
                    _dialogState.update { it.copy(message = err.localizedMessage) }
                }
        }
    }

    fun toggleSubcategoryActive(subcategoryId: String, active: Boolean) {
        viewModelScope.launch {
            repository.updateSubcategoryActive(currentUserId, subcategoryId, active).onFailure { err ->
                _dialogState.update { it.copy(message = err.localizedMessage) }
            }
        }
    }

    fun deleteSubcategory(subcategoryId: String) {
        viewModelScope.launch {
            repository.deleteSubcategoryById(currentUserId, subcategoryId).onSuccess {
                _dialogState.update { it.copy(subcategoryToDelete = null) }
            }.onFailure { err ->
                _dialogState.update { it.copy(subcategoryToDelete = null, message = err.localizedMessage) }
            }
        }
    }

    fun clearMessage() {
        _dialogState.update { it.copy(message = null) }
    }

    companion object {
        private val threadLocalFormatter: ThreadLocal<NumberFormat> =
            ThreadLocal.withInitial { NumberFormat.getNumberInstance(Locale.US) }

        internal fun buildExpenseUiState(
            userId: String,
            fallbackDisplayName: String = "",
            fallbackEmail: String = "",
            yearMonth: Int,
            profile: UserProfile? = null,
            categories: List<CategoryModel>,
            subcategories: List<SubcategoryModel>,
            expenses: List<ExpenseModel>,
            totalIncome: Int,
            selectedTab: AppTab = AppTab.EXPENSES,
            selectedFilter: ExpenseFilter = ExpenseFilter.ALL,
            selectedCategoryFilterId: String? = null,
            searchQuery: String = "",
            isAddExpenseDialogOpen: Boolean = false,
            expenseToEdit: ExpenseModel? = null,
            isEditIncomeDialogOpen: Boolean = false,
            isDeleteAllConfirmDialogOpen: Boolean = false,
            isMonthPickerOpen: Boolean = false,
            isAddCategoryDialogOpen: Boolean = false,
            categoryToEdit: CategoryModel? = null,
            categoryToDelete: CategoryModel? = null,
            parentCategoryForNewSubcategory: CategoryModel? = null,
            subcategoryToEdit: SubcategoryModel? = null,
            subcategoryToDelete: SubcategoryModel? = null,
            expenseToDelete: ExpenseModel? = null,
            isSignOutConfirmDialogOpen: Boolean = false,
            isSyncingMigration: Boolean = false,
            message: String? = null
        ): ExpenseUiState {
            val formatter = threadLocalFormatter.get() ?: NumberFormat.getNumberInstance(Locale.US)
            val categoryMap = categories.associateBy { it.id }
            val subcategoryMap = subcategories.associateBy { it.id }
            val subcategoriesByCategory = subcategories.groupBy { it.categoryId }

            var totalExpense = 0
            var paidCost = 0
            var pendingCost = 0
            var paidCount = 0
            var pendingCount = 0
            var hasUncategorized = false
            val categoryIdsWithExpenses = HashSet<String>()

            expenses.forEach { exp ->
                totalExpense += exp.taka
                if (exp.paid) {
                    paidCost += exp.taka
                    paidCount++
                } else {
                    pendingCost += exp.taka
                    pendingCount++
                }
                val catId = exp.categoryId
                if (catId == null) {
                    hasUncategorized = true
                } else {
                    categoryIdsWithExpenses.add(catId)
                }
            }

            val remaining = totalIncome - totalExpense
            val balance = totalIncome - paidCost
            val paidPercentage = if (totalExpense > 0) (paidCost.toFloat() / totalExpense.toFloat()) else 0f

            val validCategoryFilter = selectedCategoryFilterId?.let { filterId ->
                if (filterId == ExpenseUiState.UNCATEGORIZED_FILTER_ID || categoryMap.containsKey(filterId)) {
                    filterId
                } else {
                    null
                }
            }

            val rowItems = expenses.map { item ->
                val cat = item.categoryId?.let { categoryMap[it] }
                val sub = item.subcategoryId?.let { subcategoryMap[it] }
                ExpenseRowUiItem(
                    expense = item,
                    categoryName = cat?.name ?: "Uncategorized",
                    categoryColorHex = cat?.colorHex ?: 0xFF938F99,
                    categoryIconKey = cat?.iconKey ?: "category",
                    subcategoryName = sub?.name,
                    formattedTaka = "৳ ${formatter.format(item.taka)}",
                    shortDateLabel = DateUtils.formatShortDate(item.dateKey)
                )
            }

            val trimmedQuery = searchQuery.trim()
            val filteredRows = rowItems.filter { row ->
                val item = row.expense
                val matchesStatus = when (selectedFilter) {
                    ExpenseFilter.ALL -> true
                    ExpenseFilter.PENDING -> !item.paid
                    ExpenseFilter.PAID -> item.paid
                }
                val matchesCategory = when (validCategoryFilter) {
                    null -> true
                    ExpenseUiState.UNCATEGORIZED_FILTER_ID -> item.categoryId == null
                    else -> item.categoryId == validCategoryFilter
                }
                val matchesSearch = if (trimmedQuery.isEmpty()) {
                    true
                } else {
                    item.name.contains(trimmedQuery, ignoreCase = true) ||
                        item.comment.contains(trimmedQuery, ignoreCase = true) ||
                        row.categoryName.contains(trimmedQuery, ignoreCase = true) ||
                        (row.subcategoryName?.contains(trimmedQuery, ignoreCase = true) == true) ||
                        item.taka.toString().contains(trimmedQuery)
                }
                matchesStatus && matchesCategory && matchesSearch
            }

            val dailySections = filteredRows
                .groupBy { it.expense.dateKey }
                .entries
                .sortedByDescending { it.key }
                .map { (dateKey, dayItems) ->
                    val dayTotal = dayItems.sumOf { it.expense.taka }
                    DailyExpenseSection(
                        dateKey = dateKey,
                        dateLabel = DateUtils.formatDateHeader(dateKey),
                        dayTotal = dayTotal,
                        formattedDayTotal = "৳ ${formatter.format(dayTotal)}",
                        items = dayItems.sortedWith(
                            compareByDescending<ExpenseRowUiItem> {
                                it.expense.createdAt?.toDate()?.time ?: 0L
                            }.thenByDescending { it.expense.id }
                        )
                    )
                }

            val grandTotal = totalExpense.coerceAtLeast(1)
            val categoryBreakdowns = if (expenses.isEmpty()) {
                emptyList()
            } else {
                expenses
                    .groupBy { it.categoryId }
                    .map { (catId, items) ->
                        val category = catId?.let { categoryMap[it] }
                        val total = items.sumOf { it.taka }
                        val paid = items.filter { it.paid }.sumOf { it.taka }
                        val pending = items.filter { !it.paid }.sumOf { it.taka }
                        CategoryBreakdownItem(
                            categoryId = catId,
                            categoryName = category?.name ?: "Uncategorized",
                            colorHex = category?.colorHex ?: 0xFF938F99,
                            iconKey = category?.iconKey ?: "category",
                            totalAmount = total,
                            formattedTotalAmount = "৳ ${formatter.format(total)}",
                            paidAmount = paid,
                            pendingAmount = pending,
                            count = items.size,
                            sharePercentage = total.toFloat() / grandTotal.toFloat()
                        )
                    }
                    .sortedByDescending { it.totalAmount }
            }

            val categoryFilterChips = categories
                .filter { it.active || categoryIdsWithExpenses.contains(it.id) }
                .map { cat ->
                    CategoryFilterChipItem(
                        id = cat.id,
                        name = cat.name,
                        colorHex = cat.colorHex,
                        iconKey = cat.iconKey
                    )
                }

            val settingsCategoryItems = categories.map { category ->
                SettingsCategoryItem(
                    category = category,
                    services = subcategoriesByCategory[category.id].orEmpty()
                )
            }

            return ExpenseUiState(
                userId = userId,
                accountDisplayName = profile?.displayName?.ifBlank { fallbackDisplayName } ?: fallbackDisplayName,
                accountEmail = profile?.email?.ifBlank { fallbackEmail } ?: fallbackEmail,
                userProfile = profile,
                isSyncingMigration = isSyncingMigration,
                selectedYearMonth = yearMonth,
                selectedMonthLabel = DateUtils.formatMonthYear(yearMonth),
                selectedShortMonthLabel = DateUtils.formatShortMonth(yearMonth),
                isCurrentMonth = yearMonth == DateUtils.currentYearMonth(),
                expenses = expenses,
                trackingExpenses = rowItems,
                dailySections = dailySections,
                categoryBreakdowns = categoryBreakdowns,
                categoryFilterChips = categoryFilterChips,
                hasUncategorizedExpenses = hasUncategorized,
                categories = categories,
                subcategories = subcategories,
                settingsCategoryItems = settingsCategoryItems,
                categoryMap = categoryMap,
                subcategoriesByCategory = subcategoriesByCategory,
                totalIncome = totalIncome,
                totalExpense = totalExpense,
                remaining = remaining,
                pendingCost = pendingCost,
                paidCost = paidCost,
                balance = balance,
                totalCount = expenses.size,
                pendingCount = pendingCount,
                paidCount = paidCount,
                paidPercentage = paidPercentage,
                selectedTab = selectedTab,
                selectedFilter = selectedFilter,
                selectedCategoryFilterId = validCategoryFilter,
                searchQuery = searchQuery,
                isAddExpenseDialogOpen = isAddExpenseDialogOpen,
                expenseToEdit = expenseToEdit,
                isEditIncomeDialogOpen = isEditIncomeDialogOpen,
                isDeleteAllConfirmDialogOpen = isDeleteAllConfirmDialogOpen,
                isMonthPickerOpen = isMonthPickerOpen,
                isAddCategoryDialogOpen = isAddCategoryDialogOpen,
                categoryToEdit = categoryToEdit,
                categoryToDelete = categoryToDelete,
                parentCategoryForNewSubcategory = parentCategoryForNewSubcategory,
                subcategoryToEdit = subcategoryToEdit,
                subcategoryToDelete = subcategoryToDelete,
                expenseToDelete = expenseToDelete,
                isSignOutConfirmDialogOpen = isSignOutConfirmDialogOpen,
                message = message
            )
        }
    }
}
