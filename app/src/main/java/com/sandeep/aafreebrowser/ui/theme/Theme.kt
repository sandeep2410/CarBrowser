package com.sandeep.aafreebrowser.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.sandeep.aafreebrowser.model.BrowserTheme

val EmeraldPrimary = Color(0xFF10B981)
val EmeraldBright = Color(0xFF34D399)
val EmeraldContainer = Color(0xFF064E3B)
val EmeraldOnContainer = Color(0xFFA7F3D0)

/** True-black AMOLED palette designed for zero pixel-bleed car head-unit displays. */
private val AmoledColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color(0xFF032312),
    primaryContainer = Color(0xFF0A2E21),
    onPrimaryContainer = EmeraldOnContainer,
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF082F49),
    secondaryContainer = Color(0xFF18181F),
    onSecondaryContainer = Color(0xFFF4F4F6),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF4F4F6),
    surface = Color(0xFF09090C),
    onSurface = Color(0xFFF4F4F6),
    surfaceVariant = Color(0xFF14141A),
    onSurfaceVariant = Color(0xFF9CA3AF),
    outline = Color(0xFF262630),
    error = Color(0xFFEF4444)
)

private val CarDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color(0xFF052E16),
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF082F49),
    secondaryContainer = Color(0xFF222A36),
    onSecondaryContainer = Color(0xFFE6EDF3),
    background = Color(0xFF0D1117),
    onBackground = Color(0xFFE6EDF3),
    surface = Color(0xFF161B22),
    onSurface = Color(0xFFE6EDF3),
    surfaceVariant = Color(0xFF212833),
    onSurfaceVariant = Color(0xFF9BA7B4),
    outline = Color(0xFF303B4A),
    error = Color(0xFFF87171)
)

private val DaylightColorScheme = lightColorScheme(
    primary = Color(0xFF059669),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E8F0),
    onSecondaryContainer = Color(0xFF0F172A),
    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    error = Color(0xFFDC2626)
)

@Composable
fun AAFreeBrowserTheme(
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
