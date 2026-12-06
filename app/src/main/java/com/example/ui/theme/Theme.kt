package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val ElegantColorScheme = darkColorScheme(
    primary = ElegantPrimary,
    onPrimary = ElegantOnPrimary,
    primaryContainer = ElegantPrimaryContainer,
    onPrimaryContainer = ElegantOnPrimaryContainer,
    secondary = ElegantSecondary,
    onSecondary = ElegantOnSecondary,
    secondaryContainer = ElegantSecondaryContainer,
    onSecondaryContainer = ElegantOnSecondaryContainer,
    tertiary = ExpenseRose,
    onTertiary = Color(0xFF601410),
    tertiaryContainer = ExpenseRoseContainer,
    onTertiaryContainer = Color(0xFFF9DEDC),
    background = ElegantDarkBg,
    onBackground = ElegantTextPrimary,
    surface = ElegantDarkSurface,
    onSurface = ElegantTextPrimary,
    surfaceVariant = ElegantDarkSurfaceVariant,
    onSurfaceVariant = ElegantTextSecondary,
    outline = ElegantDarkOutline,
    outlineVariant = Color(0xFF49454F).copy(alpha = 0.5f),
    error = ExpenseRose,
    onError = Color(0xFF601410),
    errorContainer = ExpenseRoseContainer,
    onErrorContainer = Color(0xFFF9DEDC)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Default to true for the Elegant Dark design aesthetic
    dynamicColor: Boolean = false, // Set false for consistent brand styling
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ElegantColorScheme,
        typography = Typography,
        content = content
    )
}

