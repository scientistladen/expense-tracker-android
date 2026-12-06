package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ExpenseModel
import com.example.ui.components.CategoryVisuals
import com.example.ui.components.DashboardSummaryCard
import com.example.ui.components.ExpenseItemCard
import com.example.ui.components.MonthSwitcherBar
import com.example.ui.theme.ElegantDarkBg
import com.example.ui.theme.ElegantDarkOutline
import com.example.ui.theme.ElegantDarkSurface
import com.example.ui.theme.ElegantDarkSurfaceVariant
import com.example.ui.theme.ElegantOnPrimary
import com.example.ui.theme.ElegantPrimary
import com.example.ui.theme.ElegantPrimaryContainer
import com.example.ui.theme.ElegantTextMuted
import com.example.ui.theme.ElegantTextPrimary
import com.example.ui.theme.ElegantTextSecondary
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.ExpenseRoseContainer
import com.example.ui.viewmodel.ExpenseFilter
import com.example.ui.viewmodel.ExpenseUiState

/**
 * High-FPS Monthly Daily Expenses Screen with LazyColumn contentType reuse,
 * LazyRow filter strips, and precomputed daily sections.
 */
@Composable
fun ExpenseListScreen(
    uiState: ExpenseUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenMonthPicker: () -> Unit,
    onJumpToCurrentMonth: () -> Unit,
    onStatusToggle: (expenseId: String, paid: Boolean) -> Unit,
    onEditExpense: (ExpenseModel) -> Unit,
    onDeleteExpense: (ExpenseModel) -> Unit,
    onFilterSelected: (ExpenseFilter) -> Unit,
    onCategoryFilterSelected: (String?) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onMarkAllPaid: () -> Unit,
    onMarkAllPending: () -> Unit,
    onAddNewExpense: () -> Unit,
    onEditIncomeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dailySections = uiState.dailySections

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ElegantDarkBg)
            .testTag("expense_lazy_column"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Month Switcher Bar
        item(key = "month_switcher_item", contentType = "month_switcher") {
            MonthSwitcherBar(
                monthLabel = uiState.selectedMonthLabel,
                isCurrentMonth = uiState.isCurrentMonth,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth,
                onMonthClick = onOpenMonthPicker,
                onJumpToCurrentMonth = onJumpToCurrentMonth
            )
        }

        // 2. Hero Dashboard Summary Card (Flat, high-contrast)
        item(key = "dashboard_summary_card_item", contentType = "summary_card") {
            DashboardSummaryCard(
                totalIncome = uiState.totalIncome,
                totalExpense = uiState.totalExpense,
                remaining = uiState.remaining,
                onEditIncomeClick = onEditIncomeClick,
                monthLabel = uiState.selectedShortMonthLabel
            )
        }

        // 3. Search Input Field
        item(key = "search_input_item", contentType = "search_input") {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChanged,
                placeholder = {
                    Text(
                        "Search expenses, category, note...",
                        color = ElegantTextMuted,
                        fontSize = 13.5.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = ElegantTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChanged("") }) {
                            Icon(
                                Icons.Default.Clear,
                                contentDescription = "Clear Search",
                                tint = ElegantTextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = ElegantDarkSurface,
                    focusedContainerColor = ElegantDarkSurface,
                    unfocusedBorderColor = ElegantDarkOutline.copy(alpha = 0.4f),
                    focusedBorderColor = ElegantPrimary,
                    focusedTextColor = ElegantTextPrimary,
                    unfocusedTextColor = ElegantTextPrimary,
                    cursorColor = ElegantPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_search_input")
            )
        }

        // 4. Status Filter Chips & Batch Actions (LazyRow for lightweight measurement)
        item(key = "filter_chips_row_item", contentType = "status_filters") {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item(key = "status_all", contentType = "status_chip") {
                    FilterChip(
                        selected = uiState.selectedFilter == ExpenseFilter.ALL,
                        onClick = { onFilterSelected(ExpenseFilter.ALL) },
                        label = { Text("All (${uiState.totalCount})", fontSize = 12.sp) },
                        shape = RoundedCornerShape(10.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = ElegantDarkSurface,
                            labelColor = ElegantTextSecondary,
                            selectedContainerColor = ElegantDarkSurfaceVariant,
                            selectedLabelColor = ElegantPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = uiState.selectedFilter == ExpenseFilter.ALL,
                            borderColor = ElegantDarkOutline.copy(alpha = 0.4f),
                            selectedBorderColor = ElegantPrimary.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.testTag("filter_chip_all")
                    )
                }

                item(key = "status_pending", contentType = "status_chip") {
                    FilterChip(
                        selected = uiState.selectedFilter == ExpenseFilter.PENDING,
                        onClick = { onFilterSelected(ExpenseFilter.PENDING) },
                        label = { Text("Pending (${uiState.pendingCount})", fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.HourglassEmpty,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = if (uiState.selectedFilter == ExpenseFilter.PENDING) ExpenseRose else ElegantTextMuted
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = ElegantDarkSurface,
                            labelColor = ElegantTextSecondary,
                            selectedContainerColor = ExpenseRoseContainer,
                            selectedLabelColor = ExpenseRose
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = uiState.selectedFilter == ExpenseFilter.PENDING,
                            borderColor = ElegantDarkOutline.copy(alpha = 0.4f),
                            selectedBorderColor = ExpenseRose.copy(alpha = 0.6f)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("filter_chip_pending")
                    )
                }

                item(key = "status_paid", contentType = "status_chip") {
                    FilterChip(
                        selected = uiState.selectedFilter == ExpenseFilter.PAID,
                        onClick = { onFilterSelected(ExpenseFilter.PAID) },
                        label = { Text("Paid (${uiState.paidCount})", fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.CheckCircleOutline,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = if (uiState.selectedFilter == ExpenseFilter.PAID) ElegantPrimary else ElegantTextMuted
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = ElegantDarkSurface,
                            labelColor = ElegantTextSecondary,
                            selectedContainerColor = ElegantPrimaryContainer,
                            selectedLabelColor = ElegantPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = uiState.selectedFilter == ExpenseFilter.PAID,
                            borderColor = ElegantDarkOutline.copy(alpha = 0.4f),
                            selectedBorderColor = ElegantPrimary.copy(alpha = 0.6f)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("filter_chip_paid")
                    )
                }

                if (uiState.totalCount > 0) {
                    item(key = "batch_action_chip", contentType = "batch_action") {
                        if (uiState.pendingCount > 0) {
                            TextButton(
                                onClick = onMarkAllPaid,
                                modifier = Modifier.testTag("mark_all_paid_button")
                            ) {
                                Text(
                                    text = "Mark All Paid",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp
                                    ),
                                    color = ElegantPrimary
                                )
                            }
                        } else {
                            TextButton(
                                onClick = onMarkAllPending,
                                modifier = Modifier.testTag("mark_all_pending_button")
                            ) {
                                Text(
                                    text = "Mark All Pending",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp
                                    ),
                                    color = ExpenseRose
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Category Filter Chips Row (LazyRow)
        if (uiState.categoryFilterChips.isNotEmpty() || uiState.hasUncategorizedExpenses) {
            item(key = "category_filter_row_item", contentType = "category_filters") {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item(key = "cat_filter_all", contentType = "category_chip") {
                        FilterChip(
                            selected = uiState.selectedCategoryFilterId == null,
                            onClick = { onCategoryFilterSelected(null) },
                            label = { Text("All Categories", fontSize = 11.5.sp) },
                            shape = RoundedCornerShape(10.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = ElegantDarkSurface,
                                labelColor = ElegantTextSecondary,
                                selectedContainerColor = ElegantDarkSurfaceVariant,
                                selectedLabelColor = ElegantPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = uiState.selectedCategoryFilterId == null,
                                borderColor = ElegantDarkOutline.copy(alpha = 0.35f),
                                selectedBorderColor = ElegantPrimary.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.testTag("category_filter_all")
                        )
                    }

                    items(
                        items = uiState.categoryFilterChips,
                        key = { it.id },
                        contentType = { "category_chip" }
                    ) { category ->
                        val isSelected = uiState.selectedCategoryFilterId == category.id
                        val catColor = CategoryVisuals.colorFor(category.colorHex)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                onCategoryFilterSelected(if (isSelected) null else category.id)
                            },
                            label = { Text(category.name, fontSize = 11.5.sp) },
                            leadingIcon = {
                                Icon(
                                    imageVector = CategoryVisuals.iconFor(category.iconKey),
                                    contentDescription = null,
                                    tint = if (isSelected) catColor else ElegantTextMuted,
                                    modifier = Modifier.size(13.dp)
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = ElegantDarkSurface,
                                labelColor = ElegantTextSecondary,
                                selectedContainerColor = catColor.copy(alpha = 0.2f),
                                selectedLabelColor = catColor
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = ElegantDarkOutline.copy(alpha = 0.35f),
                                selectedBorderColor = catColor.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier.testTag("category_filter_${category.id}")
                        )
                    }

                    if (uiState.hasUncategorizedExpenses) {
                        item(key = "cat_filter_uncategorized", contentType = "category_chip") {
                            val isUncatSelected =
                                uiState.selectedCategoryFilterId == ExpenseUiState.UNCATEGORIZED_FILTER_ID
                            FilterChip(
                                selected = isUncatSelected,
                                onClick = {
                                    onCategoryFilterSelected(
                                        if (isUncatSelected) null else ExpenseUiState.UNCATEGORIZED_FILTER_ID
                                    )
                                },
                                label = { Text("Uncategorized", fontSize = 11.5.sp) },
                                shape = RoundedCornerShape(10.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = ElegantDarkSurface,
                                    labelColor = ElegantTextSecondary,
                                    selectedContainerColor = ElegantDarkSurfaceVariant,
                                    selectedLabelColor = ElegantPrimary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isUncatSelected,
                                    borderColor = ElegantDarkOutline.copy(alpha = 0.35f),
                                    selectedBorderColor = ElegantPrimary.copy(alpha = 0.5f)
                                )
                            )
                        }
                    }
                }
            }
        }

        // 6. Empty State or Precomputed Date-Grouped Daily Sections
        if (dailySections.isEmpty()) {
            item(key = "empty_state_item", contentType = "empty_state") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(ElegantDarkSurfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ReceiptLong,
                                contentDescription = null,
                                tint = ElegantPrimary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        val hasFilters = uiState.searchQuery.isNotBlank() ||
                            uiState.selectedFilter != ExpenseFilter.ALL ||
                            uiState.selectedCategoryFilterId != null
                        Text(
                            text = if (hasFilters) {
                                "No matching expenses found"
                            } else {
                                "No expenses in ${uiState.selectedMonthLabel}"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ElegantTextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (hasFilters) {
                                "Try clearing your search or category/status filters."
                            } else {
                                "Tap Add Expense to log a daily expense for this month."
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                            color = ElegantTextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onAddNewExpense,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElegantPrimary,
                                contentColor = ElegantOnPrimary
                            ),
                            modifier = Modifier.testTag("empty_add_expense_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Daily Expense", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        } else {
            dailySections.forEach { section ->
                item(key = "date_header_${section.dateKey}", contentType = "date_header") {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ElegantDarkSurfaceVariant.copy(alpha = 0.35f),
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .testTag("date_header_${section.dateKey}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = null,
                                    tint = ElegantPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = section.dateLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    ),
                                    color = ElegantTextPrimary
                                )
                            }
                            Text(
                                text = section.formattedDayTotal,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                ),
                                color = ExpenseRose
                            )
                        }
                    }
                }

                items(
                    items = section.items,
                    key = { it.expense.id },
                    contentType = { "expense_row" }
                ) { row ->
                    ExpenseItemCard(
                        row = row,
                        onStatusToggle = onStatusToggle,
                        onEditClick = onEditExpense,
                        onDeleteClick = onDeleteExpense
                    )
                }
            }
        }
    }
}
