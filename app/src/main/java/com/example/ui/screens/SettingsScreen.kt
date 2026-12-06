package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.SubdirectoryArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CategoryModel
import com.example.data.model.SubcategoryModel
import com.example.ui.components.CategoryVisuals
import com.example.ui.theme.BalancePeriwinkle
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
import com.example.ui.viewmodel.SettingsCategoryItem

/**
 * Settings Screen optimized with flat Surface cards, LazyColumn contentType reuse,
 * pre-grouped SettingsCategoryItem items, and LazyRow service chips for 60/120fps scrolling.
 */
@Composable
fun SettingsScreen(
    accountDisplayName: String,
    accountEmail: String,
    isSyncingCloud: Boolean,
    categoryItems: List<SettingsCategoryItem>,
    onSignOutClick: () -> Unit,
    onAddCategory: () -> Unit,
    onEditCategory: (CategoryModel) -> Unit,
    onToggleCategoryActive: (categoryId: String, active: Boolean) -> Unit,
    onDeleteCategory: (CategoryModel) -> Unit,
    onAddSubcategory: (CategoryModel) -> Unit,
    onEditSubcategory: (SubcategoryModel) -> Unit,
    onToggleSubcategoryActive: (subcategoryId: String, active: Boolean) -> Unit,
    onDeleteSubcategory: (SubcategoryModel) -> Unit,
    modifier: Modifier = Modifier
) {
    val expandedCategories = remember { mutableStateMapOf<String, Boolean>() }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ElegantDarkBg)
            .testTag("settings_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Account & Cloud Sync Card
        item(key = "account_profile_card", contentType = "account_card") {
            AccountProfileCard(
                accountDisplayName = accountDisplayName,
                accountEmail = accountEmail,
                isSyncingCloud = isSyncingCloud,
                onSignOutClick = onSignOutClick
            )
        }

        // Categories Header Card
        item(key = "settings_header_card", contentType = "settings_header") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ElegantDarkSurface,
                border = BorderStroke(1.dp, ElegantDarkOutline.copy(alpha = 0.35f)),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Text(
                            text = "Categories & Services",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = ElegantTextPrimary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Organize categories and list services under each category for quick dropdown selection when logging expenses.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ElegantTextSecondary
                        )
                    }

                    Button(
                        onClick = onAddCategory,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElegantPrimary,
                            contentColor = ElegantOnPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("add_category_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }

        if (categoryItems.isEmpty()) {
            item(key = "settings_empty_categories", contentType = "settings_empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(ElegantDarkSurfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Category,
                                contentDescription = null,
                                tint = ElegantPrimary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "No categories configured",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ElegantTextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Create categories and add services under them to populate the expense entry dropdowns.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ElegantTextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(
                items = categoryItems,
                key = { it.category.id },
                contentType = { "category_card" }
            ) { item ->
                val isManageExpanded = expandedCategories[item.category.id] == true
                SettingsCategoryCard(
                    category = item.category,
                    services = item.services,
                    isManageExpanded = isManageExpanded,
                    onToggleExpand = {
                        expandedCategories[item.category.id] = !isManageExpanded
                    },
                    onExpand = {
                        expandedCategories[item.category.id] = true
                    },
                    onEditCategory = onEditCategory,
                    onToggleCategoryActive = onToggleCategoryActive,
                    onDeleteCategory = onDeleteCategory,
                    onAddSubcategory = onAddSubcategory,
                    onEditSubcategory = onEditSubcategory,
                    onToggleSubcategoryActive = onToggleSubcategoryActive,
                    onDeleteSubcategory = onDeleteSubcategory
                )
            }
        }
    }
}

@Composable
private fun AccountProfileCard(
    accountDisplayName: String,
    accountEmail: String,
    isSyncingCloud: Boolean,
    onSignOutClick: () -> Unit
) {
    val resolvedName = accountDisplayName.ifBlank { "Google Account" }
    val avatarInitial = remember(accountDisplayName, accountEmail) {
        (accountDisplayName.ifBlank { accountEmail }.firstOrNull() ?: 'G')
            .uppercaseChar()
            .toString()
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ElegantDarkSurface,
        border = BorderStroke(1.dp, ElegantPrimary.copy(alpha = 0.35f)),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_account_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(ElegantPrimaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = avatarInitial,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = ElegantPrimary
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = resolvedName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ElegantTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (accountEmail.isNotBlank()) {
                        Text(
                            text = accountEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = ElegantTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = BalancePeriwinkle.copy(alpha = 0.14f),
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (isSyncingCloud) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 2.dp,
                                color = BalancePeriwinkle
                            )
                            Text(
                                text = "Syncing",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = BalancePeriwinkle
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.CloudDone,
                                contentDescription = "Cloud Sync Active",
                                tint = BalancePeriwinkle,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Cloud Sync",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = BalancePeriwinkle
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = ElegantDarkOutline.copy(alpha = 0.35f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sign in on any device with this Gmail to restore your data.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = ElegantTextSecondary,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp)
                )

                OutlinedButton(
                    onClick = onSignOutClick,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ExpenseRose.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ExpenseRose),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Sign Out",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsCategoryCard(
    category: CategoryModel,
    services: List<SubcategoryModel>,
    isManageExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onExpand: () -> Unit,
    onEditCategory: (CategoryModel) -> Unit,
    onToggleCategoryActive: (categoryId: String, active: Boolean) -> Unit,
    onDeleteCategory: (CategoryModel) -> Unit,
    onAddSubcategory: (CategoryModel) -> Unit,
    onEditSubcategory: (SubcategoryModel) -> Unit,
    onToggleSubcategoryActive: (subcategoryId: String, active: Boolean) -> Unit,
    onDeleteSubcategory: (SubcategoryModel) -> Unit
) {
    val catColor = CategoryVisuals.colorFor(category.colorHex)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("category_item_${category.id}"),
        shape = RoundedCornerShape(16.dp),
        color = ElegantDarkSurface,
        border = BorderStroke(
            1.dp,
            if (category.active) catColor.copy(alpha = 0.35f) else ElegantDarkOutline.copy(alpha = 0.3f)
        ),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(catColor.copy(alpha = if (category.active) 0.18f else 0.08f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = CategoryVisuals.iconFor(category.iconKey),
                        contentDescription = null,
                        tint = if (category.active) catColor else ElegantTextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = category.name,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp
                        ),
                        color = if (category.active) ElegantTextPrimary else ElegantTextMuted
                    )
                    Text(
                        text = "${services.size} service(s) • ${if (category.active) "Active" else "Hidden"}",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = ElegantTextSecondary
                    )
                }

                Switch(
                    checked = category.active,
                    onCheckedChange = { checked ->
                        onToggleCategoryActive(category.id, checked)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ElegantOnPrimary,
                        checkedTrackColor = ElegantPrimary,
                        uncheckedThumbColor = ElegantTextMuted,
                        uncheckedTrackColor = ElegantDarkSurfaceVariant
                    ),
                    modifier = Modifier.testTag("toggle_category_${category.id}")
                )

                IconButton(
                    onClick = { onEditCategory(category) },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("edit_category_${category.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit ${category.name}",
                        tint = ElegantTextSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }

                IconButton(
                    onClick = { onDeleteCategory(category) },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("delete_category_${category.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete ${category.name}",
                        tint = ExpenseRose.copy(alpha = 0.8f),
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            HorizontalDivider(color = ElegantDarkOutline.copy(alpha = 0.35f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onToggleExpand)
                        .padding(vertical = 2.dp, horizontal = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SubdirectoryArrowRight,
                        contentDescription = null,
                        tint = catColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Services (Subcategories)",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp
                        ),
                        color = ElegantTextSecondary
                    )
                    if (services.isNotEmpty()) {
                        Icon(
                            imageVector = if (isManageExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isManageExpanded) "Collapse services" else "Manage services",
                            tint = ElegantTextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(catColor.copy(alpha = 0.16f))
                        .clickable { onAddSubcategory(category) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("add_service_button_${category.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add service to ${category.name}",
                        tint = catColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Add Service",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp
                        ),
                        color = catColor
                    )
                }
            }

            if (services.isEmpty()) {
                Text(
                    text = "No services added under ${category.name} yet.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = ElegantTextMuted
                )
            } else if (!isManageExpanded) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(
                        items = services,
                        key = { it.id },
                        contentType = { "service_chip" }
                    ) { service ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (service.active) {
                                catColor.copy(alpha = 0.14f)
                            } else {
                                ElegantDarkSurfaceVariant.copy(alpha = 0.4f)
                            },
                            border = BorderStroke(
                                0.8.dp,
                                if (service.active) catColor.copy(alpha = 0.45f) else ElegantDarkOutline.copy(alpha = 0.3f)
                            ),
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onExpand)
                                .testTag("service_chip_${service.id}")
                        ) {
                            Text(
                                text = if (service.active) service.name else "${service.name} (Off)",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = if (service.active) ElegantTextPrimary else ElegantTextMuted,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = isManageExpanded && services.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    services.forEach { service ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ElegantDarkSurfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(0.6.dp, ElegantDarkOutline.copy(alpha = 0.35f)),
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("service_row_${service.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = service.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = if (service.active) ElegantTextPrimary else ElegantTextMuted,
                                    modifier = Modifier.weight(1f)
                                )

                                Switch(
                                    checked = service.active,
                                    onCheckedChange = { checked ->
                                        onToggleSubcategoryActive(service.id, checked)
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = ElegantOnPrimary,
                                        checkedTrackColor = ElegantPrimary,
                                        uncheckedThumbColor = ElegantTextMuted,
                                        uncheckedTrackColor = ElegantDarkSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("toggle_service_${service.id}")
                                )

                                IconButton(
                                    onClick = { onEditSubcategory(service) },
                                    modifier = Modifier
                                        .size(34.dp)
                                        .testTag("edit_service_${service.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit ${service.name}",
                                        tint = ElegantTextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { onDeleteSubcategory(service) },
                                    modifier = Modifier
                                        .size(34.dp)
                                        .testTag("delete_service_${service.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete ${service.name}",
                                        tint = ExpenseRose.copy(alpha = 0.8f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
