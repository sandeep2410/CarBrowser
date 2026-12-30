package com.carbrowser.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.carbrowser.app.adblock.AdBlockEngine
import com.carbrowser.app.adblock.AdBlockStats
import com.carbrowser.app.data.UrlFormatter
import com.carbrowser.app.model.Bookmark
import com.carbrowser.app.model.BrowserTheme
import com.carbrowser.app.model.HistoryEntry
import com.carbrowser.app.model.SearchEngine
import com.carbrowser.app.model.TabState
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddressBarSheet(
    currentUrl: String,
    searchEngine: SearchEngine,
    isBookmarked: Boolean,
    onDismiss: () -> Unit,
    onNavigate: (String) -> Unit,
    onToggleBookmark: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var input by rememberSaveable(currentUrl) { mutableStateOf(currentUrl) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Go to URL or Search (${searchEngine.label})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("https://… or search term") },
                trailingIcon = {
                    if (input.isNotEmpty()) {
                        IconButton(onClick = { input = "" }) {
                            Icon(AppIcons.Close, contentDescription = "Clear")
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(
                    onGo = {
                        if (input.isNotBlank()) {
                            onNavigate(input.trim())
                            onDismiss()
                        }
                    }
                )
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (input.isNotBlank()) {
                            onNavigate(input.trim())
                            onDismiss()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Navigate")
                }
                if (UrlFormatter.isHttpOrHttps(currentUrl)) {
                    OutlinedButton(
                        onClick = onToggleBookmark,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(AppIcons.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBookmarked) "Saved" else "Bookmark")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabsSheet(
    tabs: List<TabState>,
    activeTabId: String,
    canRestoreClosed: Boolean,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: () -> Unit,
    onRestoreClosed: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tabs (${tabs.size})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (canRestoreClosed) {
                        OutlinedButton(onClick = onRestoreClosed, shape = RoundedCornerShape(12.dp)) {
                            Icon(AppIcons.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Restore")
                        }
                    }
                    Button(onClick = { onNewTab(); onDismiss() }, shape = RoundedCornerShape(12.dp)) {
                        Icon(AppIcons.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("New Tab")
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier.heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tabs, key = { it.id }) { tab ->
                    val isActive = tab.id == activeTabId
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isActive) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectTab(tab.id)
                                onDismiss()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AppIcons.Globe,
                                contentDescription = null,
                                tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tab.title.ifBlank { "New Tab" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (tab.isStartPage) "Start Page" else UrlFormatter.displayHost(tab.url),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onCloseTab(tab.id) }) {
                                Icon(AppIcons.Close, contentDescription = "Close tab")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksAndHistorySheet(
    bookmarks: List<Bookmark>,
    history: List<HistoryEntry>,
    currentUrl: String,
    currentTitle: String,
    onOpenUrl: (String) -> Unit,
    onAddBookmark: (title: String, url: String) -> Unit,
    onTogglePin: (String) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onClearHistory: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            TabRow(selectedTabIndex = tabIndex) {
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Bookmarks (${bookmarks.size})") })
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("History (${history.size})") })
            }
            Spacer(Modifier.height(12.dp))

            if (tabIndex == 0) {
                if (UrlFormatter.isHttpOrHttps(currentUrl) && bookmarks.none { it.url.equals(currentUrl, ignoreCase = true) }) {
                    Button(
                        onClick = { onAddBookmark(currentTitle, currentUrl) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(AppIcons.BookmarkAdd, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Bookmark current page")
                    }
                    Spacer(Modifier.height(10.dp))
                }
                if (bookmarks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No bookmarks saved yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                    items(bookmarks, key = { it.id }) { bm ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenUrl(bm.url); onDismiss() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bm.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        UrlFormatter.displayHost(bm.url),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onTogglePin(bm.id) }) {
                                    Icon(
                                        imageVector = AppIcons.Pin,
                                        contentDescription = "Pin to start page",
                                        tint = if (bm.pinnedToStartPage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                    Icon(AppIcons.Delete, contentDescription = "Delete bookmark")
                                }
                            }
                        }
                    }
                }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (history.isNotEmpty()) {
                        TextButton(onClick = onClearHistory) {
                            Icon(AppIcons.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Clear History")
                        }
                    }
                }
                if (history.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No browsing history yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(history, key = { "${it.url}_${it.visitedAtMs}" }) { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenUrl(entry.url); onDismiss() }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    AppIcons.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                                    Text(
                                        UrlFormatter.displayHost(entry.url),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdBlockSheet(
    stats: AdBlockStats,
    currentUrl: String,
    customRules: Set<String>,
    blockPopups: Boolean,
    videoAdSkipEnabled: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleStrictMode: (Boolean) -> Unit,
    onToggleStripTracking: (Boolean) -> Unit,
    onTogglePopups: (Boolean) -> Unit,
    onToggleVideoAdSkip: (Boolean) -> Unit,
    onToggleAllowlistCurrentSite: () -> Unit,
    onAddCustomRule: (String) -> Unit,
    onRemoveCustomRule: (String) -> Unit,
    onResetStats: () -> Unit,
    onReloadPage: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var ruleInput by rememberSaveable { mutableStateOf("") }
    val currentHost = AdBlockEngine.safeExtractHost(currentUrl)
    val siteAllowlisted = stats.isHostAllowlisted(currentHost)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = AppIcons.Shield,
                            contentDescription = null,
                            tint = if (stats.isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Ad-Free Shield", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${stats.hostRuleCount + stats.customRuleCount} host rules loaded",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(checked = stats.isEnabled, onCheckedChange = onToggleEnabled)
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCard("This Page", stats.currentPageBlocked.toString(), Modifier.weight(1f))
                    StatCard("Total Blocked", stats.totalBlocked.toString(), Modifier.weight(1f))
                }
            }

            if (currentHost != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Site: $currentHost", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    if (siteAllowlisted) "Shield paused on this site" else "Protected on this site",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    onToggleAllowlistCurrentSite()
                                    onReloadPage()
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(if (siteAllowlisted) "Protect" else "Pause Site")
                            }
                        }
                    }
                }
            }

            item {
                ToggleRow(
                    title = "Strict tracker blocking",
                    subtitle = "Blocks third-party pixels, pingbacks & telemetry heuristics",
                    checked = stats.strictMode,
                    onCheckedChange = onToggleStrictMode
                )
                ToggleRow(
                    title = "Strip tracking URL params",
                    subtitle = "Removes utm_*, fbclid, gclid, msclkid, igshid, etc.",
                    checked = stats.stripTrackingParams,
                    onCheckedChange = onToggleStripTracking
                )
                ToggleRow(
                    title = "Block popups & ad tabs",
                    subtitle = "Prevents automatic window.open popunder redirects",
                    checked = blockPopups,
                    onCheckedChange = onTogglePopups
                )
                ToggleRow(
                    title = "Video ad-skipper helper",
                    subtitle = "Auto-clicks Skip Ad buttons & fast-forwards web ad breaks",
                    checked = videoAdSkipEnabled,
                    onCheckedChange = onToggleVideoAdSkip
                )
            }

            item {
                HorizontalDivider()
                Spacer(Modifier.height(6.dp))
                Text("Custom Domain Blocklist", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = ruleInput,
                        onValueChange = { ruleInput = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        placeholder = { Text("ads.example.com or ||domain^") },
                        shape = RoundedCornerShape(12.dp)
                    )
                    Button(
                        onClick = {
                            if (ruleInput.isNotBlank()) {
                                onAddCustomRule(ruleInput.trim())
                                ruleInput = ""
                            }
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Add")
                    }
                }
            }

            if (customRules.isNotEmpty()) {
                items(customRules.toList().sorted(), key = { it }) { rule ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(rule, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        IconButton(onClick = { onRemoveCustomRule(rule) }) {
                            Icon(AppIcons.Delete, contentDescription = "Remove rule", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            if (stats.recentBlockedHosts.isNotEmpty()) {
                item {
                    HorizontalDivider()
                    Spacer(Modifier.height(6.dp))
                    Text("Recently Blocked (${stats.recentBlockedHosts.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                items(stats.recentBlockedHosts.take(10), key = { it }) { blocked ->
                    Text(
                        text = "• $blocked",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onResetStats, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                        Text("Reset Counter")
                    }
                    Button(
                        onClick = { onReloadPage(); onDismiss() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(AppIcons.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reload Page")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    theme: BrowserTheme,
    useDynamicColor: Boolean,
    secureScreenEnabled: Boolean,
    searchEngine: SearchEngine,
    uiScalePercent: Int,
    defaultDesktopMode: Boolean,
    drmL3Enabled: Boolean,
    blockThirdPartyCookies: Boolean,
    forceHighQualityVideo: Boolean,
    widescreenFillVideo: Boolean,
    autoCheckUpdates: Boolean,
    isCheckingUpdates: Boolean,
    updateStatusMessage: String?,
    onThemeChange: (BrowserTheme) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onSecureScreenChange: (Boolean) -> Unit,
    onSearchEngineChange: (SearchEngine) -> Unit,
    onUiScaleChange: (Int) -> Unit,
    onDefaultDesktopModeChange: (Boolean) -> Unit,
    onDrmL3Change: (Boolean) -> Unit,
    onBlockThirdPartyCookiesChange: (Boolean) -> Unit,
    onForceHighQualityChange: (Boolean) -> Unit,
    onWidescreenFillChange: (Boolean) -> Unit,
    onAutoCheckUpdatesChange: (Boolean) -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onClearSiteData: () -> Unit,
    onResetAllData: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showResetConfirm by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Browser Settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }

            item {
                Text("Appearance", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BrowserTheme.entries.forEach { option ->
                        FilterChip(
                            selected = theme == option,
                            onClick = { onThemeChange(option) },
                            label = { Text(option.label.substringBefore(' ')) }
                        )
                    }
                }
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    ToggleRow(
                        title = "Material You dynamic color",
                        subtitle = "Match accent colors to your device wallpaper",
                        checked = useDynamicColor,
                        onCheckedChange = onDynamicColorChange
                    )
                }
            }

            item {
                Text("Search Engine", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SearchEngine.entries.forEach { engine ->
                        FilterChip(
                            selected = searchEngine == engine,
                            onClick = { onSearchEngineChange(engine) },
                            label = { Text(engine.label.substringBefore(' ')) }
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Page Text Scale", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("$uiScalePercent%", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = uiScalePercent.toFloat(),
                    onValueChange = { onUiScaleChange((it / 5f).roundToInt() * 5) },
                    valueRange = 75f..140f
                )
            }

            item {
                ToggleRow(
                    title = "Force high-quality YouTube",
                    subtitle = "Automatically selects highest available HD/4K quality",
                    checked = forceHighQualityVideo,
                    onCheckedChange = onForceHighQualityChange
                )
                ToggleRow(
                    title = "Fill widescreen car displays",
                    subtitle = "Adapts fullscreen video to any display aspect ratio (cover/fit)",
                    checked = widescreenFillVideo,
                    onCheckedChange = onWidescreenFillChange
                )
                ToggleRow(
                    title = "Desktop mode by default",
                    subtitle = "Request desktop sites for new tabs",
                    checked = defaultDesktopMode,
                    onCheckedChange = onDefaultDesktopModeChange
                )
                ToggleRow(
                    title = "Widevine L3 video compatibility",
                    subtitle = "Falls back to SW_SECURE_DECODE for head-unit DRM playback",
                    checked = drmL3Enabled,
                    onCheckedChange = onDrmL3Change
                )
                ToggleRow(
                    title = "Block third-party cookies",
                    subtitle = "Reduces cross-site ad and login tracking",
                    checked = blockThirdPartyCookies,
                    onCheckedChange = onBlockThirdPartyCookiesChange
                )
                ToggleRow(
                    title = "Privacy screen lock (FLAG_SECURE)",
                    subtitle = "Blocks screenshots & hides Recents preview thumbnails",
                    checked = secureScreenEnabled,
                    onCheckedChange = onSecureScreenChange
                )
            }

            item {
                HorizontalDivider()
                Spacer(Modifier.height(4.dp))
                Text("App Updates", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                ToggleRow(
                    title = "Auto-check for updates",
                    subtitle = "Checks GitHub Releases once a day for newer versions",
                    checked = autoCheckUpdates,
                    onCheckedChange = onAutoCheckUpdatesChange
                )
                OutlinedButton(
                    onClick = onCheckForUpdates,
                    enabled = !isCheckingUpdates,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    if (isCheckingUpdates) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = AppIcons.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(if (isCheckingUpdates) "Checking for updates…" else "Check for Updates")
                }
                if (!updateStatusMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = updateStatusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                val context = androidx.compose.ui.platform.LocalContext.current
                val isApi35Plus = android.os.Build.VERSION.SDK_INT >= 35
                HorizontalDivider()
                Spacer(Modifier.height(4.dp))
                Text("Head-Unit Compatibility", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    text = if (isApi35Plus) {
                        "Android ${android.os.Build.VERSION.RELEASE} detected (ready for parked car display). Ensure Application mode = Developer, Unknown sources = ON, Car Browser is checked in Customize launcher, and Battery = Unrestricted."
                    } else {
                        "Android ${android.os.Build.VERSION.RELEASE} detected. Car display activity support requires Android 15+."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        val launched = runCatching {
                            val appInfo = android.content.Intent(
                                android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                android.net.Uri.parse("package:com.google.android.projection.gearhead")
                            )
                            context.startActivity(appInfo)
                            true
                        }.getOrDefault(false)
                        if (!launched) {
                            runCatching {
                                context.startActivity(android.content.Intent(android.provider.Settings.ACTION_SETTINGS))
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Open Android Auto App Info")
                }
            }

            item {
                HorizontalDivider()
                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = { onOpenPrivacyPolicy(); onDismiss() },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(AppIcons.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Privacy Policy")
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        onClearSiteData()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(AppIcons.Delete, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Clear Cookies, Cache & History")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showResetConfirm = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        "Reset All App Data & Keys",
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Car Browser v${com.carbrowser.app.BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showResetConfirm) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset All App Data?") },
            text = {
                Text(
                    "This deletes all cookies, cache, WebStorage, bookmarks, history, custom rules, settings, and the Android Keystore encryption key.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetAllData()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Reset Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun FirstLaunchDisclosureDialog(
    onAccept: () -> Unit,
    onReadPrivacy: () -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = {},
        icon = {
            Icon(
                imageVector = AppIcons.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Welcome to Car Browser") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "For parked stops and passengers only. Never watch video or browse while driving.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Zero developer telemetry or analytics. Bookmarks, history, and rules are encrypted locally with AES-256-GCM. When browsing, websites and your chosen search engine see normal web requests; optional daily update checks query GitHub Releases (toggleable in Settings).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = onAccept, shape = RoundedCornerShape(12.dp)) {
                Text("Continue")
            }
        },
        dismissButton = {
            TextButton(onClick = onReadPrivacy) {
                Text("Privacy Policy")
            }
        }
    )
}

@Composable
fun UpdateAvailableDialog(
    currentVersion: String,
    release: com.carbrowser.app.update.ReleaseInfo,
    onDownload: () -> Unit,
    onDismiss: () -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = { if (!release.isForceUpdate) onDismiss() },
        icon = {
            Icon(
                imageVector = AppIcons.Download,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(if (release.isForceUpdate) "Security Update Required" else "Update Available")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Car Browser v${release.version} is available (you have v$currentVersion).",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                if (release.releaseNotes.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                    ) {
                        Text(
                            text = release.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                Text(
                    text = "Downloads directly from GitHub Releases and asks before installing.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = onDownload, shape = RoundedCornerShape(12.dp)) {
                Text("Download Update")
            }
        },
        dismissButton = {
            if (!release.isForceUpdate) {
                TextButton(onClick = onDismiss) {
                    Text("Later")
                }
            }
        }
    )
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
