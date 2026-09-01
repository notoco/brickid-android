package com.tomasz.brickscanner.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Soft sky blue instead of a loud saturated red/brand color — easier on the
// eyes across many filled buttons. The launcher icon keeps its own red.
private val SoftBlue = Color(0xFF4A7FB5)
private val SoftBlueLight = Color(0xFF9AC4EE)

// lightColorScheme()/darkColorScheme() only fill in the named params you pass
// — primaryContainer is left at Material's baseline purple otherwise, which
// is what was showing up on the "answered correctly" feedback chip.
private val LightColors = lightColorScheme(
    primary = SoftBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E4F5),
    onPrimaryContainer = Color(0xFF163654),
    secondary = Color(0xFF2B2B2B)
)

private val DarkColors = darkColorScheme(
    primary = SoftBlueLight,
    onPrimary = Color(0xFF0B2942),
    primaryContainer = Color(0xFF2E4864),
    onPrimaryContainer = Color(0xFFD6E4F5)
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
    MaterialTheme(colorScheme = colors, content = content)
}
