package com.carbrowser.app

import android.app.Application
import com.carbrowser.app.adblock.AdBlockEngine
import com.carbrowser.app.data.BookmarkRepository
import com.carbrowser.app.data.BrowserPreferences
import com.carbrowser.app.data.HistoryRepository
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class CarBrowserApp : Application() {

    lateinit var preferences: BrowserPreferences
        private set

    lateinit var bookmarks: BookmarkRepository
        private set

    lateinit var history: HistoryRepository
        private set

    lateinit var adBlockEngine: AdBlockEngine
        private set

    /** Shared single-thread background executor for off-main-thread disk & Keystore I/O. */
    val ioExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    override fun onCreate() {
        super.onCreate()
        preferences = BrowserPreferences(this)
        bookmarks = BookmarkRepository(this)
        history = HistoryRepository(this)

        adBlockEngine = AdBlockEngine(
            isEnabled = preferences.adBlockEnabled,
            strictMode = preferences.adBlockStrictMode,
            stripTrackingParams = preferences.stripTrackingParams,
            initialTotalBlocked = preferences.adBlockTotalCount
        )

        // Load bundled host blocklist and encrypted custom rules/allowlist off the main thread
        ioExecutor.execute {
            runCatching {
                assets.open("blocklist_hosts.txt").bufferedReader().useLines { lines ->
                    adBlockEngine.loadHostRulesFromLines(lines)
                }
            }
            preferences.customBlockRules.forEach { adBlockEngine.addCustomRule(it) }
            preferences.allowlistedDomains.forEach { adBlockEngine.addAllowlistedDomain(it) }
        }
    }
}
