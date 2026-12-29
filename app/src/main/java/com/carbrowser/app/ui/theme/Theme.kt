package com.carbrowser.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import com.carbrowser.app.model.BrowserTheme

/** Popular automotive night-drive infotainment palette: Electric Sapphire Blue on pure AMOLED black. */
val AutoBluePrimary = Color(0xFF3B82F6)
val AutoBlueSolid = Color(0xFF2563EB)
val ObsidianBlack = Color(0xFF000000)
val PureWhite = Color(0xFFFFFFFF)
val DeepInk = Color(0xFF050507)

/** Semantic surface, bevel, border, and overlay design tokens (no raw hex literals in UI code). */
@Immutable
data class CarBrowserTokens(
    val glassTop: Color,
    val glassBottom: Color,
    val borderSpecularTop: Color,
    val borderSpecularBottom: Color,
    val statusActiveBg: Color,
    val statusInactiveBg: Color,
    val overlayScrim: Color,
    val overlayBorder: Color,
    val overlayContent: Color,
    val medallionRim: Color
)

private val AmoledTokens = CarBrowserTokens(
    glassTop = Color(0xFF171B24),
    glassBottom = Color(0xFF0A0C10),
    borderSpecularTop = Color(0xFF384050),
    borderSpecularBottom = Color(0xFF151820),
    statusActiveBg = Color(0xFF0B1F42),
    statusInactiveBg = Color(0xFF141822),
    overlayScrim = Color(0xC7000000),
    overlayBorder = Color(0x47FFFFFF),
    overlayContent = PureWhite,
    medallionRim = Color(0x40FFFFFF)
)

private val CarDarkTokens = CarBrowserTokens(
    glassTop = Color(0xFF1A2233),
    glassBottom = Color(0xFF0F141F),
    borderSpecularTop = Color(0xFF3E4C66),
    borderSpecularBottom = Color(0xFF1A2233),
    statusActiveBg = Color(0xFF0F2B5C),
    statusInactiveBg = Color(0xFF1C2436),
    overlayScrim = Color(0xC7000000),
    overlayBorder = Color(0x47FFFFFF),
    overlayContent = PureWhite,
    medallionRim = Color(0x40FFFFFF)
)

private val DaylightTokens = CarBrowserTokens(
    glassTop = PureWhite,
    glassBottom = Color(0xFFEFF3F8),
    borderSpecularTop = Color(0xFFCBD5E1),
    borderSpecularBottom = Color(0xFFD8E0EA),
    statusActiveBg = Color(0xFFDBEAFE),
    statusInactiveBg = Color(0xFFE2E8F0),
    overlayScrim = Color(0xCC0F172A),
    overlayBorder = Color(0x47FFFFFF),
    overlayContent = PureWhite,
    medallionRim = Color(0x33000000)
)

val LocalCarBrowserTokens = staticCompositionLocalOf { AmoledTokens }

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

private val AmoledColorScheme = darkColorScheme(
    primary = AutoBluePrimary,
    onPrimary = PureWhite,
    primaryContainer = Color(0xFF0A1D3E),
    onPrimaryContainer = PureWhite,
    secondary = Color(0xFF38BDF8),
    onSecondary = adaptiveOnColor(Color(0xFF38BDF8)),
    secondaryContainer = Color(0xFF141820),
    onSecondaryContainer = PureWhite,
    background = ObsidianBlack,
    onBackground = PureWhite,
    surface = Color(0xFF07090D),
    onSurface = PureWhite,
    surfaceVariant = Color(0xFF11151E),
    onSurfaceVariant = Color(0xFFB8C2D1),
    outline = Color(0xFF252E3F),
    error = Color(0xFFEF4444),
    onError = adaptiveOnColor(Color(0xFFEF4444))
)

private val CarDarkColorScheme = darkColorScheme(
    primary = AutoBluePrimary,
    onPrimary = PureWhite,
    primaryContainer = Color(0xFF0F2B5C),
    onPrimaryContainer = PureWhite,
    secondary = Color(0xFF38BDF8),
    onSecondary = adaptiveOnColor(Color(0xFF38BDF8)),
    secondaryContainer = Color(0xFF1E2633),
    onSecondaryContainer = PureWhite,
    background = Color(0xFF0A0F18),
    onBackground = PureWhite,
    surface = Color(0xFF121826),
    onSurface = PureWhite,
    surfaceVariant = Color(0xFF1C2436),
    onSurfaceVariant = Color(0xFFB8C2D1),
    outline = Color(0xFF2F3E58),
    error = Color(0xFFF87171),
    onError = adaptiveOnColor(Color(0xFFF87171))
)

private val DaylightColorScheme = lightColorScheme(
    primary = AutoBlueSolid,
    onPrimary = PureWhite,
    primaryContainer = Color(0xFFDBEAFE),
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
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current

    val effectiveDark = when (browserTheme) {
        BrowserTheme.AMOLED, BrowserTheme.DARK -> true
        BrowserTheme.LIGHT -> false
        BrowserTheme.SYSTEM -> systemDark
    }

    val colorScheme = if (useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (effectiveDark) dynamicDarkColorScheme(context).let { base ->
            if (browserTheme == BrowserTheme.AMOLED) base.copy(background = ObsidianBlack) else base
        } else {
            dynamicLightColorScheme(context)
        }
    } else {
        when (browserTheme) {
            BrowserTheme.AMOLED -> AmoledColorScheme
            BrowserTheme.DARK -> CarDarkColorScheme
            BrowserTheme.LIGHT -> DaylightColorScheme
            BrowserTheme.SYSTEM -> if (systemDark) AmoledColorScheme else DaylightColorScheme
        }
    }

    val tokens = when (browserTheme) {
        BrowserTheme.AMOLED -> AmoledTokens
        BrowserTheme.DARK -> CarDarkTokens
        BrowserTheme.LIGHT -> DaylightTokens
        BrowserTheme.SYSTEM -> if (systemDark) AmoledTokens else DaylightTokens
    }

    CompositionLocalProvider(LocalCarBrowserTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
