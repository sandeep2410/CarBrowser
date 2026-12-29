package com.carbrowser.app

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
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
import com.carbrowser.app.adblock.AdBlockStats
import com.carbrowser.app.data.UrlFormatter
import com.carbrowser.app.model.ActiveSheet
import com.carbrowser.app.model.Bookmark
import com.carbrowser.app.model.BrowserTheme
import com.carbrowser.app.model.HistoryEntry
import com.carbrowser.app.model.SearchEngine
import com.carbrowser.app.model.TabState
import com.carbrowser.app.security.KeystoreManager
import com.carbrowser.app.ui.AdBlockSheet
import com.carbrowser.app.ui.AddressBarSheet
import com.carbrowser.app.ui.BookmarksAndHistorySheet
import com.carbrowser.app.ui.BrowserMenuSheet
import com.carbrowser.app.ui.BrowserScreen
import com.carbrowser.app.ui.FirstLaunchDisclosureDialog
import com.carbrowser.app.ui.SettingsSheet
import com.carbrowser.app.ui.TabsSheet
import com.carbrowser.app.ui.UpdateAvailableDialog
import com.carbrowser.app.ui.theme.CarBrowserTheme
import com.carbrowser.app.update.ReleaseInfo
import com.carbrowser.app.update.UpdateCheckResult
import com.carbrowser.app.update.UpdateChecker
import com.carbrowser.app.web.WebScripts
import com.carbrowser.app.web.WebViewFactory
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val updateExecutor = Executors.newSingleThreadExecutor()
    private val app by lazy { application as CarBrowserApp }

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
    private var useDynamicColor by mutableStateOf(false)
    private var secureScreenEnabled by mutableStateOf(false)
    private var showFirstLaunchDisclosure by mutableStateOf(false)
    private var searchEngine by mutableStateOf(SearchEngine.DUCKDUCKGO)
    private var uiScalePercent by mutableIntStateOf(100)
    private var defaultDesktopMode by mutableStateOf(false)
    private var drmL3Enabled by mutableStateOf(true)
    private var blockPopups by mutableStateOf(true)
    private var videoAdSkipEnabled by mutableStateOf(true)
    private var blockThirdPartyCookies by mutableStateOf(true)
    private var forceHighQualityVideo by mutableStateOf(true)
    private var widescreenFillVideo by mutableStateOf(true)
    private var autoCheckUpdates by mutableStateOf(true)
    private var isCheckingUpdates by mutableStateOf(false)
    private var updateStatusMessage by mutableStateOf<String?>(null)
    private var availableUpdate by mutableStateOf<ReleaseInfo?>(null)

    private var adBlockStats by mutableStateOf(AdBlockStats())
    private var customBlockRules by mutableStateOf<Set<String>>(emptySet())
    private var bookmarks by mutableStateOf<List<Bookmark>>(emptyList())
    private var history by mutableStateOf<List<HistoryEntry>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val initialTab = TabState(isDesktopMode = app.preferences.defaultDesktopMode)
        tabs.add(initialTab)
        activeTabId = initialTab.id

        // Open incoming HTTP(S) intent if launched with a URL (upgrades http:// to https://)
        val intentUrl = extractIntentUrl(intent)
        loadInitialState(restoreTabs = intentUrl == null)
        intentUrl?.let { navigateActiveTab(it) }

        // Silent daily update check when enabled
        maybeAutoCheckForUpdates()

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

            CarBrowserTheme(
                browserTheme = browserTheme,
                useDynamicColor = useDynamicColor
            ) {
                BrowserScreen(
                    activeTab = activeTab,
                    tabCount = tabs.size,
                    activeWebView = activeWebView,
                    fullscreenCustomView = fullscreenCustomView,
                    isFullscreenUi = isFullscreenUi,
                    adBlockStats = adBlockStats,
                    searchEngine = searchEngine,
                    pinnedBookmarks = bookmarks.filter { it.pinnedToStartPage },
                    widescreenFillVideo = widescreenFillVideo,
                    onNavigate = ::navigateActiveTab,
                    onBack = ::handleNavigateBack,
                    onForward = ::handleNavigateForward,
                    onReload = { webViews[activeTabId]?.reload() },
                    onHome = ::goHome,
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
                    onToggleFullscreenUi = { applyFullscreenUi(!isFullscreenUi) },
                    onToggleWidescreenFill = ::toggleWidescreenFill
                )

                when (activeSheet) {
                    ActiveSheet.MENU -> BrowserMenuSheet(
                        activeTab = activeTab,
                        tabCount = tabs.size,
                        searchEngine = searchEngine,
                        adBlockStats = adBlockStats,
                        isFullscreenUi = isFullscreenUi,
                        isBookmarked = bookmarks.any { it.url.equals(activeTab.url, ignoreCase = true) },
                        widescreenFillVideo = widescreenFillVideo,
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
                        onToggleWidescreenFill = ::toggleWidescreenFill,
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
                            val target = tabs.firstOrNull { it.id == id }
                            if (target != null && !target.isStartPage && webViews[id] == null && target.url.isNotBlank()) {
                                getOrCreateWebView(id).loadUrl(target.url)
                            }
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
                            app.ioExecutor.execute {
                                val (added, updated) = app.bookmarks.addBookmark(title, url, pinned = false)
                                mainHandler.post {
                                    bookmarks = updated
                                    Toast.makeText(
                                        this@MainActivity,
                                        if (added) "Bookmark saved" else "Already bookmarked",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        onTogglePin = { id ->
                            app.ioExecutor.execute {
                                val updated = app.bookmarks.togglePinned(id)
                                mainHandler.post { bookmarks = updated }
                            }
                        },
                        onDeleteBookmark = { id ->
                            app.ioExecutor.execute {
                                val updated = app.bookmarks.removeBookmark(id)
                                mainHandler.post { bookmarks = updated }
                            }
                        },
                        onClearHistory = {
                            history = emptyList()
                            app.ioExecutor.execute { app.history.clear() }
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
                            val updatedAllowlist = app.adBlockEngine.getAllowlist()
                            app.ioExecutor.execute { app.preferences.allowlistedDomains = updatedAllowlist }
                            refreshAdBlockStats()
                        },
                        onAddCustomRule = { raw ->
                            val added = app.adBlockEngine.addCustomRule(raw)
                            if (added != null) {
                                val updatedRules = app.adBlockEngine.getCustomRules()
                                customBlockRules = updatedRules
                                app.ioExecutor.execute { app.preferences.customBlockRules = updatedRules }
                                refreshAdBlockStats()
                            } else {
                                Toast.makeText(this@MainActivity, "Invalid domain rule", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onRemoveCustomRule = { rule ->
                            app.adBlockEngine.removeCustomRule(rule)
                            val updatedRules = app.adBlockEngine.getCustomRules()
                            customBlockRules = updatedRules
                            app.ioExecutor.execute { app.preferences.customBlockRules = updatedRules }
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
                        useDynamicColor = useDynamicColor,
                        secureScreenEnabled = secureScreenEnabled,
                        searchEngine = searchEngine,
                        uiScalePercent = uiScalePercent,
                        defaultDesktopMode = defaultDesktopMode,
                        drmL3Enabled = drmL3Enabled,
                        blockThirdPartyCookies = blockThirdPartyCookies,
                        forceHighQualityVideo = forceHighQualityVideo,
                        widescreenFillVideo = widescreenFillVideo,
                        autoCheckUpdates = autoCheckUpdates,
                        isCheckingUpdates = isCheckingUpdates,
                        updateStatusMessage = updateStatusMessage,
                        onThemeChange = {
                            browserTheme = it
                            app.preferences.theme = it
                        },
                        onDynamicColorChange = { enabled ->
                            useDynamicColor = enabled
                            app.preferences.useDynamicColor = enabled
                        },
                        onSecureScreenChange = { enabled ->
                            secureScreenEnabled = enabled
                            app.preferences.secureScreenEnabled = enabled
                            applySecureScreen(enabled)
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
                        onForceHighQualityChange = { enabled ->
                            forceHighQualityVideo = enabled
                            app.preferences.forceHighQualityVideo = enabled
                            if (enabled) {
                                webViews.values.forEach { it.evaluateJavascript(WebScripts.YOUTUBE_HIGH_QUALITY_JS, null) }
                            }
                        },
                        onWidescreenFillChange = { enabled ->
                            applyWidescreenFill(enabled)
                        },
                        onAutoCheckUpdatesChange = { enabled ->
                            autoCheckUpdates = enabled
                            app.preferences.autoCheckUpdates = enabled
                        },
                        onCheckForUpdates = { checkForUpdates(manual = true) },
                        onOpenPrivacyPolicy = ::openPrivacyPolicy,
                        onClearSiteData = ::clearAllSiteData,
                        onResetAllData = ::resetAllAppData,
                        onDismiss = { activeSheet = ActiveSheet.NONE }
                    )

                    ActiveSheet.NONE -> Unit
                }

                if (showFirstLaunchDisclosure) {
                    FirstLaunchDisclosureDialog(
                        onAccept = {
                            showFirstLaunchDisclosure = false
                            app.preferences.hasAcceptedDisclosure = true
                        },
                        onReadPrivacy = {
                            showFirstLaunchDisclosure = false
                            openPrivacyPolicy()
                        }
                    )
                }

                availableUpdate?.let { release ->
                    UpdateAvailableDialog(
                        currentVersion = BuildConfig.VERSION_NAME,
                        release = release,
                        onDownload = {
                            openExternalUpdateUrl(release)
                            availableUpdate = null
                        },
                        onDismiss = { availableUpdate = null }
                    )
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
        saveTabSession()
        webViews[activeTabId]?.onPause()
    }

    override fun onResume() {
        super.onResume()
        app.ioExecutor.execute {
            val loaded = app.bookmarks.loadBookmarks()
            mainHandler.post {
                if (!isFinishing && !isDestroyed) {
                    bookmarks = loaded
                }
            }
        }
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
        updateExecutor.shutdownNow()
        super.onDestroy()
    }

    private fun loadInitialState(restoreTabs: Boolean) {
        val prefs = app.preferences
        browserTheme = prefs.theme
        useDynamicColor = prefs.useDynamicColor
        secureScreenEnabled = prefs.secureScreenEnabled
        showFirstLaunchDisclosure = !prefs.hasAcceptedDisclosure
        searchEngine = prefs.searchEngine
        uiScalePercent = prefs.uiScalePercent
        defaultDesktopMode = prefs.defaultDesktopMode
        drmL3Enabled = prefs.drmL3Enabled
        blockPopups = prefs.blockPopups
        videoAdSkipEnabled = prefs.videoAdSkipEnabled
        blockThirdPartyCookies = prefs.blockThirdPartyCookies
        forceHighQualityVideo = prefs.forceHighQualityVideo
        widescreenFillVideo = prefs.widescreenFillVideo
        autoCheckUpdates = prefs.autoCheckUpdates
        applySecureScreen(secureScreenEnabled)
        refreshAdBlockStats()

        app.ioExecutor.execute {
            val loadedRules = app.adBlockEngine.getCustomRules()
            val loadedBookmarks = app.bookmarks.loadBookmarks()
            val loadedHistory = app.history.loadHistory()
            val (savedUrls, savedActiveIdx) = prefs.loadSavedTabSession()

            mainHandler.post {
                if (isFinishing || isDestroyed) return@post
                customBlockRules = loadedRules
                bookmarks = loadedBookmarks
                history = loadedHistory
                refreshAdBlockStats()

                if (restoreTabs &&
                    savedUrls.isNotEmpty() &&
                    tabs.size == 1 &&
                    tabs[0].isStartPage &&
                    webViews[tabs[0].id] == null
                ) {
                    val restored = savedUrls.map { url ->
                        TabState(
                            url = url,
                            title = UrlFormatter.displayHost(url),
                            isStartPage = false,
                            isDesktopMode = defaultDesktopMode,
                            isSecure = UrlFormatter.isHttps(url)
                        )
                    }
                    tabs.clear()
                    tabs.addAll(restored)
                    val targetIdx = savedActiveIdx.coerceIn(0, restored.lastIndex)
                    val targetTab = restored[targetIdx]
                    activeTabId = targetTab.id
                    getOrCreateWebView(targetTab.id).loadUrl(targetTab.url)
                }
            }
        }
    }

    private fun saveTabSession() {
        val urls = tabs.filter { !it.isStartPage && UrlFormatter.isHttpOrHttps(it.url) }.map { it.url }
        val activeUrl = currentTab().url
        val activeIdx = urls.indexOfFirst { it == activeUrl }.coerceAtLeast(0)
        app.ioExecutor.execute {
            app.preferences.saveTabSession(urls, activeIdx)
        }
    }

    private fun applySecureScreen(enabled: Boolean) {
        if (enabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    private fun openPrivacyPolicy() {
        createNewTab()
        navigateActiveTab(PRIVACY_POLICY_URL)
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
                    app.preferences.adBlockTotalCount = app.adBlockEngine.snapshot().totalBlocked
                    saveTabSession()
                    if (tabId == activeTabId) refreshAdBlockStats()
                    app.ioExecutor.execute {
                        val updatedHistory = app.history.recordVisit(url, cleanTitle)
                        mainHandler.post {
                            if (!isFinishing && !isDestroyed) {
                                history = updatedHistory
                            }
                        }
                    }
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
        saveTabSession()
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
        saveTabSession()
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
        app.ioExecutor.execute {
            val (msg, updated) = if (existing != null) {
                "Bookmark removed" to app.bookmarks.removeBookmark(existing.id)
            } else {
                "Bookmark saved" to app.bookmarks.addBookmark(tab.title, tab.url, pinned = false).second
            }
            mainHandler.post {
                if (!isFinishing && !isDestroyed) {
                    bookmarks = updated
                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun clearAllSiteData() {
        CookieManager.getInstance().removeAllCookies { _ ->
            CookieManager.getInstance().flush()
            mainHandler.post {
                if (!isFinishing && !isDestroyed) {
                    Toast.makeText(this, "Cookies, cache & history cleared", Toast.LENGTH_SHORT).show()
                }
            }
        }
        WebStorage.getInstance().deleteAllData()
        webViews.values.forEach { it.clearCache(true) }
        history = emptyList()
        app.ioExecutor.execute { app.history.clear() }
    }

    private fun resetAllAppData() {
        exitHtmlFullscreen()
        CookieManager.getInstance().removeAllCookies { _ ->
            CookieManager.getInstance().flush()
        }
        WebStorage.getInstance().deleteAllData()
        webViews.values.forEach { wv ->
            runCatching {
                wv.clearCache(true)
                wv.stopLoading()
                wv.destroy()
            }
        }
        webViews.clear()
        perTabBlocked.clear()
        closedTabUrls.clear()

        app.adBlockEngine.getCustomRules().forEach { app.adBlockEngine.removeCustomRule(it) }
        app.adBlockEngine.getAllowlist().forEach { app.adBlockEngine.removeAllowlistedDomain(it) }
        app.adBlockEngine.isEnabled = true
        app.adBlockEngine.strictMode = false
        app.adBlockEngine.stripTrackingParams = true
        app.adBlockEngine.resetStats()

        app.ioExecutor.execute {
            app.bookmarks.clearAll()
            app.history.clear()
            app.preferences.resetAll()
            KeystoreManager.deleteMasterKey()
            val defaults = app.bookmarks.loadBookmarks()

            mainHandler.post {
                if (isFinishing || isDestroyed) return@post
                browserTheme = BrowserTheme.AMOLED
                useDynamicColor = false
                secureScreenEnabled = false
                showFirstLaunchDisclosure = true
                searchEngine = SearchEngine.DUCKDUCKGO
                uiScalePercent = 100
                defaultDesktopMode = false
                drmL3Enabled = true
                blockPopups = true
                videoAdSkipEnabled = true
                blockThirdPartyCookies = true
                forceHighQualityVideo = true
                widescreenFillVideo = true
                autoCheckUpdates = true
                updateStatusMessage = null
                availableUpdate = null
                customBlockRules = emptySet()
                bookmarks = defaults
                history = emptyList()
                applySecureScreen(false)

                val freshTab = TabState(isDesktopMode = false)
                tabs.clear()
                tabs.add(freshTab)
                activeTabId = freshTab.id
                applyFullscreenUi(false)
                refreshAdBlockStats()
                Toast.makeText(this, "All app data & encryption keys reset", Toast.LENGTH_SHORT).show()
            }
        }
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

    private fun toggleWidescreenFill() {
        applyWidescreenFill(!widescreenFillVideo)
    }

    private fun applyWidescreenFill(enabled: Boolean) {
        widescreenFillVideo = enabled
        app.preferences.widescreenFillVideo = enabled
        val script = WebScripts.buildVideoFitJs(enabled)
        webViews.values.forEach { wv ->
            wv.evaluateJavascript(script, null)
        }
    }

    private fun extractIntentUrl(intent: Intent?): String? {
        if (intent?.action != Intent.ACTION_VIEW) return null
        val uri = intent.data ?: return null
        val scheme = uri.scheme?.lowercase()
        return when (scheme) {
            "https" -> uri.toString()
            "http" -> {
                Toast.makeText(this, "Upgraded link to HTTPS", Toast.LENGTH_SHORT).show()
                uri.buildUpon().scheme("https").build().toString()
            }
            else -> null
        }
    }

    private fun maybeAutoCheckForUpdates() {
        if (!autoCheckUpdates) return
        val now = System.currentTimeMillis()
        if (now - app.preferences.lastUpdateCheckMs < UpdateChecker.AUTO_CHECK_INTERVAL_MS) return
        checkForUpdates(manual = false)
    }

    private fun checkForUpdates(manual: Boolean) {
        if (isCheckingUpdates || updateExecutor.isShutdown) return
        isCheckingUpdates = true
        if (manual) updateStatusMessage = "Checking GitHub Releases…"

        val currentVersion = BuildConfig.VERSION_NAME
        updateExecutor.execute {
            val result = UpdateChecker.checkLatestRelease(currentVersion)
            mainHandler.post {
                if (isFinishing || isDestroyed) return@post
                isCheckingUpdates = false
                when (result) {
                    is UpdateCheckResult.UpdateAvailable -> {
                        app.preferences.lastUpdateCheckMs = System.currentTimeMillis()
                        updateStatusMessage = "Update available: v${result.release.version}"
                        availableUpdate = result.release
                    }
                    is UpdateCheckResult.UpToDate -> {
                        app.preferences.lastUpdateCheckMs = System.currentTimeMillis()
                        if (manual) {
                            updateStatusMessage = "You're up to date (v${result.currentVersion})"
                        }
                    }
                    is UpdateCheckResult.Error -> {
                        if (manual) {
                            updateStatusMessage = result.message
                        }
                    }
                }
            }
        }
    }

    private fun openExternalUpdateUrl(release: ReleaseInfo) {
        val targetUrl = release.apkDownloadUrl ?: release.releasePageUrl
        val uri = android.net.Uri.parse(targetUrl)
        val viewIntent = Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE)

        // Prefer opening the verified GitHub download outside Car Browser so Android handles download & install cleanly
        val launchedExternally = runCatching {
            val candidates = packageManager.queryIntentActivities(viewIntent, 0)
                .mapNotNull { it.activityInfo }
                .filter { it.packageName != packageName }
            if (candidates.isNotEmpty()) {
                val target = Intent(viewIntent).setPackage(candidates.first().packageName)
                startActivity(target)
                true
            } else {
                false
            }
        }.getOrDefault(false)

        if (!launchedExternally) {
            createNewTab()
            navigateActiveTab(release.releasePageUrl)
        }
    }

    companion object {
        private const val PRIVACY_POLICY_URL =
            "https://github.com/${UpdateChecker.REPO_SLUG}/blob/main/PRIVACY.md"
    }
}
