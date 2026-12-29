package com.carbrowser.app.data

import android.content.Context
import android.content.SharedPreferences
import com.carbrowser.app.model.BrowserTheme
import com.carbrowser.app.model.SearchEngine
import com.carbrowser.app.security.SecurePrefs

/**
 * SharedPreferences-backed persistence for browser settings and ad-blocker state.
 * Sensitive domain lists (custom block rules, site allowlist, saved tab session)
 * are AES-256-GCM encrypted via Android Keystore ([SecurePrefs]).
 */
class BrowserPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val securePrefs = SecurePrefs(context, SECURE_PREFS_NAME)

    var theme: BrowserTheme
        get() = runCatching {
            BrowserTheme.valueOf(prefs.getString(KEY_THEME, BrowserTheme.AMOLED.name)!!)
        }.getOrDefault(BrowserTheme.AMOLED)
        set(value) = prefs.edit().putString(KEY_THEME, value.name).apply()

    var useDynamicColor: Boolean
        get() = prefs.getBoolean(KEY_DYNAMIC_COLOR, false)
        set(value) = prefs.edit().putBoolean(KEY_DYNAMIC_COLOR, value).apply()

    var secureScreenEnabled: Boolean
        get() = prefs.getBoolean(KEY_SECURE_SCREEN, false)
        set(value) = prefs.edit().putBoolean(KEY_SECURE_SCREEN, value).apply()

    var hasAcceptedDisclosure: Boolean
        get() = prefs.getBoolean(KEY_ACCEPTED_DISCLOSURE, false)
        set(value) = prefs.edit().putBoolean(KEY_ACCEPTED_DISCLOSURE, value).apply()

    var searchEngine: SearchEngine
        get() = runCatching {
            SearchEngine.valueOf(prefs.getString(KEY_SEARCH_ENGINE, SearchEngine.DUCKDUCKGO.name)!!)
        }.getOrDefault(SearchEngine.DUCKDUCKGO)
        set(value) = prefs.edit().putString(KEY_SEARCH_ENGINE, value.name).apply()

    var uiScalePercent: Int
        get() = prefs.getInt(KEY_UI_SCALE, 100).coerceIn(75, 140)
        set(value) = prefs.edit().putInt(KEY_UI_SCALE, value.coerceIn(75, 140)).apply()

    var defaultDesktopMode: Boolean
        get() = prefs.getBoolean(KEY_DESKTOP_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_DESKTOP_MODE, value).apply()

    var drmL3Enabled: Boolean
        get() = prefs.getBoolean(KEY_DRM_L3, true)
        set(value) = prefs.edit().putBoolean(KEY_DRM_L3, value).apply()

    var adBlockEnabled: Boolean
        get() = prefs.getBoolean(KEY_ADBLOCK_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_ADBLOCK_ENABLED, value).apply()

    var adBlockStrictMode: Boolean
        get() = prefs.getBoolean(KEY_ADBLOCK_STRICT, false)
        set(value) = prefs.edit().putBoolean(KEY_ADBLOCK_STRICT, value).apply()

    var stripTrackingParams: Boolean
        get() = prefs.getBoolean(KEY_STRIP_TRACKING, true)
        set(value) = prefs.edit().putBoolean(KEY_STRIP_TRACKING, value).apply()

    var blockPopups: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_POPUPS, true)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_POPUPS, value).apply()

    var adBlockTotalCount: Long
        get() = prefs.getLong(KEY_ADBLOCK_TOTAL, 0L)
        set(value) = prefs.edit().putLong(KEY_ADBLOCK_TOTAL, value.coerceAtLeast(0L)).apply()

    var customBlockRules: Set<String>
        get() = readEncryptedSet(KEY_CUSTOM_RULES)
        set(value) = writeEncryptedSet(KEY_CUSTOM_RULES, value)

    var allowlistedDomains: Set<String>
        get() = readEncryptedSet(KEY_ALLOWLIST)
        set(value) = writeEncryptedSet(KEY_ALLOWLIST, value)

    var blockThirdPartyCookies: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_3P_COOKIES, true)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_3P_COOKIES, value).apply()

    var videoAdSkipEnabled: Boolean
        get() = prefs.getBoolean(KEY_VIDEO_AD_SKIP, true)
        set(value) = prefs.edit().putBoolean(KEY_VIDEO_AD_SKIP, value).apply()

    var autoCheckUpdates: Boolean
        get() = prefs.getBoolean(KEY_AUTO_CHECK_UPDATES, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_CHECK_UPDATES, value).apply()

    var lastUpdateCheckMs: Long
        get() = prefs.getLong(KEY_LAST_UPDATE_CHECK, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_UPDATE_CHECK, value.coerceAtLeast(0L)).apply()

    var forceHighQualityVideo: Boolean
        get() = prefs.getBoolean(KEY_FORCE_HQ_VIDEO, true)
        set(value) = prefs.edit().putBoolean(KEY_FORCE_HQ_VIDEO, value).apply()

    var widescreenFillVideo: Boolean
        get() = prefs.getBoolean(KEY_WIDESCREEN_FILL, true)
        set(value) = prefs.edit().putBoolean(KEY_WIDESCREEN_FILL, value).apply()

    /** Encrypted tab session snapshot so open tabs survive process death. */
    fun saveTabSession(urls: List<String>, activeIndex: Int) {
        val clean = urls.take(20).joinToString("\n")
        securePrefs.putString(KEY_SAVED_TABS, clean)
        prefs.edit().putInt(KEY_SAVED_ACTIVE_TAB, activeIndex.coerceAtLeast(0)).apply()
    }

    fun loadSavedTabSession(): Pair<List<String>, Int> {
        val raw = securePrefs.getString(KEY_SAVED_TABS).orEmpty()
        val urls = raw.split('\n').filter { it.startsWith("https://") || it.startsWith("http://") }
        val active = prefs.getInt(KEY_SAVED_ACTIVE_TAB, 0).coerceIn(0, (urls.size - 1).coerceAtLeast(0))
        return urls to active
    }

    fun resetAll() {
        prefs.edit().clear().apply()
        securePrefs.clearAll()
    }

    private fun readEncryptedSet(key: String): Set<String> {
        val raw = securePrefs.getString(key)
        if (!raw.isNullOrBlank()) {
            return raw.split('\n').filter { it.isNotBlank() }.toSet()
        }
        val legacy = prefs.getStringSet(key, null)?.toSet()
        if (!legacy.isNullOrEmpty()) {
            writeEncryptedSet(key, legacy)
            prefs.edit().remove(key).apply()
            return legacy
        }
        return emptySet()
    }

    private fun writeEncryptedSet(key: String, values: Set<String>) {
        securePrefs.putString(key, values.sorted().joinToString("\n"))
    }

    companion object {
        private const val PREFS_NAME = "car_browser_prefs"
        private const val SECURE_PREFS_NAME = "car_browser_secure_prefs"
        private const val KEY_THEME = "theme"
        private const val KEY_DYNAMIC_COLOR = "use_dynamic_color"
        private const val KEY_SECURE_SCREEN = "secure_screen_enabled"
        private const val KEY_ACCEPTED_DISCLOSURE = "accepted_disclosure"
        private const val KEY_SEARCH_ENGINE = "search_engine"
        private const val KEY_UI_SCALE = "ui_scale_percent"
        private const val KEY_DESKTOP_MODE = "default_desktop_mode"
        private const val KEY_DRM_L3 = "drm_l3_enabled"
        private const val KEY_ADBLOCK_ENABLED = "adblock_enabled"
        private const val KEY_ADBLOCK_STRICT = "adblock_strict"
        private const val KEY_STRIP_TRACKING = "strip_tracking_params"
        private const val KEY_BLOCK_POPUPS = "block_popups"
        private const val KEY_ADBLOCK_TOTAL = "adblock_total_count"
        private const val KEY_CUSTOM_RULES = "adblock_custom_rules"
        private const val KEY_ALLOWLIST = "adblock_allowlist"
        private const val KEY_BLOCK_3P_COOKIES = "block_3p_cookies"
        private const val KEY_VIDEO_AD_SKIP = "video_ad_skip_enabled"
        private const val KEY_AUTO_CHECK_UPDATES = "auto_check_updates"
        private const val KEY_LAST_UPDATE_CHECK = "last_update_check_ms"
        private const val KEY_FORCE_HQ_VIDEO = "force_hq_video"
        private const val KEY_WIDESCREEN_FILL = "widescreen_fill_video"
        private const val KEY_SAVED_TABS = "saved_tabs_encrypted"
        private const val KEY_SAVED_ACTIVE_TAB = "saved_active_tab_idx"
    }
}
