package com.carbrowser.app.ui

import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.carbrowser.app.adblock.AdBlockStats
import com.carbrowser.app.model.Bookmark
import com.carbrowser.app.model.SearchEngine
import com.carbrowser.app.model.TabState

/**
 * Dual-mode responsive Precision Cockpit browser shell:
 * - Wide landscape / car head units / tablets: sleek left-edge vertical glass instrument rail
 * - Compact phones / portrait screens: centered floating bottom glass command dock
 * Adapts automatically to any screen size or orientation change.
 */
@Composable
fun BrowserScreen(
    activeTab: TabState,
    tabCount: Int,
    activeWebView: WebView?,
    fullscreenCustomView: View?,
    isFullscreenUi: Boolean,
    adBlockStats: AdBlockStats,
    searchEngine: SearchEngine,
    pinnedBookmarks: List<Bookmark>,
    widescreenFillVideo: Boolean,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onHome: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenAddressBar: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenShield: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleFullscreenUi: () -> Unit,
    onToggleWidescreenFill: () -> Unit
) {
    val profile = rememberResponsiveProfile()

    // HTML5 fullscreen video takes 100% pure black edge-to-edge display with live Fit/Fill toggle
    if (fullscreenCustomView != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            AndroidView(
                factory = { context ->
                    FrameLayout(context).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { container ->
                    if (fullscreenCustomView.parent !== container) {
                        (fullscreenCustomView.parent as? ViewGroup)?.removeView(fullscreenCustomView)
                        container.removeAllViews()
                        container.addView(
                            fullscreenCustomView,
                            FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Discreet floating aspect-ratio toggle (Fill widescreen vs Fit original)
            val tokens = com.carbrowser.app.ui.theme.LocalCarBrowserTokens.current
            Surface(
                shape = RoundedCornerShape(50),
                color = tokens.overlayScrim,
                border = BorderStroke(1.dp, tokens.overlayBorder),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp)
                    .height(48.dp)
                    .clickable(onClick = onToggleWidescreenFill)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text = if (widescreenFillVideo) "FILL WIDE" else "FIT RATIO",
                        color = tokens.overlayContent,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
        return
    }

    val showChrome = !isFullscreenUi || activeTab.isStartPage

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // WIDE / CAR HEAD-UNIT MODE: Luxury EV vertical left-edge glass rail
            AnimatedVisibility(
                visible = profile.useSideRail && showChrome,
                enter = slideInHorizontally(tween(200)) { -it } + fadeIn(tween(180)),
                exit = slideOutHorizontally(tween(160)) { -it } + fadeOut(tween(140))
            ) {
                VerticalCockpitRail(
                    activeTab = activeTab,
                    tabCount = tabCount,
                    blockedCount = if (adBlockStats.isEnabled) adBlockStats.currentPageBlocked else 0,
                    touchSize = profile.dockTouchSize,
                    onHome = onHome,
                    onBack = onBack,
                    onForward = onForward,
                    onReload = onReload,
                    onOpenAddressBar = onOpenAddressBar,
                    onOpenShield = onOpenShield,
                    onOpenTabs = onOpenTabs,
                    onToggleFullscreenUi = onToggleFullscreenUi,
                    onOpenMenu = onOpenMenu
                )
            }

            // Main content area: Start Page or active WebView
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                if (activeTab.isStartPage || activeWebView == null) {
                    StartPage(
                        pinnedBookmarks = pinnedBookmarks,
                        adBlockStats = adBlockStats,
                        searchEngine = searchEngine,
                        tabCount = tabCount,
                        profile = profile,
                        onNavigate = onNavigate,
                        onOpenShield = onOpenShield,
                        onOpenBookmarks = onOpenBookmarks,
                        onOpenTabs = onOpenTabs,
                        onOpenSettings = onOpenSettings
                    )
                } else {
                    AndroidView(
                        factory = { context ->
                            FrameLayout(context).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            }
                        },
                        update = { container ->
                            if (activeWebView.parent !== container) {
                                (activeWebView.parent as? ViewGroup)?.removeView(activeWebView)
                                container.removeAllViews()
                                container.addView(
                                    activeWebView,
                                    FrameLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                )
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Slim illuminated emerald progress rail along the top edge
                if (!activeTab.isStartPage && activeTab.isLoading) {
                    LinearProgressIndicator(
                        progress = { (activeTab.progress / 100f).coerceIn(0.05f, 1f) },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.Transparent
                    )
                }
            }
        }

        // COMPACT / PHONE MODE: Floating centered bottom glass command dock
        AnimatedVisibility(
            visible = !profile.useSideRail && showChrome,
            enter = slideInVertically(tween(200)) { it } + fadeIn(tween(180)),
            exit = slideOutVertically(tween(160)) { it } + fadeOut(tween(140)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp, vertical = 14.dp)
        ) {
            BottomCockpitDock(
                activeTab = activeTab,
                tabCount = tabCount,
                blockedCount = if (adBlockStats.isEnabled) adBlockStats.currentPageBlocked else 0,
                touchSize = profile.dockTouchSize,
                onBack = onBack,
                onHome = onHome,
                onOpenAddressBar = onOpenAddressBar,
                onOpenShield = onOpenShield,
                onOpenTabs = onOpenTabs,
                onOpenMenu = onOpenMenu
            )
        }

        // Discreet floating restore-controls button when immersed in fullscreen
        AnimatedVisibility(
            visible = isFullscreenUi && !activeTab.isStartPage,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(14.dp)
        ) {
            val tokens = com.carbrowser.app.ui.theme.LocalCarBrowserTokens.current
            Surface(
                shape = CircleShape,
                color = tokens.overlayScrim,
                border = BorderStroke(1.dp, tokens.overlayBorder),
                modifier = Modifier
                    .size(48.dp)
                    .clickable(onClick = onToggleFullscreenUi)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = AppIcons.FullscreenExit,
                        contentDescription = "Show Controls",
                        tint = tokens.overlayContent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun VerticalCockpitRail(
    activeTab: TabState,
    tabCount: Int,
    blockedCount: Int,
    touchSize: androidx.compose.ui.unit.Dp,
    onHome: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onOpenAddressBar: () -> Unit,
    onOpenShield: () -> Unit,
    onOpenTabs: () -> Unit,
    onToggleFullscreenUi: () -> Unit,
    onOpenMenu: () -> Unit
) {
    GlassBevelBox(
        cornerRadius = 22.dp,
        modifier = Modifier
            .padding(start = 8.dp, top = 8.dp, bottom = 8.dp, end = 6.dp)
            .width(touchSize + 18.dp)
            .fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TactileDockButton(
                    icon = AppIcons.Home,
                    contentDescription = "Home",
                    size = touchSize,
                    highlighted = activeTab.isStartPage,
                    onClick = onHome
                )
                TactileDockButton(
                    icon = AppIcons.ArrowBack,
                    contentDescription = "Back",
                    size = touchSize,
                    enabled = activeTab.canGoBack || !activeTab.isStartPage,
                    onClick = onBack
                )
                if (!activeTab.isStartPage) {
                    TactileDockButton(
                        icon = AppIcons.ArrowForward,
                        contentDescription = "Forward",
                        size = touchSize,
                        enabled = activeTab.canGoForward,
                        onClick = onForward
                    )
                    TactileDockButton(
                        icon = AppIcons.Refresh,
                        contentDescription = "Reload",
                        size = touchSize,
                        onClick = onReload
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TactileDockButton(
                    icon = AppIcons.Search,
                    contentDescription = "Address Bar",
                    size = touchSize,
                    onClick = onOpenAddressBar
                )
                TactileDockButton(
                    icon = AppIcons.Shield,
                    contentDescription = "Ad Shield",
                    size = touchSize,
                    badgeCount = if (!activeTab.isStartPage) blockedCount else 0,
                    onClick = onOpenShield
                )
                TactileDockButton(
                    labelText = tabCount.toString(),
                    contentDescription = "Tabs",
                    size = touchSize,
                    onClick = onOpenTabs
                )
                if (!activeTab.isStartPage) {
                    TactileDockButton(
                        icon = AppIcons.Fullscreen,
                        contentDescription = "Fullscreen",
                        size = touchSize,
                        onClick = onToggleFullscreenUi
                    )
                }
                TactileDockButton(
                    icon = AppIcons.Menu,
                    contentDescription = "Control Deck",
                    size = touchSize,
                    onClick = onOpenMenu
                )
            }
        }
    }
}

@Composable
private fun BottomCockpitDock(
    activeTab: TabState,
    tabCount: Int,
    blockedCount: Int,
    touchSize: androidx.compose.ui.unit.Dp,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onOpenAddressBar: () -> Unit,
    onOpenShield: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenMenu: () -> Unit
) {
    GlassBevelBox(
        cornerRadius = 24.dp,
        accentGlow = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TactileDockButton(
                icon = AppIcons.ArrowBack,
                contentDescription = "Back",
                size = touchSize,
                enabled = activeTab.canGoBack || !activeTab.isStartPage,
                onClick = onBack
            )
            TactileDockButton(
                icon = AppIcons.Home,
                contentDescription = "Home",
                size = touchSize,
                highlighted = activeTab.isStartPage,
                onClick = onHome
            )
            TactileDockButton(
                icon = AppIcons.Search,
                contentDescription = "Search or URL",
                size = touchSize,
                onClick = onOpenAddressBar
            )
            TactileDockButton(
                icon = AppIcons.Shield,
                contentDescription = "Ad Shield",
                size = touchSize,
                badgeCount = if (!activeTab.isStartPage) blockedCount else 0,
                onClick = onOpenShield
            )
            TactileDockButton(
                labelText = tabCount.toString(),
                contentDescription = "Tabs",
                size = touchSize,
                onClick = onOpenTabs
            )
            TactileDockButton(
                icon = AppIcons.Menu,
                contentDescription = "Control Deck",
                size = touchSize,
                onClick = onOpenMenu
            )
        }
    }
}
