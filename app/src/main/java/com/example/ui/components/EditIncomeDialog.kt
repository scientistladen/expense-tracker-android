package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BalancePeriwinkle
import com.example.ui.theme.ElegantDarkOutline
import com.example.ui.theme.ElegantDarkSurface
import com.example.ui.theme.ElegantDarkSurfaceVariant
import com.example.ui.theme.ElegantOnPrimary
import com.example.ui.theme.ElegantPrimary
import com.example.ui.theme.ElegantTextMuted
import com.example.ui.theme.ElegantTextPrimary
import com.example.ui.theme.ElegantTextSecondary
import com.example.ui.theme.ExpenseRose
import java.text.NumberFormat
import java.util.Locale

/**
 * Dialog for configuring or editing the Total Income / Budget amount in Elegant Dark style.
 */
@Composable
fun EditIncomeDialog(
    currentIncome: Int,
    monthLabel: String,
    onDismiss: () -> Unit,
    onSaveIncome: (Int) -> Unit
) {
    var incomeStr by remember(currentIncome) { mutableStateOf(currentIncome.toString()) }
    var hasError by remember { mutableStateOf(false) }

    val presetAmounts = listOf(10000, 15000, 18600, 20000, 25000, 30000, 50000)
    val formatter = NumberFormat.getNumberInstance(Locale.US)

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        unfocusedContainerColor = ElegantDarkSurfaceVariant.copy(alpha = 0.5f),
        focusedContainerColor = ElegantDarkSurfaceVariant.copy(alpha = 0.7f),
        unfocusedBorderColor = ElegantDarkOutline.copy(alpha = 0.5f),
        focusedBorderColor = ElegantPrimary,
        focusedTextColor = ElegantTextPrimary,
        unfocusedTextColor = ElegantTextPrimary,
        focusedLabelColor = ElegantPrimary,
        unfocusedLabelColor = ElegantTextSecondary,
        cursorColor = ElegantPrimary
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Set Income • $monthLabel",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = ElegantTextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Set the total income for $monthLabel to track remaining budget and live balance.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ElegantTextSecondary
                )

                OutlinedTextField(
                    value = incomeStr,
                    onValueChange = {
                        if (it.isEmpty() || it.all { c -> c.isDigit() }) {
                            incomeStr = it
                            if (hasError && it.isNotBlank()) hasError = false
                        }
                    },
                    label = { Text("Total Income (Taka)") },
                    prefix = { Text("৳ ", fontWeight = FontWeight.Bold, color = ElegantPrimary) },
                    leadingIcon = {
                        Icon(Icons.Default.AccountBalance, contentDescription = null, tint = BalancePeriwinkle)
                    },
                    isError = hasError,
                    supportingText = if (hasError) {
                        { Text("Please enter a valid positive number", color = ExpenseRose) }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("income_input_field")
                )

                // Quick presets
                Text(
                    text = "Quick Presets:",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = ElegantTextSecondary
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presetAmounts.forEach { preset ->
                        val isSelected = incomeStr == preset.toString()
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) ElegantDarkSurfaceVariant else ElegantDarkSurfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) ElegantPrimary else ElegantDarkOutline.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.clickable {
                                incomeStr = preset.toString()
                                hasError = false
                            }
                        ) {
                            Text(
                                text = "৳ ${formatter.format(preset)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (isSelected) ElegantPrimary else ElegantTextSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = incomeStr.toIntOrNull()
                    if (amount != null && amount >= 0) {
                        onSaveIncome(amount)
                    } else {
                        hasError = true
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElegantPrimary,
                    contentColor = ElegantOnPrimary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("save_income_button")
            ) {
                Text("Save Income", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_income_button")
            ) {
                Text("Cancel", color = ElegantTextSecondary)
            }
        },
        containerColor = ElegantDarkSurface,
        shape = RoundedCornerShape(22.dp)
    )
}

