package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ElegantGradientBorder
import com.example.ui.theme.ElegantGradientEnd
import com.example.ui.theme.ElegantGradientStart
import com.example.ui.theme.ElegantOnPrimary
import com.example.ui.theme.ElegantOnPrimaryContainer
import com.example.ui.theme.ElegantPrimary
import com.example.ui.theme.ExpenseRose
import java.text.NumberFormat
import java.util.Locale

/**
 * Clean flat Dashboard Summary Card displaying Total Income, Total Expense, and Remaining
 * without heavy shadow blur overdraw so scrolling stays consistently smooth.
 */
@Composable
fun DashboardSummaryCard(
    totalIncome: Int,
    totalExpense: Int,
    remaining: Int,
    onEditIncomeClick: () -> Unit,
    modifier: Modifier = Modifier,
    monthLabel: String = ""
) {
    val formatter = remember { NumberFormat.getNumberInstance(Locale.US) }
    val gradientBrush = remember {
        Brush.linearGradient(colors = listOf(ElegantGradientStart, ElegantGradientEnd))
    }

    val remainingText = remember(remaining) { "৳ ${formatter.format(remaining)}" }
    val incomeText = remember(totalIncome) { "৳ ${formatter.format(totalIncome)}" }
    val expenseText = remember(totalExpense) { "৳ ${formatter.format(totalExpense)}" }
    val remainingLabel = remember(remaining) {
        if (remaining >= 0) {
            "৳ ${formatter.format(remaining)} Left"
        } else {
            "Over budget by ৳ ${formatter.format(-remaining)}"
        }
    }
    val ratio = if (totalIncome > 0) (totalExpense.toFloat() / totalIncome.toFloat()).coerceIn(0f, 1f) else 0f
    val percent = (ratio * 100).toInt()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_summary_card"),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, ElegantGradientBorder.copy(alpha = 0.55f)),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradientBrush)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("remaining_metric")
                    ) {
                        Text(
                            text = if (monthLabel.isNotBlank()) "REMAINING • ${monthLabel.uppercase()}" else "REMAINING BALANCE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                fontSize = 10.sp
                            ),
                            color = ElegantOnPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = remainingText,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 24.sp
                            ),
                            color = Color.White
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ElegantPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onEditIncomeClick)
                            .testTag("edit_income_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = "Edit Income",
                                tint = ElegantOnPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Set Income",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                color = ElegantOnPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                HorizontalDivider(
                    color = ElegantGradientBorder.copy(alpha = 0.5f),
                    thickness = 1.dp
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onEditIncomeClick)
                            .testTag("total_income_metric")
                    ) {
                        Text(
                            text = "TOTAL INCOME",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                fontSize = 9.5.sp
                            ),
                            color = ElegantOnPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = incomeText,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            ),
                            color = ElegantPrimary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(30.dp)
                            .background(ElegantGradientBorder.copy(alpha = 0.5f))
                    )

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("total_expense_metric")
                    ) {
                        Text(
                            text = "TOTAL EXPENSE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                fontSize = 9.5.sp
                            ),
                            color = ElegantOnPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = expenseText,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            ),
                            color = ExpenseRose
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Allocated: $percent%",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                            color = ElegantOnPrimaryContainer.copy(alpha = 0.85f)
                        )
                        Text(
                            text = remainingLabel,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.5.sp
                            ),
                            color = if (remaining >= 0) ElegantPrimary else ExpenseRose
                        )
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(ElegantGradientEnd.copy(alpha = 0.6f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ratio)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (ratio > 0.9f) ExpenseRose else ElegantPrimary)
                        )
                    }
                }
            }
        }
    }
}
