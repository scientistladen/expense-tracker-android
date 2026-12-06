package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.SubdirectoryArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CategoryModel
import com.example.data.model.ExpenseModel
import com.example.data.model.SubcategoryModel
import com.example.data.util.DateUtils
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

/**
 * Dialog for adding a daily expense or editing an existing one, with Date Picker,
 * Category dropdown, and Service (Subcategory) dropdown.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditExpenseDialog(
    expenseToEdit: ExpenseModel? = null,
    categories: List<CategoryModel>,
    subcategories: List<SubcategoryModel>,
    defaultDateKey: Int,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        taka: Int,
        comment: String,
        paid: Boolean,
        dateKey: Int,
        categoryId: String?,
        subcategoryId: String?
    ) -> Unit
) {
    val activeCategories = remember(categories, expenseToEdit) {
        val active = categories.filter { it.active }
        val existingCatId = expenseToEdit?.categoryId
        if (existingCatId != null && active.none { it.id == existingCatId }) {
            val extra = categories.firstOrNull { it.id == existingCatId }
            if (extra != null) active + extra else active
        } else {
            active
        }
    }

    var name by remember(expenseToEdit) { mutableStateOf(expenseToEdit?.name ?: "") }
    var takaStr by remember(expenseToEdit) { mutableStateOf(expenseToEdit?.taka?.toString() ?: "") }
    var comment by remember(expenseToEdit) { mutableStateOf(expenseToEdit?.comment ?: "") }
    var isPaid by remember(expenseToEdit) { mutableStateOf(expenseToEdit?.paid ?: false) }
    var selectedDateKey by remember(expenseToEdit, defaultDateKey) {
        mutableIntStateOf(expenseToEdit?.dateKey ?: defaultDateKey)
    }
    var selectedCategoryId by remember(expenseToEdit, activeCategories) {
        mutableStateOf(
            if (expenseToEdit != null) expenseToEdit.categoryId else activeCategories.firstOrNull()?.id
        )
    }
    var selectedSubcategoryId by remember(expenseToEdit) {
        mutableStateOf(expenseToEdit?.subcategoryId)
    }
    var lastAutoFilledServiceName by remember(expenseToEdit) {
        mutableStateOf<String?>(null)
    }

    var categoryDropdownExpanded by remember { mutableStateOf(false) }
    var serviceDropdownExpanded by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    var nameError by remember { mutableStateOf(false) }
    var takaError by remember { mutableStateOf(false) }

    val availableServices = remember(subcategories, selectedCategoryId, expenseToEdit) {
        val catId = selectedCategoryId ?: return@remember emptyList()
        val active = subcategories.filter { it.categoryId == catId && it.active }
        val existingSubId = expenseToEdit?.subcategoryId
        if (existingSubId != null && active.none { it.id == existingSubId }) {
            val extra = subcategories.firstOrNull { it.id == existingSubId && it.categoryId == catId }
            if (extra != null) active + extra else active
        } else {
            active
        }
    }

    val selectedCategory = remember(categories, selectedCategoryId) {
        selectedCategoryId?.let { id -> categories.firstOrNull { it.id == id } }
    }
    val selectedService = remember(subcategories, selectedSubcategoryId) {
        selectedSubcategoryId?.let { id -> subcategories.firstOrNull { it.id == id } }
    }

    val isEditing = expenseToEdit != null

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

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.dateKeyToUtcMillis(selectedDateKey)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            selectedDateKey = DateUtils.utcMillisToDateKey(millis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Select", color = ElegantPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = ElegantTextSecondary)
                }
            },
            colors = DatePickerDefaults.colors(containerColor = ElegantDarkSurface)
        ) {
            DatePicker(
                state = pickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = ElegantDarkSurface,
                    titleContentColor = ElegantTextPrimary,
                    headlineContentColor = ElegantPrimary,
                    weekdayContentColor = ElegantTextSecondary,
                    subheadContentColor = ElegantTextSecondary,
                    dayContentColor = ElegantTextPrimary,
                    selectedDayContainerColor = ElegantPrimary,
                    selectedDayContentColor = ElegantOnPrimary,
                    todayDateBorderColor = ElegantPrimary,
                    todayContentColor = ElegantPrimary
                )
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEditing) "Edit Expense" else "Add Daily Expense",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = ElegantTextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Date Picker Row
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ElegantDarkSurfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, ElegantDarkOutline.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showDatePicker = true }
                        .testTag("expense_date_selector")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = "Expense Date",
                                tint = ElegantPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Entry Date",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElegantTextSecondary
                                )
                                Text(
                                    text = DateUtils.formatDateHeader(selectedDateKey),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = ElegantTextPrimary
                                )
                            }
                        }
                        Text(
                            text = "Change",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ElegantPrimary
                        )
                    }
                }

                // 1. Category Dropdown
                ExposedDropdownMenuBox(
                    expanded = categoryDropdownExpanded,
                    onExpandedChange = { categoryDropdownExpanded = !categoryDropdownExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val catColor = selectedCategory?.let { CategoryVisuals.colorFor(it.colorHex) } ?: ElegantTextMuted
                    OutlinedTextField(
                        value = selectedCategory?.name ?: "Uncategorized",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        leadingIcon = {
                            Icon(
                                imageVector = selectedCategory?.let { CategoryVisuals.iconFor(it.iconKey) }
                                    ?: Icons.Default.Category,
                                contentDescription = null,
                                tint = catColor
                            )
                        },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryDropdownExpanded)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = textFieldColors,
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                            .fillMaxWidth()
                            .testTag("expense_category_dropdown")
                    )

                    ExposedDropdownMenu(
                        expanded = categoryDropdownExpanded,
                        onDismissRequest = { categoryDropdownExpanded = false },
                        containerColor = ElegantDarkSurface
                    ) {
                        activeCategories.forEach { category ->
                            val itemColor = CategoryVisuals.colorFor(category.colorHex)
                            val serviceCount = subcategories.count { it.categoryId == category.id && it.active }
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = category.name,
                                            color = if (selectedCategoryId == category.id) itemColor else ElegantTextPrimary,
                                            fontWeight = if (selectedCategoryId == category.id) FontWeight.Bold else FontWeight.Normal
                                        )
                                        if (serviceCount > 0) {
                                            Text(
                                                text = "$serviceCount services",
                                                fontSize = 11.sp,
                                                color = ElegantTextMuted
                                            )
                                        }
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = CategoryVisuals.iconFor(category.iconKey),
                                        contentDescription = null,
                                        tint = itemColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    if (selectedCategoryId != category.id) {
                                        selectedCategoryId = category.id
                                        selectedSubcategoryId = null
                                        if (name == lastAutoFilledServiceName) {
                                            name = ""
                                            lastAutoFilledServiceName = null
                                        }
                                    }
                                    categoryDropdownExpanded = false
                                },
                                modifier = Modifier.testTag("dialog_category_option_${category.id}")
                            )
                        }

                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Uncategorized",
                                    color = if (selectedCategoryId == null) ElegantPrimary else ElegantTextSecondary,
                                    fontWeight = if (selectedCategoryId == null) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Category,
                                    contentDescription = null,
                                    tint = ElegantTextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                selectedCategoryId = null
                                selectedSubcategoryId = null
                                if (name == lastAutoFilledServiceName) {
                                    name = ""
                                    lastAutoFilledServiceName = null
                                }
                                categoryDropdownExpanded = false
                            }
                        )
                    }
                }

                // 2. Service / Subcategory Dropdown (shows services under selected Category)
                if (selectedCategoryId != null) {
                    ExposedDropdownMenuBox(
                        expanded = serviceDropdownExpanded,
                        onExpandedChange = { serviceDropdownExpanded = !serviceDropdownExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val catColor = selectedCategory?.let { CategoryVisuals.colorFor(it.colorHex) } ?: ElegantPrimary
                        val serviceDisplayValue = when {
                            selectedService != null -> selectedService.name
                            availableServices.isEmpty() -> "No services in ${selectedCategory?.name ?: "category"}"
                            else -> "Select service (or custom)"
                        }

                        OutlinedTextField(
                            value = serviceDisplayValue,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Service / Subcategory") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.SubdirectoryArrowRight,
                                    contentDescription = null,
                                    tint = if (selectedService != null) catColor else ElegantTextSecondary
                                )
                            },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = serviceDropdownExpanded)
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = textFieldColors,
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                                .fillMaxWidth()
                                .testTag("expense_service_dropdown")
                        )

                        ExposedDropdownMenu(
                            expanded = serviceDropdownExpanded,
                            onDismissRequest = { serviceDropdownExpanded = false },
                            containerColor = ElegantDarkSurface
                        ) {
                            availableServices.forEach { service ->
                                val isSelected = selectedSubcategoryId == service.id
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = service.name,
                                            color = if (isSelected) catColor else ElegantTextPrimary,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (isSelected) Icons.Default.Check else Icons.Default.SubdirectoryArrowRight,
                                            contentDescription = null,
                                            tint = if (isSelected) catColor else ElegantTextMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    onClick = {
                                        selectedSubcategoryId = service.id
                                        if (name.isBlank() || name == lastAutoFilledServiceName) {
                                            name = service.name
                                            lastAutoFilledServiceName = service.name
                                            nameError = false
                                        }
                                        serviceDropdownExpanded = false
                                    },
                                    modifier = Modifier.testTag("dialog_service_option_${service.id}")
                                )
                            }

                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (availableServices.isEmpty()) {
                                            "Custom Expense (Add services in Settings)"
                                        } else {
                                            "Custom / Other"
                                        },
                                        color = if (selectedSubcategoryId == null) ElegantPrimary else ElegantTextSecondary,
                                        fontWeight = if (selectedSubcategoryId == null) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    selectedSubcategoryId = null
                                    if (name == lastAutoFilledServiceName) {
                                        name = ""
                                        lastAutoFilledServiceName = null
                                    }
                                    serviceDropdownExpanded = false
                                },
                                modifier = Modifier.testTag("dialog_service_option_custom")
                            )
                        }
                    }
                }

                // Name Field
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (it != lastAutoFilledServiceName) {
                            lastAutoFilledServiceName = null
                        }
                        if (nameError && it.isNotBlank()) nameError = false
                    },
                    label = { Text("Expense Name *") },
                    placeholder = { Text("e.g. Lunch, Bus Fare, Wifi Bill", color = ElegantTextMuted) },
                    leadingIcon = {
                        Icon(Icons.Default.Label, contentDescription = null, tint = ElegantPrimary)
                    },
                    isError = nameError,
                    supportingText = if (nameError) {
                        { Text("Expense name is required", color = ExpenseRose) }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_name_input")
                )

                // Amount (Taka) Field
                OutlinedTextField(
                    value = takaStr,
                    onValueChange = {
                        if (it.isEmpty() || it.all { char -> char.isDigit() }) {
                            takaStr = it
                            if (takaError && it.isNotBlank()) takaError = false
                        }
                    },
                    label = { Text("Amount (Taka) *") },
                    placeholder = { Text("0", color = ElegantTextMuted) },
                    prefix = { Text("৳ ", fontWeight = FontWeight.Bold, color = ElegantPrimary) },
                    isError = takaError,
                    supportingText = if (takaError) {
                        { Text("Please enter a valid amount", color = ExpenseRose) }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_taka_input")
                )

                // Comment Field
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Note (Optional)") },
                    placeholder = { Text("e.g. Cash, Market, Approx", color = ElegantTextMuted) },
                    leadingIcon = {
                        Icon(Icons.Default.Description, contentDescription = null, tint = ElegantTextSecondary)
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_comment_input")
                )

                // Paid / Status Switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { isPaid = !isPaid }
                        .background(ElegantDarkSurfaceVariant.copy(alpha = 0.4f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .then(
                                if (isPaid) {
                                    Modifier.background(ElegantPrimary)
                                } else {
                                    Modifier.border(2.dp, ElegantDarkOutlineVariant, RoundedCornerShape(7.dp))
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isPaid) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Paid",
                                tint = ElegantOnPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Mark as Paid (Checked)",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ElegantTextPrimary
                        )
                        Text(
                            text = if (isPaid) "Counted under Paid Live Tracking" else "Remains under Pending Cost",
                            style = MaterialTheme.typography.bodySmall,
                            color = ElegantTextSecondary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val isNameValid = name.isNotBlank()
                    val takaVal = takaStr.toIntOrNull()
                    val isTakaValid = takaVal != null && takaVal >= 0

                    nameError = !isNameValid
                    takaError = !isTakaValid

                    if (isNameValid && isTakaValid) {
                        onSave(
                            name,
                            takaVal ?: 0,
                            comment,
                            isPaid,
                            selectedDateKey,
                            selectedCategoryId,
                            selectedSubcategoryId
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElegantPrimary,
                    contentColor = ElegantOnPrimary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("save_expense_button")
            ) {
                Text(if (isEditing) "Update Expense" else "Save Expense", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_expense_button")
            ) {
                Text("Cancel", color = ElegantTextSecondary)
            }
        },
        containerColor = ElegantDarkSurface,
        shape = RoundedCornerShape(22.dp)
    )
}
