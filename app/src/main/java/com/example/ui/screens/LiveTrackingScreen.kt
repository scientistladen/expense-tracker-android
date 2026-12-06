package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.CategoryVisuals
import com.example.ui.components.MonthSwitcherBar
import com.example.ui.theme.BalancePeriwinkle
import com.example.ui.theme.BalancePeriwinkleContainer
import com.example.ui.theme.ElegantDarkBg
import com.example.ui.theme.ElegantDarkOutline
import com.example.ui.theme.ElegantDarkOutlineVariant
import com.example.ui.theme.ElegantDarkSurface
import com.example.ui.theme.ElegantDarkSurfaceVariant
import com.example.ui.theme.ElegantOnPrimary
import com.example.ui.theme.ElegantPrimary
import com.example.ui.theme.ElegantTextMuted
import com.example.ui.theme.ElegantTextPrimary
import com.example.ui.theme.ElegantTextSecondary
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.PaidLavenderContainer
import com.example.ui.theme.PendingRoseContainer
import com.example.ui.viewmodel.CategoryBreakdownItem
import com.example.ui.viewmodel.ExpenseUiState
import java.text.NumberFormat
import java.util.Locale

/**
 * High-FPS Monthly Live Tracking Screen with flat Surface cards, LazyColumn contentType reuse,
 * and precomputed category breakdown & checklist items.
 */
@Composable
fun LiveTrackingScreen(
    uiState: ExpenseUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenMonthPicker: () -> Unit,
    onJumpToCurrentMonth: () -> Unit,
    onStatusToggle: (expenseId: String, paid: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val formatter = remember { NumberFormat.getNumberInstance(Locale.US) }
    var showFormulaDetails by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ElegantDarkBg)
            .testTag("live_tracking_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Month Switcher Bar
        item(key = "tracking_month_switcher", contentType = "month_switcher") {
            MonthSwitcherBar(
                monthLabel = uiState.selectedMonthLabel,
                isCurrentMonth = uiState.isCurrentMonth,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth,
                onMonthClick = onOpenMonthPicker,
                onJumpToCurrentMonth = onJumpToCurrentMonth
            )
        }

        // 2. Top 3 Live Tracking Metric Cards (Pending Cost, Paid, Balance)
        item(key = "tracking_metrics", contentType = "tracking_metrics") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Live Tracking • ${uiState.selectedMonthLabel}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = ElegantTextPrimary
                )

                LiveMetricCard(
                    title = "Pending Cost",
                    subtitle = "Unpaid expenses (${uiState.pendingCount} items)",
                    amount = "৳ ${formatter.format(uiState.pendingCost)}",
                    icon = Icons.Default.HourglassTop,
                    accentColor = ExpenseRose,
                    containerColor = ElegantDarkSurface,
                    badgeColor = PendingRoseContainer,
                    testTag = "live_pending_cost_card"
                )

                LiveMetricCard(
                    title = "Paid",
                    subtitle = "Settled expenses (${uiState.paidCount} items)",
                    amount = "৳ ${formatter.format(uiState.paidCost)}",
                    icon = Icons.Default.CheckCircle,
                    accentColor = ElegantPrimary,
                    containerColor = ElegantDarkSurface,
                    badgeColor = PaidLavenderContainer,
                    testTag = "live_paid_card"
                )

                LiveMetricCard(
                    title = "Balance",
                    subtitle = "Remaining cash (Income - Paid)",
                    amount = "৳ ${formatter.format(uiState.balance)}",
                    icon = Icons.Default.AccountBalance,
                    accentColor = BalancePeriwinkle,
                    containerColor = ElegantDarkSurface,
                    badgeColor = BalancePeriwinkleContainer,
                    testTag = "live_balance_card"
                )
            }
        }

        // 3. Payment Settlement Status Card
        item(key = "tracking_settlement_progress", contentType = "tracking_progress") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("live_progress_card"),
                shape = RoundedCornerShape(18.dp),
                color = ElegantDarkSurface,
                border = BorderStroke(1.dp, ElegantDarkOutline.copy(alpha = 0.35f)),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Payment Settlement Status",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ElegantTextPrimary
                        )
                        val paidRatio = if (uiState.totalExpense > 0) {
                            (uiState.paidCost.toFloat() / uiState.totalExpense.toFloat()) * 100
                        } else 0f
                        Text(
                            text = "${paidRatio.toInt()}% Completed",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = ElegantPrimary
                            )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(ElegantDarkSurfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(uiState.paidPercentage.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(4.dp))
                                .background(ElegantPrimary)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Paid: ৳ ${formatter.format(uiState.paidCost)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ElegantPrimary
                        )
                        Text(
                            text = "Pending: ৳ ${formatter.format(uiState.pendingCost)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ExpenseRose
                        )
                    }
                }
            }
        }

        // 4. Category Breakdown Card
        item(key = "tracking_category_breakdown", contentType = "category_breakdown") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("category_breakdown_card"),
                shape = RoundedCornerShape(18.dp),
                color = ElegantDarkSurface,
                border = BorderStroke(1.dp, ElegantDarkOutline.copy(alpha = 0.35f)),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PieChart,
                            contentDescription = null,
                            tint = ElegantPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Category Breakdown",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ElegantTextPrimary
                        )
                    }

                    if (uiState.categoryBreakdowns.isEmpty()) {
                        Text(
                            text = "No expenses recorded in ${uiState.selectedMonthLabel} yet. Add daily expenses to view category-wise totals.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ElegantTextSecondary
                        )
                    } else {
                        uiState.categoryBreakdowns.forEach { breakdown ->
                            CategoryBreakdownRow(item = breakdown)
                        }
                    }
                }
            }
        }

        // 5. Mathematical Formula Verification Card
        item(key = "tracking_formula_card", contentType = "formula_card") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { showFormulaDetails = !showFormulaDetails }
                    .testTag("live_formula_card"),
                shape = RoundedCornerShape(18.dp),
                color = ElegantDarkSurfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, ElegantDarkOutline.copy(alpha = 0.3f)),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Functions,
                                contentDescription = null,
                                tint = ElegantPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Formula Verification",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = ElegantTextPrimary
                            )
                        }
                        Text(
                            text = if (showFormulaDetails) "Hide" else "Show",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElegantPrimary
                        )
                    }

                    AnimatedVisibility(visible = showFormulaDetails) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FormulaRow("Pending Cost", "Sum of Unchecked", "৳ ${formatter.format(uiState.pendingCost)}")
                            FormulaRow("Paid", "Sum of Checked", "৳ ${formatter.format(uiState.paidCost)}")
                            FormulaRow("Balance", "Income (${formatter.format(uiState.totalIncome)}) - Paid (${formatter.format(uiState.paidCost)})", "৳ ${formatter.format(uiState.balance)}")
                            FormulaRow("Remaining", "Income (${formatter.format(uiState.totalIncome)}) - Total (${formatter.format(uiState.totalExpense)})", "৳ ${formatter.format(uiState.remaining)}")
                        }
                    }
                }
            }
        }

        // 6. Monthly Checklist Table
        if (uiState.trackingExpenses.isNotEmpty()) {
            item(key = "tracking_table_title", contentType = "table_title") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.TableChart,
                        contentDescription = null,
                        tint = ElegantPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Monthly Expense Checklist",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = ElegantTextPrimary
                    )
                }
            }

            item(key = "tracking_table_header", contentType = "table_header") {
                Surface(
                    shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
                    color = ElegantDarkSurfaceVariant,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Paid",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ElegantTextSecondary,
                            modifier = Modifier.width(44.dp)
                        )
                        Text(
                            text = "Expense & Date",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ElegantTextSecondary,
                            modifier = Modifier.weight(1.5f)
                        )
                        Text(
                            text = "Taka",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ElegantTextSecondary,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                }
            }

            items(
                items = uiState.trackingExpenses,
                key = { "table_${it.expense.id}" },
                contentType = { "table_row" }
            ) { row ->
                val expense = row.expense
                Surface(
                    color = if (expense.paid) ElegantDarkSurfaceVariant.copy(alpha = 0.5f) else ElegantDarkSurface,
                    border = BorderStroke(0.5.dp, ElegantDarkOutline.copy(alpha = 0.3f)),
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onStatusToggle(expense.id, !expense.paid) }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.width(44.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .then(
                                        if (expense.paid) {
                                            Modifier.background(ElegantPrimary)
                                        } else {
                                            Modifier.border(2.dp, ElegantDarkOutlineVariant, RoundedCornerShape(7.dp))
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (expense.paid) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Paid",
                                        tint = ElegantOnPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1.5f)) {
                            Text(
                                text = expense.name,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    textDecoration = if (expense.paid) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = if (expense.paid) ElegantTextMuted else ElegantTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${row.shortDateLabel} • ${row.categoryAndServiceLabel}",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = ElegantTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Text(
                            text = row.formattedTaka,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (expense.paid) ElegantPrimary else ElegantTextPrimary,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryBreakdownRow(item: CategoryBreakdownItem) {
    val accent = CategoryVisuals.colorFor(item.colorHex)
    val percent = (item.sharePercentage * 100).toInt()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = CategoryVisuals.iconFor(item.iconKey),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = item.categoryName,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp
                        ),
                        color = ElegantTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.count} item(s) • $percent%",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = ElegantTextSecondary
                    )
                }
            }

            Text(
                text = item.formattedTotalAmount,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                ),
                color = accent
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(ElegantDarkSurfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(item.sharePercentage.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(accent)
            )
        }
    }
}

@Composable
private fun LiveMetricCard(
    title: String,
    subtitle: String,
    amount: String,
    icon: ImageVector,
    accentColor: Color,
    containerColor: Color,
    badgeColor: Color,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, ElegantDarkOutline.copy(alpha = 0.35f)),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(badgeColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = ElegantTextPrimary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = ElegantTextSecondary
                    )
                }
            }

            Text(
                text = amount,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = accentColor
            )
        }
    }
}

@Composable
private fun FormulaRow(label: String, formula: String, result: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = ElegantTextPrimary
            )
            Text(
                text = formula,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = ElegantTextSecondary
            )
        }
        Text(
            text = result,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = ElegantPrimary
        )
    }
}
