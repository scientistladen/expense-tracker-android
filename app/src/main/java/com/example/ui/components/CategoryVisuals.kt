package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Curated icons and colors for user-managed expense categories.
 */
object CategoryVisuals {

    val colorOptions: List<Long> = listOf(
        0xFFF2B8B5, // Rose
        0xFFD0BCFF, // Lavender
        0xFFB6C4FF, // Periwinkle
        0xFFA8DAB5, // Mint
        0xFFFDD663, // Amber
        0xFFF8BBD0, // Pink
        0xFF80DEEA, // Cyan
        0xFFCAC4D0  // Neutral Silver
    )

    val iconOptions: List<Pair<String, String>> = listOf(
        "restaurant" to "Food",
        "home" to "Home",
        "receipt" to "Bills",
        "shopping_bag" to "Shop",
        "directions_car" to "Travel",
        "person" to "Personal",
        "bolt" to "Utility",
        "medical" to "Health",
        "school" to "Study",
        "savings" to "Saving",
        "flight" to "Trip",
        "category" to "Other"
    )

    fun iconFor(iconKey: String): ImageVector {
        return when (iconKey) {
            "restaurant" -> Icons.Default.Restaurant
            "home" -> Icons.Default.Home
            "receipt" -> Icons.Default.ReceiptLong
            "shopping_bag" -> Icons.Default.ShoppingBag
            "directions_car" -> Icons.Default.DirectionsCar
            "person" -> Icons.Default.Person
            "bolt" -> Icons.Default.Bolt
            "medical" -> Icons.Default.LocalHospital
            "school" -> Icons.Default.School
            "savings" -> Icons.Default.Savings
            "flight" -> Icons.Default.Flight
            else -> Icons.Default.Category
        }
    }

    fun colorFor(colorHex: Long): Color = Color(colorHex)
}
