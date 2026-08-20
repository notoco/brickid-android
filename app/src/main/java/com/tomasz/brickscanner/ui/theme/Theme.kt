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

private val LightColors = lightColorScheme(
    primary = SoftBlue,
    onPrimary = Color.White,
    secondary = Color(0xFF2B2B2B)
)

private val DarkColors = darkColorScheme(
    primary = SoftBlueLight,
    onPrimary = Color(0xFF0B2942)
)

@Composable
fun BrickScanTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) DarkColors else LightColors
    MaterialTheme(colorScheme = colors, content = content)
}
