package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SubdirectoryArrowRight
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CategoryModel
import com.example.data.model.SubcategoryModel
import com.example.ui.theme.ElegantDarkOutline
import com.example.ui.theme.ElegantDarkSurface
import com.example.ui.theme.ElegantDarkSurfaceVariant
import com.example.ui.theme.ElegantOnPrimary
import com.example.ui.theme.ElegantPrimary
import com.example.ui.theme.ElegantTextMuted
import com.example.ui.theme.ElegantTextPrimary
import com.example.ui.theme.ElegantTextSecondary
import com.example.ui.theme.ExpenseRose

/**
 * Dialog for adding a new service (subcategory) or renaming an existing service under a category.
 */
@Composable
fun AddEditSubcategoryDialog(
    parentCategory: CategoryModel?,
    subcategoryToEdit: SubcategoryModel? = null,
    onDismiss: () -> Unit,
    onSave: (name: String) -> Unit
) {
    var name by remember(subcategoryToEdit) { mutableStateOf(subcategoryToEdit?.name ?: "") }
    var nameError by remember { mutableStateOf(false) }

    val isEditing = subcategoryToEdit != null
    val catColor = parentCategory?.let { CategoryVisuals.colorFor(it.colorHex) } ?: ElegantPrimary

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEditing) "Edit Service" else "Add Service",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = ElegantTextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (parentCategory != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = catColor.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = CategoryVisuals.iconFor(parentCategory.iconKey),
                                contentDescription = null,
                                tint = catColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Category: ${parentCategory.name}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                ),
                                color = catColor
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (nameError && it.isNotBlank()) nameError = false
                    },
                    label = { Text("Service / Subcategory Name *") },
                    placeholder = { Text("e.g. Wifi Bill, House Rent, Lunch", color = ElegantTextMuted) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.SubdirectoryArrowRight,
                            contentDescription = null,
                            tint = catColor
                        )
                    },
                    isError = nameError,
                    supportingText = if (nameError) {
                        { Text("Service name is required", color = ExpenseRose) }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = ElegantDarkSurfaceVariant.copy(alpha = 0.5f),
                        focusedContainerColor = ElegantDarkSurfaceVariant.copy(alpha = 0.7f),
                        unfocusedBorderColor = ElegantDarkOutline.copy(alpha = 0.5f),
                        focusedBorderColor = ElegantPrimary,
                        focusedTextColor = ElegantTextPrimary,
                        unfocusedTextColor = ElegantTextPrimary,
                        focusedLabelColor = ElegantPrimary,
                        unfocusedLabelColor = ElegantTextSecondary,
                        cursorColor = ElegantPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subcategory_name_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        nameError = true
                    } else {
                        onSave(name)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElegantPrimary,
                    contentColor = ElegantOnPrimary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("save_subcategory_button")
            ) {
                Text(if (isEditing) "Update" else "Add Service", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = ElegantTextSecondary)
            }
        },
        containerColor = ElegantDarkSurface,
        shape = RoundedCornerShape(22.dp)
    )
}
