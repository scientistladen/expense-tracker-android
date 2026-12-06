package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.util.DateUtils
import com.example.ui.components.AddEditCategoryDialog
import com.example.ui.components.AddEditExpenseDialog
import com.example.ui.components.AddEditSubcategoryDialog
import com.example.ui.components.EditIncomeDialog
import com.example.ui.components.MonthPickerDialog
import com.example.ui.theme.ElegantDarkBg
import com.example.ui.theme.ElegantDarkSurface
import com.example.ui.theme.ElegantOnPrimary
import com.example.ui.theme.ElegantPrimary
import com.example.ui.theme.ElegantPrimaryContainer
import com.example.ui.theme.ElegantTextMuted
import com.example.ui.theme.ElegantTextPrimary
import com.example.ui.theme.ElegantTextSecondary
import com.example.ui.theme.ExpenseRose
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.ExpenseTrackerViewModel
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: ExpenseTrackerViewModel,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showMenu by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val formatter = remember { NumberFormat.getNumberInstance(Locale.US) }

    LaunchedEffect(uiState.message) {
        val msg = uiState.message
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    // Return to Expenses tab on back press from secondary tabs
    BackHandler(enabled = uiState.selectedTab != AppTab.EXPENSES) {
        viewModel.onTabSelected(AppTab.EXPENSES)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("main_screen"),
        containerColor = ElegantDarkBg,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Finance Tracker",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp,
                                fontSize = 17.sp
                            ),
                            color = ElegantTextPrimary
                        )
                        Text(
                            text = when (uiState.selectedTab) {
                                AppTab.SETTINGS -> "ACCOUNT & SETTINGS"
                                else -> uiState.selectedMonthLabel.uppercase()
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.2.sp,
                                fontSize = 8.5.sp
                            ),
                            color = ElegantTextMuted
                        )
                    }
                },
                actions = {
                    if (uiState.selectedTab != AppTab.SETTINGS) {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier.testTag("menu_more_button")
                        ) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "Menu Options",
                                tint = ElegantTextSecondary
                            )
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            containerColor = ElegantDarkSurface,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Edit Month Income", color = ElegantTextPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Default.TrendingUp, contentDescription = null, tint = ElegantPrimary)
                                },
                                onClick = {
                                    showMenu = false
                                    viewModel.openEditIncomeDialog()
                                },
                                modifier = Modifier.testTag("menu_edit_income_item")
                            )
                            val hasExpenses = uiState.expenses.isNotEmpty()
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "Delete Month Expenses",
                                        color = if (hasExpenses) ExpenseRose else ElegantTextMuted
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.DeleteSweep,
                                        contentDescription = null,
                                        tint = if (hasExpenses) ExpenseRose else ElegantTextMuted
                                    )
                                },
                                enabled = hasExpenses,
                                onClick = {
                                    showMenu = false
                                    viewModel.openDeleteAllConfirmDialog()
                                },
                                modifier = Modifier.testTag("menu_delete_all_expenses_item")
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = ElegantDarkBg
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = ElegantDarkSurface,
                tonalElevation = 0.dp,
                modifier = Modifier.testTag("bottom_navigation_bar")
            ) {
                val navColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = ElegantPrimary,
                    selectedTextColor = ElegantPrimary,
                    indicatorColor = ElegantPrimaryContainer,
                    unselectedIconColor = ElegantTextSecondary,
                    unselectedTextColor = ElegantTextSecondary
                )

                NavigationBarItem(
                    selected = uiState.selectedTab == AppTab.EXPENSES,
                    onClick = { viewModel.onTabSelected(AppTab.EXPENSES) },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.FormatListNumbered,
                            contentDescription = "Expenses"
                        )
                    },
                    label = {
                        Text(
                            text = "Expenses",
                            fontSize = 11.5.sp,
                            fontWeight = if (uiState.selectedTab == AppTab.EXPENSES) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = navColors,
                    modifier = Modifier.testTag("nav_tab_expenses")
                )

                NavigationBarItem(
                    selected = uiState.selectedTab == AppTab.TRACKING,
                    onClick = { viewModel.onTabSelected(AppTab.TRACKING) },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Calculate,
                            contentDescription = "Tracking"
                        )
                    },
                    label = {
                        Text(
                            text = "Tracking",
                            fontSize = 11.5.sp,
                            fontWeight = if (uiState.selectedTab == AppTab.TRACKING) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = navColors,
                    modifier = Modifier.testTag("nav_tab_tracking")
                )

                NavigationBarItem(
                    selected = uiState.selectedTab == AppTab.SETTINGS,
                    onClick = { viewModel.onTabSelected(AppTab.SETTINGS) },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings"
                        )
                    },
                    label = {
                        Text(
                            text = "Settings",
                            fontSize = 11.5.sp,
                            fontWeight = if (uiState.selectedTab == AppTab.SETTINGS) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = navColors,
                    modifier = Modifier.testTag("nav_tab_settings")
                )
            }
        },
        floatingActionButton = {
            if (uiState.selectedTab != AppTab.SETTINGS) {
                ExtendedFloatingActionButton(
                    onClick = viewModel::openAddExpenseDialog,
                    containerColor = ElegantPrimary,
                    contentColor = ElegantOnPrimary,
                    shape = RoundedCornerShape(16.dp),
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 0.dp,
                        pressedElevation = 0.dp,
                        focusedElevation = 0.dp,
                        hoveredElevation = 0.dp
                    ),
                    icon = { Icon(Icons.Default.Add, contentDescription = null, tint = ElegantOnPrimary) },
                    text = {
                        Text(
                            "Add Expense",
                            fontWeight = FontWeight.Bold,
                            color = ElegantOnPrimary,
                            fontSize = 13.5.sp
                        )
                    },
                    modifier = Modifier.testTag("add_expense_fab")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(ElegantDarkBg)
        ) {
            if (uiState.isSyncingMigration) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = ElegantPrimary,
                    trackColor = ElegantDarkSurface
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                when (uiState.selectedTab) {
                    AppTab.EXPENSES -> {
                        ExpenseListScreen(
                            uiState = uiState,
                            onPreviousMonth = viewModel::goToPreviousMonth,
                            onNextMonth = viewModel::goToNextMonth,
                            onOpenMonthPicker = viewModel::openMonthPicker,
                            onJumpToCurrentMonth = viewModel::goToCurrentMonth,
                            onStatusToggle = viewModel::toggleExpenseStatus,
                            onEditExpense = viewModel::openEditExpenseDialog,
                            onDeleteExpense = viewModel::openDeleteConfirmDialog,
                            onFilterSelected = viewModel::onFilterSelected,
                            onCategoryFilterSelected = viewModel::onCategoryFilterSelected,
                            onSearchQueryChanged = viewModel::onSearchQueryChanged,
                            onMarkAllPaid = { viewModel.setAllExpensesPaidStatus(true) },
                            onMarkAllPending = { viewModel.setAllExpensesPaidStatus(false) },
                            onAddNewExpense = viewModel::openAddExpenseDialog,
                            onEditIncomeClick = viewModel::openEditIncomeDialog
                        )
                    }

                    AppTab.TRACKING -> {
                        LiveTrackingScreen(
                            uiState = uiState,
                            onPreviousMonth = viewModel::goToPreviousMonth,
                            onNextMonth = viewModel::goToNextMonth,
                            onOpenMonthPicker = viewModel::openMonthPicker,
                            onJumpToCurrentMonth = viewModel::goToCurrentMonth,
                            onStatusToggle = viewModel::toggleExpenseStatus
                        )
                    }

                    AppTab.SETTINGS -> {
                        SettingsScreen(
                            accountDisplayName = uiState.accountDisplayName,
                            accountEmail = uiState.accountEmail,
                            isSyncingCloud = uiState.isSyncingMigration,
                            categoryItems = uiState.settingsCategoryItems,
                            onSignOutClick = viewModel::openSignOutConfirmDialog,
                            onAddCategory = viewModel::openAddCategoryDialog,
                            onEditCategory = viewModel::openEditCategoryDialog,
                            onToggleCategoryActive = viewModel::toggleCategoryActive,
                            onDeleteCategory = viewModel::openDeleteCategoryDialog,
                            onAddSubcategory = viewModel::openAddSubcategoryDialog,
                            onEditSubcategory = viewModel::openEditSubcategoryDialog,
                            onToggleSubcategoryActive = viewModel::toggleSubcategoryActive,
                            onDeleteSubcategory = viewModel::openDeleteSubcategoryDialog
                        )
                    }
                }
            }
        }
    }

    // --- Dialogs ---

    // 1. Add / Edit Daily Expense Dialog
    if (uiState.isAddExpenseDialogOpen || uiState.expenseToEdit != null) {
        AddEditExpenseDialog(
            expenseToEdit = uiState.expenseToEdit,
            categories = uiState.categories,
            subcategories = uiState.subcategories,
            defaultDateKey = DateUtils.defaultDateKeyForMonth(uiState.selectedYearMonth),
            onDismiss = {
                if (uiState.isAddExpenseDialogOpen) viewModel.closeAddExpenseDialog()
                if (uiState.expenseToEdit != null) viewModel.closeEditExpenseDialog()
            },
            onSave = { name, taka, comment, paid, dateKey, categoryId, subcategoryId ->
                val editItem = uiState.expenseToEdit
                if (editItem != null) {
                    viewModel.updateExpense(editItem.id, name, taka, comment, paid, dateKey, categoryId, subcategoryId)
                } else {
                    viewModel.addExpense(name, taka, comment, paid, dateKey, categoryId, subcategoryId)
                }
            }
        )
    }

    // 2. Edit Month Income Dialog
    if (uiState.isEditIncomeDialogOpen) {
        EditIncomeDialog(
            currentIncome = uiState.totalIncome,
            monthLabel = uiState.selectedMonthLabel,
            onDismiss = { viewModel.closeEditIncomeDialog() },
            onSaveIncome = { newIncome -> viewModel.updateIncome(newIncome) }
        )
    }

    // 3. Month Picker Dialog
    if (uiState.isMonthPickerOpen) {
        MonthPickerDialog(
            selectedYearMonth = uiState.selectedYearMonth,
            onDismiss = { viewModel.closeMonthPicker() },
            onMonthSelected = { ym -> viewModel.selectMonth(ym) },
            onJumpToCurrentMonth = { viewModel.goToCurrentMonth() }
        )
    }

    // 4. Add / Edit Category Dialog (Settings)
    if (uiState.isAddCategoryDialogOpen || uiState.categoryToEdit != null) {
        AddEditCategoryDialog(
            categoryToEdit = uiState.categoryToEdit,
            onDismiss = {
                if (uiState.isAddCategoryDialogOpen) viewModel.closeAddCategoryDialog()
                if (uiState.categoryToEdit != null) viewModel.closeEditCategoryDialog()
            },
            onSave = { name, colorHex, iconKey, initialServices ->
                val editCat = uiState.categoryToEdit
                if (editCat != null) {
                    viewModel.updateCategory(editCat, name, colorHex, iconKey)
                } else {
                    viewModel.addCategory(name, colorHex, iconKey, initialServices)
                }
            }
        )
    }

    // 4b. Add / Edit Service (Subcategory) Dialog (Settings)
    if (uiState.parentCategoryForNewSubcategory != null || uiState.subcategoryToEdit != null) {
        val editSub = uiState.subcategoryToEdit
        val parentCat = uiState.parentCategoryForNewSubcategory
            ?: editSub?.let { uiState.categoryMap[it.categoryId] }
        AddEditSubcategoryDialog(
            parentCategory = parentCat,
            subcategoryToEdit = editSub,
            onDismiss = {
                if (uiState.parentCategoryForNewSubcategory != null) viewModel.closeAddSubcategoryDialog()
                if (uiState.subcategoryToEdit != null) viewModel.closeEditSubcategoryDialog()
            },
            onSave = { name ->
                if (editSub != null) {
                    viewModel.updateSubcategory(editSub, name)
                } else if (parentCat != null) {
                    viewModel.addSubcategory(parentCat.id, name)
                }
            }
        )
    }

    // 5. Delete Single Expense Confirmation Dialog
    uiState.expenseToDelete?.let { expense ->
        AlertDialog(
            onDismissRequest = { viewModel.closeDeleteConfirmDialog() },
            title = { Text("Delete Expense", color = ElegantTextPrimary) },
            text = {
                Text(
                    "Are you sure you want to delete \"${expense.name}\" (৳ ${formatter.format(expense.taka)})? This cannot be undone.",
                    color = ElegantTextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.deleteExpense(expense.id) },
                    modifier = Modifier.testTag("confirm_delete_button")
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.closeDeleteConfirmDialog() }) {
                    Text("Cancel", color = ElegantTextSecondary)
                }
            },
            containerColor = ElegantDarkSurface,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // 6. Delete Month Expenses Confirmation Dialog
    if (uiState.isDeleteAllConfirmDialogOpen) {
        AlertDialog(
            onDismissRequest = { viewModel.closeDeleteAllConfirmDialog() },
            title = { Text("Delete Month Expenses", color = ElegantTextPrimary) },
            text = {
                Text(
                    "Delete all ${uiState.totalCount} expense(s) in ${uiState.selectedMonthLabel}? Your Total Income for this month will remain unchanged.",
                    color = ElegantTextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.deleteAllExpensesForCurrentMonth() },
                    modifier = Modifier.testTag("confirm_delete_all_button")
                ) {
                    Text("Delete All", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.closeDeleteAllConfirmDialog() }) {
                    Text("Cancel", color = ElegantTextSecondary)
                }
            },
            containerColor = ElegantDarkSurface,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // 7. Delete Category Confirmation Dialog
    uiState.categoryToDelete?.let { category ->
        AlertDialog(
            onDismissRequest = { viewModel.closeDeleteCategoryDialog() },
            title = { Text("Delete Category", color = ElegantTextPrimary) },
            text = {
                Text(
                    "Delete \"${category.name}\" and its services? Existing expenses under this category will stay in your monthly records as Uncategorized.",
                    color = ElegantTextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.deleteCategory(category.id) },
                    modifier = Modifier.testTag("confirm_delete_category_button")
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.closeDeleteCategoryDialog() }) {
                    Text("Cancel", color = ElegantTextSecondary)
                }
            },
            containerColor = ElegantDarkSurface,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // 8. Delete Service (Subcategory) Confirmation Dialog
    uiState.subcategoryToDelete?.let { subcategory ->
        AlertDialog(
            onDismissRequest = { viewModel.closeDeleteSubcategoryDialog() },
            title = { Text("Delete Service", color = ElegantTextPrimary) },
            text = {
                Text(
                    "Delete \"${subcategory.name}\"? Existing expenses using this service will remain intact.",
                    color = ElegantTextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.deleteSubcategory(subcategory.id) },
                    modifier = Modifier.testTag("confirm_delete_subcategory_button")
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.closeDeleteSubcategoryDialog() }) {
                    Text("Cancel", color = ElegantTextSecondary)
                }
            },
            containerColor = ElegantDarkSurface,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // 9. Sign Out Confirmation Dialog
    if (uiState.isSignOutConfirmDialogOpen) {
        AlertDialog(
            onDismissRequest = { viewModel.closeSignOutConfirmDialog() },
            title = { Text("Sign Out", color = ElegantTextPrimary) },
            text = {
                Text(
                    "Sign out of ${uiState.accountEmail.ifBlank { "your Google account" }}? Your data stays safely backed up in the cloud.",
                    color = ElegantTextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.closeSignOutConfirmDialog()
                        onSignOut()
                    },
                    modifier = Modifier.testTag("confirm_sign_out_button")
                ) {
                    Text("Sign Out", color = ExpenseRose, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.closeSignOutConfirmDialog() }) {
                    Text("Cancel", color = ElegantTextSecondary)
                }
            },
            containerColor = ElegantDarkSurface,
            shape = RoundedCornerShape(20.dp)
        )
    }
}
