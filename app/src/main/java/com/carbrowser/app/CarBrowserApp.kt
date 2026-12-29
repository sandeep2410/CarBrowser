package com.carbrowser.app

import android.app.Application
import com.carbrowser.app.adblock.AdBlockEngine
import com.carbrowser.app.data.BookmarkRepository
import com.carbrowser.app.data.BrowserPreferences
import com.carbrowser.app.data.HistoryRepository

class CarBrowserApp : Application() {

    lateinit var preferences: BrowserPreferences
        private set

    lateinit var bookmarks: BookmarkRepository
        private set

    lateinit var history: HistoryRepository
        private set

    lateinit var adBlockEngine: AdBlockEngine
        private set

    override fun onCreate() {
        super.onCreate()
        preferences = BrowserPreferences(this)
        bookmarks = BookmarkRepository(this)
        history = HistoryRepository(this)

        adBlockEngine = AdBlockEngine(
            initialCustomHosts = preferences.customBlockRules,
            initialAllowlist = preferences.allowlistedDomains,
            isEnabled = preferences.adBlockEnabled,
            strictMode = preferences.adBlockStrictMode,
            stripTrackingParams = preferences.stripTrackingParams,
            initialTotalBlocked = preferences.adBlockTotalCount
        )

        // Load bundled host blocklist synchronously (fast: ~250 domains < 5 ms)
        runCatching {
            assets.open("blocklist_hosts.txt").bufferedReader().useLines { lines ->
                adBlockEngine.loadHostRulesFromLines(lines)
            }
        }
    }
}
