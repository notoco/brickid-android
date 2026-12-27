package com.tomasz.brickscanner.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.tomasz.brickscanner.R

// Values come from DESIGN.md, shared by all of the user's apps.
class AccentTone(accent: Long, soft: Long, onAccent: Long) {
    val accent = Color(accent)
    val soft = Color(soft)
    val onAccent = Color(onAccent)
}

enum class Accent(val key: String, val light: AccentTone, val dark: AccentTone) {
    // GREEN/BLUE/RED/YELLOW are nudged to the official LDraw base brick hues
    // (codes 2/1/4/14 — the lowest, foundational color codes, i.e. the
    // colors that "always existed") instead of DESIGN.md's generic palette —
    // verified against LDConfig.ldr: github.com/pybricks/ldraw, Red #B40000,
    // Blue #1E5AA8, Green #00852B, Yellow #FAC80A. Worth being recognizably
    // "LEGO" in an app about LEGO. Yellow's light onAccent is dark instead
    // of white (same as its dark-mode tone already was) since true LEGO
    // yellow is too bright for white text.
    GREEN("green", AccentTone(0xFF00852B, 0xFFD8ECD6, 0xFFFFFFFF), AccentTone(0xFFA4DC9F, 0xFF24402C, 0xFF10240F)),
    EMERALD("emerald", AccentTone(0xFF00743C, 0xFFC6EFD0, 0xFFFFFFFF), AccentTone(0xFF00FC89, 0xFF044A25, 0xFF011C0A)),
    TEAL("teal", AccentTone(0xFF037266, 0xFFB7F1E6, 0xFFFFFFFF), AccentTone(0xFF07FAE1, 0xFF014840, 0xFF001B17)),
    CYAN("cyan", AccentTone(0xFF02707E, 0xFFB5EFF9, 0xFFFFFFFF), AccentTone(0xFF0FE3FE, 0xFF01464F, 0xFF001A1E)),
    AZURE("azure", AccentTone(0xFF056B9F, 0xFFCAE8FE, 0xFFFFFFFF), AccentTone(0xFF29B2FF, 0xFF014263, 0xFF001829)),
    BLUE("blue", AccentTone(0xFF1E5AA8, 0xFFD5E4FE, 0xFFFFFFFF), AccentTone(0xFF77A6FE, 0xFF223B6C, 0xFF09152C)),
    INDIGO("indigo", AccentTone(0xFF520BFF, 0xFFDDE1FE, 0xFFFFFFFF), AccentTone(0xFF959DFE, 0xFF34366B, 0xFF12132C)),
    VIOLET("violet", AccentTone(0xFF8500FD, 0xFFE5DDFF, 0xFFFFFFFF), AccentTone(0xFFB393FE, 0xFF423166, 0xFF18102A)),
    PURPLE("purple", AccentTone(0xFFA303D6, 0xFFF1D8FF, 0xFFFFFFFF), AccentTone(0xFFD680FF, 0xFF4E2D5E, 0xFF1E0E26)),
    MAGENTA("magenta", AccentTone(0xFFB300A4, 0xFFFCD5F4, 0xFFFFFFFF), AccentTone(0xFFFF69EB, 0xFF582951, 0xFF230C20)),
    PINK("pink", AccentTone(0xFFC10174, 0xFFFED6E5, 0xFFFFFFFF), AccentTone(0xFFFF73B3, 0xFF602640, 0xFF270B18)),
    CRIMSON("crimson", AccentTone(0xFFC7054A, 0xFFFFD8DB, 0xFFFFFFFF), AccentTone(0xFFFF778D, 0xFF632530, 0xFF280B10)),
    RED("red", AccentTone(0xFFB40000, 0xFFFED9D4, 0xFFFFFFFF), AccentTone(0xFFFF7C70, 0xFF642722, 0xFF290B09)),
    ORANGE("orange", AccentTone(0xFFA64701, 0xFFFEDAC9, 0xFFFFFFFF), AccentTone(0xFFFF8139, 0xFF622B0A, 0xFF280D02)),
    AMBER("amber", AccentTone(0xFF8C5A03, 0xFFFCDDB8, 0xFFFFFFFF), AccentTone(0xFFFEA702, 0xFF553502, 0xFF221200)),
    YELLOW("yellow", AccentTone(0xFFFAC80A, 0xFFECE5B7, 0xFF2B2300), AccentTone(0xFFFAC80A, 0xFF463D01, 0xFF1B1600)),
    LIME("lime", AccentTone(0xFF4F7002, 0xFFD8EBC0, 0xFFFFFFFF), AccentTone(0xFFB0F302, 0xFF304503, 0xFF101A01)),
    GRAPHITE("graphite", AccentTone(0xFF4A4F55, 0xFFDFE2E6, 0xFFFFFFFF), AccentTone(0xFFD3D8DE, 0xFF3A3F45, 0xFF15181B));

    fun tone(dark: Boolean) = if (dark) this.dark else light

    companion object {
        fun of(key: String?) = entries.firstOrNull { it.key == key } ?: GREEN
    }
}

// Every role is given: one left out falls back to Material's own purple.
private fun scheme(tone: AccentTone, dark: Boolean): ColorScheme {
    val ground = if (dark) Color(0xFF000000) else Color(0xFFF2F6F0)
    val card = if (dark) Color(0xFF121A14) else Color(0xFFFFFFFF)
    val ink = if (dark) Color(0xFFE9EFE8) else Color(0xFF18211B)
    val soft = if (dark) Color(0xFF9EADA1) else Color(0xFF58655C)
    val line = if (dark) Color(0xFF29332B) else Color(0xFFE1E8DF)
    val tip = if (dark) Color(0xFF1B241D) else Color(0xFFEBEEE4)
    return (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = tone.accent, onPrimary = tone.onAccent, primaryContainer = tone.soft, onPrimaryContainer = tone.accent,
        secondary = tone.accent, onSecondary = tone.onAccent, secondaryContainer = tone.soft, onSecondaryContainer = tone.accent,
        tertiary = tone.accent, onTertiary = tone.onAccent, tertiaryContainer = tone.soft, onTertiaryContainer = tone.accent,
        inversePrimary = tone.soft,
        background = ground, onBackground = ink,
        surface = card, onSurface = ink, surfaceVariant = tip, onSurfaceVariant = soft, surfaceTint = card,
        surfaceDim = ground, surfaceBright = card,
        surfaceContainerLowest = card, surfaceContainerLow = card, surfaceContainer = card,
        surfaceContainerHigh = card, surfaceContainerHighest = tip,
        inverseSurface = ink, inverseOnSurface = ground,
        outline = line, outlineVariant = line,
        error = if (dark) Color(0xFFFFB4AB) else Color(0xFFB3261E),
        onError = if (dark) Color(0xFF690005) else Color(0xFFFFFFFF)
    )
}

private fun text(size: Int, weight: FontWeight, line: Float) =
    TextStyle(fontSize = size.sp, fontWeight = weight, lineHeight = (size * line).sp, letterSpacing = 0.sp)

private val AppTypography = Typography(
    headlineMedium = text(28, FontWeight.Bold, 1.25f),
    headlineSmall = text(20, FontWeight.SemiBold, 1.25f), // titles of AlertDialog
    titleLarge = text(20, FontWeight.SemiBold, 1.25f),
    titleMedium = text(18, FontWeight.SemiBold, 1.25f),
    titleSmall = text(16, FontWeight.Medium, 1.5f),
    bodyLarge = text(16, FontWeight.Normal, 1.5f),
    bodyMedium = text(16, FontWeight.Normal, 1.5f),
    bodySmall = text(14, FontWeight.Normal, 1.5f),
    labelLarge = text(16, FontWeight.Medium, 1.5f),
    labelMedium = text(15, FontWeight.Normal, 1.5f),
    labelSmall = text(12, FontWeight.Medium, 1.5f)
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(14.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

// A custom app-specific appearance — DESIGN.md ch. 6 "Własne wyglądy". BrickID
// is an app about LEGO, so its one own appearance leans into that: bold
// rounded catalog-style lettering (Fredoka, OFL-licensed — see
// licenses/Fredoka-OFL.txt) on headings, and the four authentic LDraw brick
// colors (see the Accent enum's own comment above) instead of a user-picked
// accent. It forces light (LEGO catalogs are printed on white), like the
// rule allows ("Wygląd sam ustala, czy jest jasny, czy ciemny").
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private val FredokaFamily = FontFamily(
    Font(R.font.fredoka, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.fredoka, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700)))
)

private val LegoTypography = AppTypography.copy(
    headlineMedium = AppTypography.headlineMedium.copy(fontFamily = FredokaFamily),
    headlineSmall = AppTypography.headlineSmall.copy(fontFamily = FredokaFamily),
    titleLarge = AppTypography.titleLarge.copy(fontFamily = FredokaFamily),
    titleMedium = AppTypography.titleMedium.copy(fontFamily = FredokaFamily)
)

// Fixed, not user-pickable — see the Accent enum's own LDraw-sourced values.
private val LegoRed = AccentTone(0xFFB40000, 0xFFFED9D4, 0xFFFFFFFF)

private fun legoScheme(): ColorScheme = scheme(LegoRed, dark = false)

// Whether the "lego" custom appearance is active right now — lets a handful
// of prominent icons (bottom nav, see AppRoot) pick up a colored "stud"
// backdrop instead of changing Tabler Icons' whole icon set for one theme.
val LocalLegoStyle = compositionLocalOf { false }

// [themeOverride]: "system", "light", "dark", or "lego" (DESIGN.md ch. 6
// "Własne wyglądy"); [accent]: a key of [Accent]; [textScale]: 0.9, 1, 1.15 or 1.3.
@Composable
fun BrickScanTheme(themeOverride: String = "system", accent: String = "green", textScale: Float = 1f, content: @Composable () -> Unit) {
    val lego = themeOverride == "lego"
    val dark = when (themeOverride) {
        "light" -> false
        "dark" -> true
        "lego" -> false
        else -> isSystemInDarkTheme()
    }
    // The icons of the system bars follow the app's theme, not only the phone's.
    val view = LocalView.current
    val window = (view.context as? Activity)?.window
    if (window != null) {
        SideEffect {
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale * textScale),
        LocalLegoStyle provides lego
    ) {
        MaterialTheme(
            colorScheme = if (lego) legoScheme() else scheme(Accent.of(accent).tone(dark), dark),
            typography = if (lego) LegoTypography else AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
