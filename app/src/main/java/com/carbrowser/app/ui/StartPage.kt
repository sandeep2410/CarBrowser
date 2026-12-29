package com.carbrowser.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbrowser.app.BuildConfig
import com.carbrowser.app.adblock.AdBlockStats
import com.carbrowser.app.data.UrlFormatter
import com.carbrowser.app.model.Bookmark
import com.carbrowser.app.model.SearchEngine
import com.carbrowser.app.ui.theme.LocalCarBrowserTokens
import com.carbrowser.app.ui.theme.adaptiveMutedColor
import com.carbrowser.app.ui.theme.adaptiveOnColor
import com.carbrowser.app.ui.theme.isDarkSurface

/**
 * Original Precision Cockpit Home Dashboard:
 * - Pure #000000 AMOLED canvas with brushed obsidian-glass beveled cards
 * - Real-time digital clock + live Shield & AES-256 telemetry pills
 * - Auto-contrast foregrounds computed via WCAG 2.1 AdaptiveContrast
 * - Responsive 1 / 2 / 3 / 4 column grid adapting seamlessly to any phone, tablet, or head unit
 */
@Composable
fun StartPage(
    pinnedBookmarks: List<Bookmark>,
    adBlockStats: AdBlockStats,
    searchEngine: SearchEngine,
    tabCount: Int,
    profile: ResponsiveProfile,
    onNavigate: (String) -> Unit,
    onOpenShield: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by rememberSaveable { mutableStateOf("") }
    val scrollState = rememberScrollState()
    val bg = MaterialTheme.colorScheme.background
    val onBg = adaptiveOnColor(bg)
    val mutedOnBg = adaptiveMutedColor(bg)
    val dark = isDarkSurface(bg)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg),
        contentAlignment = Alignment.TopCenter
    ) {
        // Subtle ambient top horizon glow on AMOLED black for ultra-realistic cockpit depth
        if (dark) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = profile.maxContentWidth)
                .verticalScroll(scrollState)
                .padding(horizontal = profile.horizontalPadding, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Cockpit Instrument Header
            GlassBevelBox(
                cornerRadius = 24.dp,
                accentGlow = if (adBlockStats.isEnabled) MaterialTheme.colorScheme.primary else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (profile.sizeClass == DeviceSizeClass.COMPACT && !profile.isLandscape) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BrandIdentity()
                            LiveCockpitClock()
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TelemetryPill(
                                label = if (adBlockStats.isEnabled) "${adBlockStats.totalBlocked} blocked" else "Shield off",
                                active = adBlockStats.isEnabled,
                                icon = AppIcons.Shield,
                                onClick = onOpenShield
                            )
                            TelemetryPill(
                                label = "AES-256",
                                active = true,
                                icon = AppIcons.Lock
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BrandIdentity()
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TelemetryPill(
                                label = if (adBlockStats.isEnabled) "${adBlockStats.totalBlocked} blocked" else "Shield off",
                                active = adBlockStats.isEnabled,
                                icon = AppIcons.Shield,
                                onClick = onOpenShield
                            )
                            TelemetryPill(
                                label = "AES-256",
                                active = true,
                                icon = AppIcons.Lock
                            )
                            Spacer(Modifier.width(6.dp))
                            LiveCockpitClock()
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Illuminated Command Omnibox
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = "Search ${searchEngine.label} or enter HTTPS address…",
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = AppIcons.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(21.dp)
                    )
                },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        val btnBg = MaterialTheme.colorScheme.primary
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = btnBg,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .clickable {
                                    val target = query.trim()
                                    query = ""
                                    onNavigate(target)
                                }
                        ) {
                            Text(
                                text = "GO",
                                color = adaptiveOnColor(btnBg),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(
                    onGo = {
                        if (query.isNotBlank()) {
                            val target = query.trim()
                            query = ""
                            onNavigate(target)
                        }
                    }
                )
            )

            Spacer(Modifier.height(18.dp))

            // Section header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "QUICK LAUNCH",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp,
                    color = mutedOnBg
                )
                Text(
                    text = "${adBlockStats.hostRuleCount + adBlockStats.customRuleCount} FILTER RULES",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.0.sp,
                    color = mutedOnBg
                )
            }

            Spacer(Modifier.height(10.dp))

            // Adaptive 1 / 2 / 3 / 4 column cockpit card grid (with explicit Empty state)
            if (pinnedBookmarks.isEmpty()) {
                GlassBevelBox(
                    cornerRadius = 20.dp,
                    onClick = onOpenBookmarks,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Bookmarks,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "No pinned shortcuts yet",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Open Bookmarks and tap the pin icon to add quick links here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                val cols = profile.quickLinkColumns
                val rows = pinnedBookmarks.chunked(cols)
                rows.forEachIndexed { rowIdx, rowItems ->
                    if (rowIdx > 0) Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowItems.forEach { bm ->
                            CockpitLaunchTile(
                                bookmark = bm,
                                onClick = { onNavigate(bm.url) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(cols - rowItems.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Tactile Bottom Console Shortcut Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CockpitConsoleButton(AppIcons.Bookmarks, "Bookmarks", onOpenBookmarks, Modifier.weight(1f))
                CockpitConsoleButton(AppIcons.Tab, "Tabs ($tabCount)", onOpenTabs, Modifier.weight(1f))
                CockpitConsoleButton(AppIcons.Shield, "Shield", onOpenShield, Modifier.weight(1f))
                CockpitConsoleButton(AppIcons.Tune, "Settings", onOpenSettings, Modifier.weight(1f))
            }

            Spacer(Modifier.height(20.dp))

            // Discreet footer leaving space for mobile floating dock
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = if (profile.useSideRail) 16.dp else 88.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AppIcons.Car,
                        contentDescription = null,
                        tint = mutedOnBg,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Parked stops & passengers only • Car Browser v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        color = onBg.copy(alpha = 0.65f)
                    )
                }
            }
        }
    }
}

@Composable
private fun BrandIdentity() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        val badgeBg = MaterialTheme.colorScheme.primary
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        listOf(badgeBg, badgeBg.copy(alpha = 0.72f))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = AppIcons.Shield,
                contentDescription = null,
                tint = adaptiveOnColor(badgeBg),
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = "CAR BROWSER",
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.4.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Precision Ad-Free Console",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CockpitLaunchTile(
    bookmark: Bookmark,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(bookmark.accentColorHex)
    val medallionText = adaptiveOnColor(accent)
    val cardSurface = MaterialTheme.colorScheme.surface
    val titleColor = adaptiveOnColor(cardSurface)
    val subtitleColor = adaptiveMutedColor(cardSurface)

    GlassBevelBox(
        cornerRadius = 20.dp,
        accentGlow = accent,
        onClick = onClick,
        modifier = modifier.heightIn(min = 84.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // High-contrast medallion: letter automatically flips white/dark based on accent luminance
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .border(1.5.dp, LocalCarBrowserTokens.current.medallionRim, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = bookmark.title.take(1).uppercase(),
                    color = medallionText,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bookmark.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = titleColor
                )
                Text(
                    text = UrlFormatter.displayHost(bookmark.url),
                    style = MaterialTheme.typography.bodySmall,
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = AppIcons.ChevronRight,
                contentDescription = null,
                tint = subtitleColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun CockpitConsoleButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassBevelBox(
        cornerRadius = 16.dp,
        onClick = onClick,
        modifier = modifier.heightIn(min = 58.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 8.dp, horizontal = 4.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
