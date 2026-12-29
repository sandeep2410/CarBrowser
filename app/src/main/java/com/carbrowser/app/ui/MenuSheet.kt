package com.carbrowser.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbrowser.app.BuildConfig
import com.carbrowser.app.adblock.AdBlockStats
import com.carbrowser.app.model.SearchEngine
import com.carbrowser.app.model.TabState
import com.carbrowser.app.ui.theme.adaptiveOnColor

/**
 * Original Precision Cockpit Control Deck sheet:
 * - Pure AMOLED dark obsidian-glass cards with specular bevel borders
 * - WCAG 2.1 adaptive foreground colors for every button, badge, and card
 * - Tactile navigation controls, 2×3 command matrix, and hardware-style toggle cards
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserMenuSheet(
    activeTab: TabState,
    tabCount: Int,
    searchEngine: SearchEngine,
    adBlockStats: AdBlockStats,
    isFullscreenUi: Boolean,
    isBookmarked: Boolean,
    widescreenFillVideo: Boolean,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onHome: () -> Unit,
    onOpenTabs: () -> Unit,
    onNewTab: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenShield: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onToggleFullscreenUi: () -> Unit,
    onToggleWidescreenFill: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var addressInput by rememberSaveable(activeTab.url, activeTab.isStartPage) {
        mutableStateOf(if (activeTab.isStartPage) "" else activeTab.url)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Cockpit Deck Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (activeTab.isSecure) AppIcons.Lock else AppIcons.Globe,
                        contentDescription = null,
                        tint = if (activeTab.isSecure) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (activeTab.isStartPage) "CONTROL DECK" else activeTab.title.ifBlank { "Loading…" },
                        fontSize = 15.sp,
                        letterSpacing = if (activeTab.isStartPage) 1.2.sp else 0.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TelemetryPill(
                        label = if (adBlockStats.isEnabled) "${adBlockStats.currentPageBlocked} blocked" else "Off",
                        active = adBlockStats.isEnabled,
                        icon = AppIcons.Shield,
                        onClick = {
                            onDismiss()
                            onOpenShield()
                        }
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(AppIcons.Close, contentDescription = "Close Control Deck")
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Illuminated Address Console
            OutlinedTextField(
                value = addressInput,
                onValueChange = { addressInput = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = {
                    Text(
                        text = "Search ${searchEngine.label} or enter HTTPS URL…",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = AppIcons.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (addressInput.isNotEmpty()) {
                            IconButton(onClick = { addressInput = "" }) {
                                Icon(AppIcons.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                            }
                        }
                        if (!activeTab.isStartPage) {
                            IconButton(onClick = onToggleBookmark) {
                                Icon(
                                    imageVector = AppIcons.BookmarkAdd,
                                    contentDescription = "Bookmark page",
                                    tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                },
                shape = RoundedCornerShape(18.dp),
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
                        if (addressInput.isNotBlank()) {
                            onNavigate(addressInput.trim())
                            onDismiss()
                        }
                    }
                )
            )

            Spacer(Modifier.height(12.dp))

            // Tactile Navigation Console Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DeckNavKey(AppIcons.ArrowBack, "Back", activeTab.canGoBack || !activeTab.isStartPage, { onBack(); onDismiss() }, Modifier.weight(1f))
                DeckNavKey(AppIcons.ArrowForward, "Forward", activeTab.canGoForward && !activeTab.isStartPage, { onForward(); onDismiss() }, Modifier.weight(1f))
                DeckNavKey(AppIcons.Refresh, "Reload", !activeTab.isStartPage, { onReload(); onDismiss() }, Modifier.weight(1f))
            }

            Spacer(Modifier.height(12.dp))

            // 2×3 Precision Glass Command Matrix
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DeckCommandTile(AppIcons.Home, "Home", { onHome(); onDismiss() }, Modifier.weight(1f))
                DeckCommandTile(AppIcons.Tab, "Tabs ($tabCount)", { onDismiss(); onOpenTabs() }, Modifier.weight(1f))
                DeckCommandTile(AppIcons.Add, "New Tab", { onNewTab(); onDismiss() }, Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DeckCommandTile(AppIcons.Bookmarks, "Bookmarks", { onDismiss(); onOpenBookmarks() }, Modifier.weight(1f))
                DeckCommandTile(AppIcons.Shield, "Ad Shield", { onDismiss(); onOpenShield() }, Modifier.weight(1f))
                DeckCommandTile(AppIcons.Tune, "Settings", { onDismiss(); onOpenSettings() }, Modifier.weight(1f))
            }

            Spacer(Modifier.height(12.dp))

            // Hardware-style Switch Cards
            DeckSwitchCard(
                icon = AppIcons.Desktop,
                title = "Desktop Mode",
                subtitle = if (activeTab.isDesktopMode) "Requesting desktop sites" else "Requesting mobile sites",
                checked = activeTab.isDesktopMode,
                onCheckedChange = { onToggleDesktopMode() }
            )
            Spacer(Modifier.height(8.dp))
            DeckSwitchCard(
                icon = AppIcons.Fullscreen,
                title = "Immersive Fullscreen",
                subtitle = "Hide cockpit dock & rail controls",
                checked = isFullscreenUi,
                onCheckedChange = { onToggleFullscreenUi(); onDismiss() }
            )
            Spacer(Modifier.height(8.dp))
            DeckSwitchCard(
                icon = AppIcons.Desktop,
                title = "Widescreen Video Fill",
                subtitle = if (widescreenFillVideo) "Filling any car aspect ratio (cover)" else "Preserving original ratio (fit)",
                checked = widescreenFillVideo,
                onCheckedChange = { onToggleWidescreenFill() }
            )

            Spacer(Modifier.height(12.dp))
            Text(
                text = "CAR BROWSER • v${BuildConfig.VERSION_NAME}",
                fontSize = 11.sp,
                letterSpacing = 1.2.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DeckNavKey(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val container = MaterialTheme.colorScheme.surfaceVariant
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = container,
            contentColor = adaptiveOnColor(container)
        ),
        modifier = modifier.heightIn(min = 50.dp)
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun DeckCommandTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassBevelBox(
        cornerRadius = 16.dp,
        onClick = onClick,
        modifier = modifier.heightIn(min = 72.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun DeckSwitchCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    GlassBevelBox(
        cornerRadius = 16.dp,
        accentGlow = if (checked) MaterialTheme.colorScheme.primary else null,
        onClick = { onCheckedChange(!checked) },
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
