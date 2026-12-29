package com.carbrowser.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.carbrowser.app.model.BrowserTheme

val EmeraldPrimary = Color(0xFF10B981)
val EmeraldBright = Color(0xFF34D399)
val EmeraldGlow = Color(0xFF065F46)
val ObsidianBlack = Color(0xFF000000)
val GlassTop = Color(0xFF151820)
val GlassBottom = Color(0xFF0A0C10)
val SpecularBorderTop = Color(0xFF343B48)
val SpecularBorderBottom = Color(0xFF181B22)
val PureWhite = Color(0xFFFFFFFF)
val DeepInk = Color(0xFF050507)

/** Converts a Compose [Color] to its highest-WCAG-contrast foreground color (white or deep ink). */
fun adaptiveOnColor(background: Color): Color {
    val argb = background.toArgb().toLong() and 0xFFFFFFFFL
    return Color(AdaptiveContrast.onColorArgb(argb))
}

/** Converts a Compose [Color] to a high-legibility secondary label color suited to its background. */
fun adaptiveMutedColor(background: Color): Color {
    val argb = background.toArgb().toLong() and 0xFFFFFFFFL
    return Color(AdaptiveContrast.mutedOnColorArgb(argb))
}

/** Returns true when the surface is dark enough to require white typography. */
fun isDarkSurface(background: Color): Boolean {
    val argb = background.toArgb().toLong() and 0xFFFFFFFFL
    return AdaptiveContrast.isDark(argb)
}

/**
 * Pure AMOLED black (#000000) theme with pure white (#FFFFFF) typography
 * and precision automotive obsidian-glass elevation tones.
 */
private val AmoledColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = adaptiveOnColor(EmeraldPrimary),
    primaryContainer = Color(0xFF07291E),
    onPrimaryContainer = PureWhite,
    secondary = Color(0xFF38BDF8),
    onSecondary = adaptiveOnColor(Color(0xFF38BDF8)),
    secondaryContainer = Color(0xFF141820),
    onSecondaryContainer = PureWhite,
    background = ObsidianBlack,
    onBackground = PureWhite,
    surface = Color(0xFF07080B),
    onSurface = PureWhite,
    surfaceVariant = Color(0xFF12151C),
    onSurfaceVariant = Color(0xFFB8C0CC),
    outline = Color(0xFF282E3A),
    error = Color(0xFFEF4444),
    onError = adaptiveOnColor(Color(0xFFEF4444))
)

private val CarDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = adaptiveOnColor(EmeraldPrimary),
    primaryContainer = Color(0xFF0A3A2B),
    onPrimaryContainer = PureWhite,
    secondary = Color(0xFF38BDF8),
    onSecondary = adaptiveOnColor(Color(0xFF38BDF8)),
    secondaryContainer = Color(0xFF1E2633),
    onSecondaryContainer = PureWhite,
    background = Color(0xFF0B0F15),
    onBackground = PureWhite,
    surface = Color(0xFF131822),
    onSurface = PureWhite,
    surfaceVariant = Color(0xFF1D2432),
    onSurfaceVariant = Color(0xFFB8C2D1),
    outline = Color(0xFF313D50),
    error = Color(0xFFF87171),
    onError = adaptiveOnColor(Color(0xFFF87171))
)

private val DaylightColorScheme = lightColorScheme(
    primary = Color(0xFF047857),
    onPrimary = PureWhite,
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = DeepInk,
    secondary = Color(0xFF0369A1),
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFFE2E8F0),
    onSecondaryContainer = DeepInk,
    background = Color(0xFFF8FAFC),
    onBackground = DeepInk,
    surface = PureWhite,
    onSurface = DeepInk,
    surfaceVariant = Color(0xFFE8EEF5),
    onSurfaceVariant = Color(0xFF334155),
    outline = Color(0xFFCBD5E1),
    error = Color(0xFFB91C1C),
    onError = PureWhite
)

@Composable
fun CarBrowserTheme(
    browserTheme: BrowserTheme = BrowserTheme.AMOLED,
    content: @Composable () -> Unit
) {
    val colorScheme = when (browserTheme) {
        BrowserTheme.AMOLED -> AmoledColorScheme
        BrowserTheme.DARK -> CarDarkColorScheme
        BrowserTheme.LIGHT -> DaylightColorScheme
    }
    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
