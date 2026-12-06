package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ExpenseModel
import com.example.ui.theme.ElegantDarkOutline
import com.example.ui.theme.ElegantDarkOutlineVariant
import com.example.ui.theme.ElegantDarkSurface
import com.example.ui.theme.ElegantOnPrimary
import com.example.ui.theme.ElegantPrimary
import com.example.ui.theme.ElegantTextMuted
import com.example.ui.theme.ElegantTextPrimary
import com.example.ui.theme.ElegantTextSecondary
import com.example.ui.theme.ExpenseRose
import com.example.ui.viewmodel.ExpenseRowUiItem

/**
 * Lightweight flat Daily Expense row backed by precomputed [ExpenseRowUiItem]
 * with zero per-item formatter or map allocations during scrolling.
 */
@Composable
fun ExpenseItemCard(
    row: ExpenseRowUiItem,
    onStatusToggle: (expenseId: String, paid: Boolean) -> Unit,
    onEditClick: (ExpenseModel) -> Unit,
    onDeleteClick: (ExpenseModel) -> Unit,
    modifier: Modifier = Modifier
) {
    val expense = row.expense
    val catColor = CategoryVisuals.colorFor(row.categoryColorHex)
    val borderColor = if (expense.paid) {
        ElegantPrimary.copy(alpha = 0.35f)
    } else {
        ElegantDarkOutline.copy(alpha = 0.35f)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onStatusToggle(expense.id, !expense.paid) }
            .testTag("expense_card_${expense.id}"),
        shape = RoundedCornerShape(16.dp),
        color = ElegantDarkSurface,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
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
                    )
                    .testTag("expense_checkbox_${expense.id}"),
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

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = expense.name,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp,
                        textDecoration = if (expense.paid) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (expense.paid) ElegantTextMuted else ElegantTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(3.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(catColor.copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = CategoryVisuals.iconFor(row.categoryIconKey),
                            contentDescription = null,
                            tint = catColor,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = row.categoryAndServiceLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = catColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (expense.comment.isNotBlank()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = expense.comment,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            color = ElegantTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.padding(end = 2.dp)
            ) {
                Text(
                    text = row.formattedTaka,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp
                    ),
                    color = ElegantTextPrimary,
                    modifier = Modifier.testTag("expense_amount_${expense.id}")
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = if (expense.paid) "PAID" else "PENDING",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.5.sp
                    ),
                    color = if (expense.paid) ElegantPrimary else ExpenseRose
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onEditClick(expense) },
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("edit_expense_${expense.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit ${expense.name}",
                        tint = ElegantTextMuted,
                        modifier = Modifier.size(15.dp)
                    )
                }

                IconButton(
                    onClick = { onDeleteClick(expense) },
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("delete_expense_${expense.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete ${expense.name}",
                        tint = ExpenseRose.copy(alpha = 0.7f),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}
