package com.carbrowser.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbrowser.app.ui.theme.adaptiveOnColor
import com.carbrowser.app.ui.theme.isDarkSurface
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Tactile automotive glass surface with vertical anodized sheen and crisp specular bevel border.
 * Automatically adapts colors for AMOLED Black, Car Dark, and Daylight themes.
 */
@Composable
fun GlassBevelBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    accentGlow: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val surface = MaterialTheme.colorScheme.surface
    val dark = isDarkSurface(surface)

    val topColor = if (dark) Color(0xFF171B24) else Color(0xFFFFFFFF)
    val bottomColor = if (dark) Color(0xFF0A0C10) else Color(0xFFEFF3F8)
    val borderTop = accentGlow?.copy(alpha = if (dark) 0.55f else 0.45f)
        ?: if (dark) Color(0xFF384050) else Color(0xFFCBD5E1)
    val borderBottom = if (dark) Color(0xFF151820) else Color(0xFFD8E0EA)

    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = modifier
        .clip(shape)
        .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
        .border(
            width = 1.dp,
            brush = Brush.verticalGradient(listOf(borderTop, borderBottom)),
            shape = shape
        )
        .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m }

    Box(modifier = baseModifier) {
        content()
    }
}

/**
 * Local real-time cockpit clock (updates every 15 seconds, zero network calls).
 */
@Composable
fun LiveCockpitClock(modifier: Modifier = Modifier) {
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFormatter = remember { SimpleDateFormat("EEE, dd MMM", Locale.getDefault()) }
    var now by remember { mutableStateOf(Date()) }

    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(15_000L)
        }
    }

    Column(modifier = modifier) {
        Text(
            text = timeFormatter.format(now),
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum")
        )
        Text(
            text = dateFormatter.format(now).uppercase(Locale.getDefault()),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.4.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Subtle glowing telemetry pill used for Ad-Free Shield and AES-256 Encryption status.
 */
@Composable
fun TelemetryPill(
    label: String,
    active: Boolean,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val dark = isDarkSurface(MaterialTheme.colorScheme.background)
    val bgColor by animateColorAsState(
        targetValue = when {
            active && dark -> Color(0xFF072A1E)
            active && !dark -> Color(0xFFD1FAE5)
            dark -> Color(0xFF14171F)
            else -> Color(0xFFE2E8F0)
        },
        label = "pillBg"
    )
    val fgColor = adaptiveOnColor(bgColor)
    val borderColor = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline

    val pulse = rememberInfiniteTransition(label = "pulse")
    val dotAlpha by pulse.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "dotAlpha"
    )

    Surface(
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.let { m -> if (onClick != null) m.clickable(onClick = onClick) else m }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .alpha(if (active) dotAlpha else 0.45f)
                    .clip(CircleShape)
                    .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            )
            if (icon != null) {
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (active) MaterialTheme.colorScheme.primary else fgColor,
                    modifier = Modifier.size(15.dp)
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.3.sp,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Illuminated circular/squircle console button for the side rail and floating bottom dock.
 */
@Composable
fun TactileDockButton(
    icon: ImageVector? = null,
    labelText: String? = null,
    contentDescription: String,
    size: Dp = 46.dp,
    enabled: Boolean = true,
    highlighted: Boolean = false,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = if (pressed && enabled) 0.92f else 1f

    val bg = when {
        highlighted -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val fg = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
        highlighted -> adaptiveOnColor(bg)
        else -> MaterialTheme.colorScheme.onSurface
    }
    val border = when {
        highlighted -> MaterialTheme.colorScheme.primary
        enabled -> MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    }

    Box(
        modifier = Modifier
            .size(size)
            .scale(scale)
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(15.dp))
                .background(bg)
                .border(1.dp, border, RoundedCornerShape(15.dp))
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            when {
                labelText != null -> Text(
                    text = labelText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = fg,
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum")
                )
                icon != null -> Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = fg,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        if (badgeCount > 0) {
            val badgeBg = MaterialTheme.colorScheme.primary
            Surface(
                shape = CircleShape,
                color = badgeBg,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-4).dp)
            ) {
                Text(
                    text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                    color = adaptiveOnColor(badgeBg),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }
    }
}
