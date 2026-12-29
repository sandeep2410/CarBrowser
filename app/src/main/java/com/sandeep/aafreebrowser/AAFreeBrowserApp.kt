package com.sandeep.aafreebrowser

import android.app.Application
import com.sandeep.aafreebrowser.adblock.AdBlockEngine
import com.sandeep.aafreebrowser.data.BookmarkRepository
import com.sandeep.aafreebrowser.data.BrowserPreferences
import com.sandeep.aafreebrowser.data.HistoryRepository

class AAFreeBrowserApp : Application() {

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
