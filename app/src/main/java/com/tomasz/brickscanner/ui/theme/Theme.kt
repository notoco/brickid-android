package com.tomasz.brickscanner.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val BrickRed = Color(0xFFD01012)
private val BrickRedLight = Color(0xFFFF5A5C)

private val LightColors = lightColorScheme(
    primary = BrickRed,
    onPrimary = Color.White,
    secondary = Color(0xFF2B2B2B)
)

private val DarkColors = darkColorScheme(
    primary = BrickRedLight,
    onPrimary = Color.Black
)

@Composable
fun BrickScanTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) DarkColors else LightColors
    MaterialTheme(colorScheme = colors, content = content)
}
