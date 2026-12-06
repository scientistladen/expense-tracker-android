package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CategoryModel
import com.example.ui.theme.ElegantDarkBg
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
 * Dialog for adding a new category (with optional starter services) or editing an existing category from Settings.
 */
@Composable
fun AddEditCategoryDialog(
    categoryToEdit: CategoryModel? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, colorHex: Long, iconKey: String, initialServices: List<String>) -> Unit
) {
    var name by remember(categoryToEdit) { mutableStateOf(categoryToEdit?.name ?: "") }
    var servicesCsv by remember(categoryToEdit) { mutableStateOf("") }
    var selectedColor by remember(categoryToEdit) {
        mutableLongStateOf(categoryToEdit?.colorHex ?: CategoryVisuals.colorOptions.first())
    }
    var selectedIcon by remember(categoryToEdit) {
        mutableStateOf(categoryToEdit?.iconKey ?: CategoryVisuals.iconOptions.first().first)
    }
    var nameError by remember { mutableStateOf(false) }

    val isEditing = categoryToEdit != null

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
                text = if (isEditing) "Edit Category" else "New Category",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = ElegantTextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (nameError && it.isNotBlank()) nameError = false
                    },
                    label = { Text("Category Name *") },
                    placeholder = { Text("e.g. Dining, Medical, Tuition", color = ElegantTextMuted) },
                    leadingIcon = {
                        Icon(
                            imageVector = CategoryVisuals.iconFor(selectedIcon),
                            contentDescription = null,
                            tint = Color(selectedColor)
                        )
                    },
                    isError = nameError,
                    supportingText = if (nameError) {
                        { Text("Category name is required", color = ExpenseRose) }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(14.dp),
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("category_name_input")
                )

                if (!isEditing) {
                    OutlinedTextField(
                        value = servicesCsv,
                        onValueChange = { servicesCsv = it },
                        label = { Text("Services / Subcategories (Optional)") },
                        placeholder = { Text("e.g. Doctor Visit, Pharmacy, Lab Test", color = ElegantTextMuted) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.SubdirectoryArrowRight,
                                contentDescription = null,
                                tint = ElegantTextSecondary
                            )
                        },
                        supportingText = {
                            Text(
                                "Separate multiple services with commas",
                                color = ElegantTextMuted,
                                fontSize = 11.sp
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        shape = RoundedCornerShape(14.dp),
                        colors = textFieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("category_initial_services_input")
                    )
                }

                Text(
                    text = "Color Accent",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ElegantTextSecondary
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CategoryVisuals.colorOptions.forEach { hex ->
                        val isSelected = selectedColor == hex
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .then(
                                    if (isSelected) Modifier.border(2.5.dp, Color.White, CircleShape) else Modifier
                                )
                                .clickable { selectedColor = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected color",
                                    tint = ElegantDarkBg,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Icon",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ElegantTextSecondary
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryVisuals.iconOptions.forEach { (key, label) ->
                        val isSelected = selectedIcon == key
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) Color(selectedColor).copy(alpha = 0.2f) else ElegantDarkSurfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) Color(selectedColor) else ElegantDarkOutline.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedIcon = key }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = CategoryVisuals.iconFor(key),
                                    contentDescription = label,
                                    tint = if (isSelected) Color(selectedColor) else ElegantTextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (isSelected) Color(selectedColor) else ElegantTextSecondary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        nameError = true
                    } else {
                        val initialServices = servicesCsv
                            .split(",")
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                        onSave(name, selectedColor, selectedIcon, initialServices)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElegantPrimary,
                    contentColor = ElegantOnPrimary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("save_category_button")
            ) {
                Text(if (isEditing) "Update" else "Add Category", fontWeight = FontWeight.Bold)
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
