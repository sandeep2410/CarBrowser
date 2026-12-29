package com.sandeep.aafreebrowser

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebStorage
import android.webkit.WebView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.sandeep.aafreebrowser.adblock.AdBlockStats
import com.sandeep.aafreebrowser.data.UrlFormatter
import com.sandeep.aafreebrowser.model.ActiveSheet
import com.sandeep.aafreebrowser.model.Bookmark
import com.sandeep.aafreebrowser.model.BrowserTheme
import com.sandeep.aafreebrowser.model.HistoryEntry
import com.sandeep.aafreebrowser.model.SearchEngine
import com.sandeep.aafreebrowser.model.TabState
import com.sandeep.aafreebrowser.ui.AdBlockSheet
import com.sandeep.aafreebrowser.ui.AddressBarSheet
import com.sandeep.aafreebrowser.ui.BookmarksAndHistorySheet
import com.sandeep.aafreebrowser.ui.BrowserMenuSheet
import com.sandeep.aafreebrowser.ui.BrowserScreen
import com.sandeep.aafreebrowser.ui.SettingsSheet
import com.sandeep.aafreebrowser.ui.TabsSheet
import com.sandeep.aafreebrowser.ui.theme.AAFreeBrowserTheme
import com.sandeep.aafreebrowser.web.WebViewFactory

class MainActivity : ComponentActivity() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val app by lazy { application as AAFreeBrowserApp }

    private val tabs = mutableStateListOf<TabState>()
    private val webViews = mutableMapOf<String, WebView>()
    private val perTabBlocked = mutableMapOf<String, Int>()
    private val closedTabUrls = ArrayDeque<String>()

    private var activeTabId by mutableStateOf("")
    private var activeSheet by mutableStateOf(ActiveSheet.NONE)
    private var isFullscreenUi by mutableStateOf(false)
    private var fullscreenCustomView by mutableStateOf<View?>(null)
    private var fullscreenCallback: WebChromeClient.CustomViewCallback? = null

    private var browserTheme by mutableStateOf(BrowserTheme.AMOLED)
    private var searchEngine by mutableStateOf(SearchEngine.DUCKDUCKGO)
    private var uiScalePercent by mutableIntStateOf(100)
    private var defaultDesktopMode by mutableStateOf(false)
    private var drmL3Enabled by mutableStateOf(true)
    private var blockPopups by mutableStateOf(true)
    private var videoAdSkipEnabled by mutableStateOf(true)
    private var blockThirdPartyCookies by mutableStateOf(true)

    private var adBlockStats by mutableStateOf(AdBlockStats())
    private var customBlockRules by mutableStateOf<Set<String>>(emptySet())
    private var bookmarks by mutableStateOf<List<Bookmark>>(emptyList())
    private var history by mutableStateOf<List<HistoryEntry>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        loadInitialState()

        val initialTab = TabState(isDesktopMode = defaultDesktopMode)
        tabs.add(initialTab)
        activeTabId = initialTab.id

        // Open incoming HTTP(S) intent if launched with a URL
        extractIntentUrl(intent)?.let { navigateActiveTab(it) }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    fullscreenCustomView != null -> exitHtmlFullscreen()
                    activeSheet != ActiveSheet.NONE -> activeSheet = ActiveSheet.NONE
                    isFullscreenUi -> applyFullscreenUi(false)
                    else -> handleNavigateBack()
                }
            }
        })

        setContent {
            val activeTab = currentTab()
            val activeWebView = webViews[activeTab.id]

            AAFreeBrowserTheme(browserTheme = browserTheme) {
                BrowserScreen(
                    activeTab = activeTab,
                    tabCount = tabs.size,
                    activeWebView = activeWebView,
                    fullscreenCustomView = fullscreenCustomView,
                    isFullscreenUi = isFullscreenUi,
                    adBlockStats = adBlockStats,
                    searchEngine = searchEngine,
                    pinnedBookmarks = bookmarks.filter { it.pinnedToStartPage },
                    onNavigate = ::navigateActiveTab,
                    onOpenMenu = {
                        refreshAdBlockStats()
                        activeSheet = ActiveSheet.MENU
                    },
                    onOpenAddressBar = { activeSheet = ActiveSheet.ADDRESS_BAR },
                    onOpenTabs = { activeSheet = ActiveSheet.TABS },
                    onOpenBookmarks = { activeSheet = ActiveSheet.BOOKMARKS },
                    onOpenShield = {
                        refreshAdBlockStats()
                        activeSheet = ActiveSheet.AD_BLOCK
                    },
                    onOpenSettings = { activeSheet = ActiveSheet.SETTINGS },
                    onToggleFullscreenUi = { applyFullscreenUi(!isFullscreenUi) }
                )

                when (activeSheet) {
                    ActiveSheet.MENU -> BrowserMenuSheet(
                        activeTab = activeTab,
                        tabCount = tabs.size,
                        searchEngine = searchEngine,
                        adBlockStats = adBlockStats,
                        isFullscreenUi = isFullscreenUi,
                        isBookmarked = bookmarks.any { it.url.equals(activeTab.url, ignoreCase = true) },
                        onNavigate = ::navigateActiveTab,
                        onBack = ::handleNavigateBack,
                        onForward = ::handleNavigateForward,
                        onReload = { webViews[activeTabId]?.reload() },
                        onHome = ::goHome,
                        onOpenTabs = { activeSheet = ActiveSheet.TABS },
                        onNewTab = ::createNewTab,
                        onOpenBookmarks = { activeSheet = ActiveSheet.BOOKMARKS },
                        onToggleBookmark = { toggleBookmarkForCurrentTab() },
                        onOpenShield = {
                            refreshAdBlockStats()
                            activeSheet = ActiveSheet.AD_BLOCK
                        },
                        onOpenSettings = { activeSheet = ActiveSheet.SETTINGS },
                        onToggleDesktopMode = ::toggleDesktopMode,
                        onToggleFullscreenUi = { applyFullscreenUi(!isFullscreenUi) },
                        onDismiss = { activeSheet = ActiveSheet.NONE }
                    )

                    ActiveSheet.ADDRESS_BAR -> AddressBarSheet(
                        currentUrl = if (activeTab.isStartPage) "" else activeTab.url,
                        searchEngine = searchEngine,
                        isBookmarked = bookmarks.any { it.url.equals(activeTab.url, ignoreCase = true) },
                        onDismiss = { activeSheet = ActiveSheet.NONE },
                        onNavigate = ::navigateActiveTab,
                        onToggleBookmark = { toggleBookmarkForCurrentTab() }
                    )

                    ActiveSheet.TABS -> TabsSheet(
                        tabs = tabs.toList(),
                        activeTabId = activeTabId,
                        canRestoreClosed = closedTabUrls.isNotEmpty(),
                        onSelectTab = { id ->
                            exitHtmlFullscreen()
                            activeTabId = id
                            applyFullscreenUi(false)
                            refreshAdBlockStats()
                        },
                        onCloseTab = ::closeTab,
                        onNewTab = ::createNewTab,
                        onRestoreClosed = ::restoreLastClosedTab,
                        onDismiss = { activeSheet = ActiveSheet.NONE }
                    )

                    ActiveSheet.BOOKMARKS -> BookmarksAndHistorySheet(
                        bookmarks = bookmarks,
                        history = history,
                        currentUrl = if (activeTab.isStartPage) "" else activeTab.url,
                        currentTitle = activeTab.title,
                        onOpenUrl = ::navigateActiveTab,
                        onAddBookmark = { title, url ->
                            val (added, updated) = app.bookmarks.addBookmark(title, url, pinned = false)
                            bookmarks = updated
                            Toast.makeText(
                                this@MainActivity,
                                if (added) "Bookmark saved" else "Already bookmarked",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onTogglePin = { id -> bookmarks = app.bookmarks.togglePinned(id) },
                        onDeleteBookmark = { id -> bookmarks = app.bookmarks.removeBookmark(id) },
                        onClearHistory = {
                            app.history.clear()
                            history = emptyList()
                        },
                        onDismiss = { activeSheet = ActiveSheet.NONE }
                    )

                    ActiveSheet.AD_BLOCK -> AdBlockSheet(
                        stats = adBlockStats,
                        currentUrl = if (activeTab.isStartPage) "" else activeTab.url,
                        customRules = customBlockRules,
                        blockPopups = blockPopups,
                        videoAdSkipEnabled = videoAdSkipEnabled,
                        onToggleEnabled = { enabled ->
                            app.adBlockEngine.isEnabled = enabled
                            app.preferences.adBlockEnabled = enabled
                            refreshAdBlockStats()
                        },
                        onToggleStrictMode = { strict ->
                            app.adBlockEngine.strictMode = strict
                            app.preferences.adBlockStrictMode = strict
                            refreshAdBlockStats()
                        },
                        onToggleStripTracking = { strip ->
                            app.adBlockEngine.stripTrackingParams = strip
                            app.preferences.stripTrackingParams = strip
                            refreshAdBlockStats()
                        },
                        onTogglePopups = { enabled ->
                            blockPopups = enabled
                            app.preferences.blockPopups = enabled
                            webViews.values.forEach { WebViewFactory.applyPreferences(it, app.preferences) }
                        },
                        onToggleVideoAdSkip = { enabled ->
                            videoAdSkipEnabled = enabled
                            app.preferences.videoAdSkipEnabled = enabled
                        },
                        onToggleAllowlistCurrentSite = {
                            app.adBlockEngine.toggleAllowlistForUrl(activeTab.url)
                            app.preferences.allowlistedDomains = app.adBlockEngine.getAllowlist()
                            refreshAdBlockStats()
                        },
                        onAddCustomRule = { raw ->
                            val added = app.adBlockEngine.addCustomRule(raw)
                            if (added != null) {
                                customBlockRules = app.adBlockEngine.getCustomRules()
                                app.preferences.customBlockRules = customBlockRules
                                refreshAdBlockStats()
                            } else {
                                Toast.makeText(this@MainActivity, "Invalid domain rule", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onRemoveCustomRule = { rule ->
                            app.adBlockEngine.removeCustomRule(rule)
                            customBlockRules = app.adBlockEngine.getCustomRules()
                            app.preferences.customBlockRules = customBlockRules
                            refreshAdBlockStats()
                        },
                        onResetStats = {
                            app.adBlockEngine.resetStats()
                            app.preferences.adBlockTotalCount = 0L
                            refreshAdBlockStats()
                        },
                        onReloadPage = { webViews[activeTabId]?.reload() },
                        onDismiss = { activeSheet = ActiveSheet.NONE }
                    )

                    ActiveSheet.SETTINGS -> SettingsSheet(
                        theme = browserTheme,
                        searchEngine = searchEngine,
                        uiScalePercent = uiScalePercent,
                        defaultDesktopMode = defaultDesktopMode,
                        drmL3Enabled = drmL3Enabled,
                        blockThirdPartyCookies = blockThirdPartyCookies,
                        onThemeChange = {
                            browserTheme = it
                            app.preferences.theme = it
                        },
                        onSearchEngineChange = {
                            searchEngine = it
                            app.preferences.searchEngine = it
                        },
                        onUiScaleChange = { scale ->
                            uiScalePercent = scale
                            app.preferences.uiScalePercent = scale
                            webViews.values.forEach { WebViewFactory.applyPreferences(it, app.preferences) }
                        },
                        onDefaultDesktopModeChange = {
                            defaultDesktopMode = it
                            app.preferences.defaultDesktopMode = it
                        },
                        onDrmL3Change = {
                            drmL3Enabled = it
                            app.preferences.drmL3Enabled = it
                        },
                        onBlockThirdPartyCookiesChange = {
                            blockThirdPartyCookies = it
                            app.preferences.blockThirdPartyCookies = it
                            webViews.values.forEach { WebViewFactory.applyPreferences(it, app.preferences) }
                        },
                        onClearSiteData = ::clearAllSiteData,
                        onDismiss = { activeSheet = ActiveSheet.NONE }
                    )

                    ActiveSheet.NONE -> Unit
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractIntentUrl(intent)?.let { url ->
            createNewTab()
            navigateActiveTab(url)
        }
    }

    override fun onPause() {
        super.onPause()
        app.preferences.adBlockTotalCount = app.adBlockEngine.snapshot().totalBlocked
        webViews[activeTabId]?.onPause()
    }

    override fun onResume() {
        super.onResume()
        bookmarks = app.bookmarks.loadBookmarks()
        webViews[activeTabId]?.onResume()
    }

    override fun onDestroy() {
        app.preferences.adBlockTotalCount = app.adBlockEngine.snapshot().totalBlocked
        exitHtmlFullscreen()
        webViews.values.forEach { wv ->
            runCatching {
                wv.stopLoading()
                wv.destroy()
            }
        }
        webViews.clear()
        super.onDestroy()
    }

    private fun loadInitialState() {
        val prefs = app.preferences
        browserTheme = prefs.theme
        searchEngine = prefs.searchEngine
        uiScalePercent = prefs.uiScalePercent
        defaultDesktopMode = prefs.defaultDesktopMode
        drmL3Enabled = prefs.drmL3Enabled
        blockPopups = prefs.blockPopups
        videoAdSkipEnabled = prefs.videoAdSkipEnabled
        blockThirdPartyCookies = prefs.blockThirdPartyCookies
        customBlockRules = app.adBlockEngine.getCustomRules()
        bookmarks = app.bookmarks.loadBookmarks()
        history = app.history.loadHistory()
        refreshAdBlockStats()
    }

    private fun currentTab(): TabState {
        return tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
    }

    private fun updateTab(tabId: String, transform: (TabState) -> TabState) {
        val idx = tabs.indexOfFirst { it.id == tabId }
        if (idx >= 0) {
            tabs[idx] = transform(tabs[idx])
        }
    }

    private fun getOrCreateWebView(tabId: String): WebView {
        webViews[tabId]?.let { return it }
        val tab = tabs.firstOrNull { it.id == tabId }
        val webView = WebViewFactory.createConfiguredWebView(
            context = this,
            adBlockEngine = app.adBlockEngine,
            preferences = app.preferences,
            desktopMode = tab?.isDesktopMode ?: defaultDesktopMode,
            onPageStarted = { url ->
                mainHandler.post {
                    perTabBlocked[tabId] = 0
                    updateTab(tabId) {
                        it.copy(
                            url = url,
                            isStartPage = false,
                            isLoading = true,
                            progress = 10,
                            isSecure = UrlFormatter.isHttps(url)
                        )
                    }
                    if (tabId == activeTabId) refreshAdBlockStats()
                }
            },
            onPageFinished = { url, title ->
                mainHandler.post {
                    val wv = webViews[tabId]
                    val cleanTitle = title?.takeIf { it.isNotBlank() } ?: UrlFormatter.displayHost(url)
                    updateTab(tabId) {
                        it.copy(
                            url = url,
                            title = cleanTitle,
                            isLoading = false,
                            progress = 100,
                            canGoBack = wv?.canGoBack() ?: false,
                            canGoForward = wv?.canGoForward() ?: false,
                            isSecure = UrlFormatter.isHttps(url)
                        )
                    }
                    history = app.history.recordVisit(url, cleanTitle)
                    app.preferences.adBlockTotalCount = app.adBlockEngine.snapshot().totalBlocked
                    if (tabId == activeTabId) refreshAdBlockStats()
                }
            },
            onProgressChanged = { progress ->
                mainHandler.post {
                    updateTab(tabId) { it.copy(progress = progress, isLoading = progress < 100) }
                }
            },
            onTitleChanged = { title ->
                mainHandler.post {
                    updateTab(tabId) { it.copy(title = title) }
                }
            },
            onAdBlocked = {
                mainHandler.post {
                    perTabBlocked[tabId] = (perTabBlocked[tabId] ?: 0) + 1
                    if (tabId == activeTabId) refreshAdBlockStats()
                }
            },
            onEnterFullscreen = { view, callback ->
                mainHandler.post {
                    fullscreenCustomView = view
                    fullscreenCallback = callback
                    setSystemBarsHidden(true)
                }
            },
            onExitFullscreen = {
                mainHandler.post { exitHtmlFullscreen() }
            },
            onNewTabRequested = { url ->
                mainHandler.post {
                    createNewTab()
                    navigateActiveTab(url)
                }
            },
            onRenderProcessGone = {
                mainHandler.post {
                    val old = webViews.remove(tabId)
                    runCatching { old?.destroy() }
                    perTabBlocked.remove(tabId)
                    updateTab(tabId) { it.copy(isStartPage = true, isLoading = false, url = "", title = "New Tab") }
                    Toast.makeText(this@MainActivity, "Tab recovered from renderer crash", Toast.LENGTH_SHORT).show()
                }
            }
        )
        webViews[tabId] = webView
        return webView
    }

    private fun navigateActiveTab(rawInput: String) {
        val rawUrl = UrlFormatter.toNavigableUrl(rawInput, searchEngine)
        if (rawUrl.isBlank()) return
        val cleanedUrl = app.adBlockEngine.cleanNavigationUrl(rawUrl)
        val tabId = activeTabId
        val webView = getOrCreateWebView(tabId)
        updateTab(tabId) {
            it.copy(
                url = cleanedUrl,
                isStartPage = false,
                isLoading = true,
                progress = 5,
                isSecure = UrlFormatter.isHttps(cleanedUrl)
            )
        }
        webView.loadUrl(cleanedUrl)
    }

    private fun goHome() {
        exitHtmlFullscreen()
        applyFullscreenUi(false)
        updateTab(activeTabId) {
            it.copy(
                isStartPage = true,
                isLoading = false,
                title = "New Tab",
                canGoBack = webViews[activeTabId]?.url != null
            )
        }
        refreshAdBlockStats()
    }

    private fun handleNavigateBack() {
        val tab = currentTab()
        val wv = webViews[tab.id]
        if (tab.isStartPage && wv?.url != null) {
            updateTab(tab.id) {
                it.copy(
                    isStartPage = false,
                    title = wv.title?.takeIf { t -> t.isNotBlank() } ?: UrlFormatter.displayHost(wv.url.orEmpty()),
                    canGoBack = wv.canGoBack(),
                    canGoForward = wv.canGoForward()
                )
            }
            refreshAdBlockStats()
        } else if (!tab.isStartPage && wv != null && wv.canGoBack()) {
            wv.goBack()
        } else if (!tab.isStartPage) {
            goHome()
        } else {
            finish()
        }
    }

    private fun handleNavigateForward() {
        val wv = webViews[activeTabId]
        if (wv != null && wv.canGoForward()) {
            updateTab(activeTabId) { it.copy(isStartPage = false) }
            wv.goForward()
        }
    }

    private fun createNewTab() {
        exitHtmlFullscreen()
        val tab = TabState(isDesktopMode = defaultDesktopMode)
        tabs.add(tab)
        activeTabId = tab.id
        applyFullscreenUi(false)
        refreshAdBlockStats()
    }

    private fun closeTab(tabId: String) {
        val idx = tabs.indexOfFirst { it.id == tabId }
        if (idx < 0) return
        if (tabId == activeTabId) exitHtmlFullscreen()
        val tab = tabs[idx]
        if (!tab.isStartPage && UrlFormatter.isHttpOrHttps(tab.url)) {
            closedTabUrls.addFirst(tab.url)
            while (closedTabUrls.size > 15) closedTabUrls.removeLast()
        }
        perTabBlocked.remove(tabId)
        webViews.remove(tabId)?.let { wv ->
            runCatching {
                wv.stopLoading()
                wv.destroy()
            }
        }
        if (tabs.size == 1) {
            val replacement = TabState(isDesktopMode = defaultDesktopMode)
            tabs[0] = replacement
            activeTabId = replacement.id
        } else {
            tabs.removeAt(idx)
            if (activeTabId == tabId) {
                activeTabId = tabs[idx.coerceAtMost(tabs.lastIndex)].id
            }
        }
        refreshAdBlockStats()
    }

    private fun restoreLastClosedTab() {
        val url = closedTabUrls.removeFirstOrNull() ?: return
        createNewTab()
        navigateActiveTab(url)
    }

    private fun toggleDesktopMode() {
        val tab = currentTab()
        val next = !tab.isDesktopMode
        updateTab(tab.id) { it.copy(isDesktopMode = next) }
        webViews[tab.id]?.let { wv ->
            WebViewFactory.applyDesktopMode(wv, next)
            wv.reload()
        }
    }

    private fun toggleBookmarkForCurrentTab() {
        val tab = currentTab()
        if (!UrlFormatter.isHttpOrHttps(tab.url)) return
        val existing = bookmarks.firstOrNull { it.url.equals(tab.url, ignoreCase = true) }
        if (existing != null) {
            bookmarks = app.bookmarks.removeBookmark(existing.id)
            Toast.makeText(this, "Bookmark removed", Toast.LENGTH_SHORT).show()
        } else {
            bookmarks = app.bookmarks.addBookmark(tab.title, tab.url, pinned = false).second
            Toast.makeText(this, "Bookmark saved", Toast.LENGTH_SHORT).show()
        }
    }

    private fun clearAllSiteData() {
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
        WebStorage.getInstance().deleteAllData()
        webViews.values.forEach { it.clearCache(true) }
        app.history.clear()
        history = emptyList()
        Toast.makeText(this, "Cookies, cache & history cleared", Toast.LENGTH_SHORT).show()
    }

    private fun refreshAdBlockStats() {
        val snap = app.adBlockEngine.snapshot()
        adBlockStats = snap.copy(currentPageBlocked = perTabBlocked[activeTabId] ?: 0)
    }

    private fun applyFullscreenUi(enabled: Boolean) {
        isFullscreenUi = enabled
        setSystemBarsHidden(enabled || fullscreenCustomView != null)
    }

    private fun exitHtmlFullscreen() {
        if (fullscreenCustomView != null) {
            runCatching { fullscreenCallback?.onCustomViewHidden() }
            fullscreenCustomView = null
            fullscreenCallback = null
            setSystemBarsHidden(isFullscreenUi)
        }
    }

    private fun setSystemBarsHidden(hidden: Boolean) {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        if (hidden) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun extractIntentUrl(intent: Intent?): String? {
        if (intent?.action != Intent.ACTION_VIEW) return null
        val uri = intent.data ?: return null
        val scheme = uri.scheme?.lowercase()
        return if (scheme == "http" || scheme == "https") uri.toString() else null
    }
}
