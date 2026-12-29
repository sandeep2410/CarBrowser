package com.sandeep.aafreebrowser.ui

import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.sandeep.aafreebrowser.adblock.AdBlockStats
import com.sandeep.aafreebrowser.model.Bookmark
import com.sandeep.aafreebrowser.model.SearchEngine
import com.sandeep.aafreebrowser.model.TabState

/**
 * Reference-style fullscreen browser layout (matching kododake/AABrowser):
 * - Full edge-to-edge WebView or true-black AMOLED Start Page
 * - Slim top progress indicator while loading
 * - Floating rounded-square Menu FAB (56dp, bottom-right) with live ad-block count badge
 * - Discreet exit-fullscreen button when controls are hidden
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
    onNavigate: (String) -> Unit,
    onOpenMenu: () -> Unit,
    onOpenAddressBar: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenShield: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleFullscreenUi: () -> Unit
) {
    // HTML5 video fullscreen takes over the entire screen cleanly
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
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
    ) {
        // Main edge-to-edge content: Start Page or active WebView
        if (activeTab.isStartPage || activeWebView == null) {
            StartPage(
                pinnedBookmarks = pinnedBookmarks,
                adBlockStats = adBlockStats,
                searchEngine = searchEngine,
                tabCount = tabCount,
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

        // Slim loading bar along the very top edge
        if (!activeTab.isStartPage && activeTab.isLoading) {
            LinearProgressIndicator(
                progress = { (activeTab.progress / 100f).coerceIn(0.05f, 1f) },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(3.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = Color.Transparent
            )
        }

        // Reference-style Floating Action Button (BrowserMenuFab)
        AnimatedVisibility(
            visible = !isFullscreenUi || activeTab.isStartPage,
            enter = scaleIn(tween(180)) + fadeIn(tween(180)),
            exit = scaleOut(tween(120)) + fadeOut(tween(120)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
        ) {
            Box {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    color = Color.Transparent
                ) {
                    FloatingActionButton(
                        onClick = { if (activeTab.isStartPage) onOpenAddressBar() else onOpenMenu() },
                        modifier = Modifier.size(56.dp),
                        shape = RoundedCornerShape(18.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        elevation = FloatingActionButtonDefaults.elevation(
                            defaultElevation = 4.dp,
                            pressedElevation = 8.dp
                        )
                    ) {
                        Icon(
                            imageVector = if (activeTab.isStartPage) Icons.Rounded.Search else Icons.Rounded.Menu,
                            contentDescription = if (activeTab.isStartPage) "Search or enter URL" else "Open browser menu",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // Compact live blocked-ads badge on the FAB while browsing
                if (!activeTab.isStartPage && adBlockStats.isEnabled && adBlockStats.currentPageBlocked > 0) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 4.dp, y = (-4).dp)
                    ) {
                        Text(
                            text = if (adBlockStats.currentPageBlocked > 99) "99+" else adBlockStats.currentPageBlocked.toString(),
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // Discreet floating exit-fullscreen button when controls are hidden
        AnimatedVisibility(
            visible = isFullscreenUi && !activeTab.isStartPage,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                modifier = Modifier
                    .size(46.dp)
                    .clickable(onClick = onToggleFullscreenUi)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.FullscreenExit,
                        contentDescription = "Show Controls",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}
