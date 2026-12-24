package com.tomasz.brickscanner.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Same muted-green palette as the Przepisnik app, so the two look like one
// family — plus a true-black background in dark mode for OLED screens
// (a plain dark gray background doesn't save battery the way pure black
// does, and defeats the point of an "AMOLED" dark theme).
private val GreenAccent = Color(0xFF2F7040)
private val GreenAccentContainer = Color(0xFFD8ECD6)
private val GreenAccentDark = Color(0xFFA4DC9F)
private val GreenAccentContainerDark = Color(0xFF24402C)

private val LightColors = lightColorScheme(
    primary = GreenAccent,
    onPrimary = Color.White,
    primaryContainer = GreenAccentContainer,
    onPrimaryContainer = Color(0xFF17361F),
    // Przepisnik's palette has one accent, not Material's usual
    // primary/secondary/tertiary split — secondary and tertiary mirror
    // primary so nothing falls back to Material's baseline purple (chip
    // selection, category badges, the nav-bar selected indicator all read
    // one of these roles).
    secondary = GreenAccent,
    onSecondary = Color.White,
    secondaryContainer = GreenAccentContainer,
    onSecondaryContainer = Color(0xFF17361F),
    tertiary = GreenAccent,
    onTertiary = Color.White,
    tertiaryContainer = GreenAccentContainer,
    onTertiaryContainer = Color(0xFF17361F),
    background = Color(0xFFF2F6F0),
    onBackground = Color(0xFF18211B),
    surface = Color.White,
    onSurface = Color(0xFF18211B),
    surfaceVariant = Color(0xFFEBEEE4),
    onSurfaceVariant = Color(0xFF58655C),
    outline = Color(0xFFE1E8DF),
    outlineVariant = Color(0xFFE1E8DF)
)

private val DarkColors = darkColorScheme(
    primary = GreenAccentDark,
    onPrimary = Color(0xFF10240F),
    primaryContainer = GreenAccentContainerDark,
    onPrimaryContainer = GreenAccentContainer,
    secondary = GreenAccentDark,
    onSecondary = Color(0xFF10240F),
    secondaryContainer = GreenAccentContainerDark,
    onSecondaryContainer = GreenAccentContainer,
    tertiary = GreenAccentDark,
    onTertiary = Color(0xFF10240F),
    tertiaryContainer = GreenAccentContainerDark,
    onTertiaryContainer = GreenAccentContainer,
    background = Color.Black,
    onBackground = Color(0xFFE9EFE8),
    // Pure black would make each item's own tile invisible against the
    // screen background — surface stays a hair off-black so tiles still
    // read as separate cards, same effect as Memiarnia's list.
    surface = Color(0xFF121A14),
    onSurface = Color(0xFFE9EFE8),
    surfaceVariant = Color(0xFF1A221C),
    onSurfaceVariant = Color(0xFF9EADA1),
    outline = Color(0xFF29332B),
    outlineVariant = Color(0xFF29332B)
)

// Rounder than Material's defaults, to match Przepisnik/Memiarnia's
// pill-and-tile look (Card uses `medium`, chips use `small`).
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

// [themeOverride] is Settings > Appearance's raw stored value:
// "system" (follow the OS), "light", or "dark".
@Composable
fun BrickScanTheme(themeOverride: String = "system", content: @Composable () -> Unit) {
    val useDark = when (themeOverride) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    val colors = if (useDark) DarkColors else LightColors
    MaterialTheme(colorScheme = colors, shapes = AppShapes, content = content)
}
