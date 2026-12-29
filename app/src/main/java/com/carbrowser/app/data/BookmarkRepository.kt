package com.carbrowser.app.data

import android.content.Context
import com.carbrowser.app.model.Bookmark
import com.carbrowser.app.security.SecurePrefs
import org.json.JSONArray
import org.json.JSONObject

/**
 * AES-256-GCM encrypted, JSON-backed bookmarks repository with car-friendly default shortcuts.
 * Uses org.json + Android Keystore via [SecurePrefs] to avoid reflection/serialization overhead.
 */
class BookmarkRepository(context: Context) {

    private val securePrefs = SecurePrefs(context, PREFS_NAME)

    fun loadBookmarks(): List<Bookmark> {
        val raw = securePrefs.getString(KEY_BOOKMARKS)
        if (raw.isNullOrBlank()) {
            val defaults = defaultBookmarks()
            saveBookmarks(defaults)
            return defaults
        }
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val url = obj.optString("url")
                    if (url.isNotBlank()) {
                        add(
                            Bookmark(
                                id = obj.optString("id"),
                                title = obj.optString("title", UrlFormatter.displayHost(url)),
                                url = url,
                                pinnedToStartPage = obj.optBoolean("pinned", false),
                                accentColorHex = obj.optLong("color", 0xFF3B82F6L)
                            )
                        )
                    }
                }
            }
        }.getOrElse { defaultBookmarks() }
    }

    fun saveBookmarks(bookmarks: List<Bookmark>) {
        val arr = JSONArray()
        bookmarks.forEach { bm ->
            arr.put(
                JSONObject().apply {
                    put("id", bm.id)
                    put("title", bm.title)
                    put("url", bm.url)
                    put("pinned", bm.pinnedToStartPage)
                    put("color", bm.accentColorHex)
                }
            )
        }
        securePrefs.putString(KEY_BOOKMARKS, arr.toString())
    }

    fun addBookmark(title: String, url: String, pinned: Boolean = false): Pair<Boolean, List<Bookmark>> {
        val current = loadBookmarks()
        if (current.any { it.url.equals(url, ignoreCase = true) }) {
            return false to current
        }
        val cleanTitle = title.trim().ifEmpty { UrlFormatter.displayHost(url) }
        val updated = current + Bookmark(
            title = cleanTitle,
            url = url,
            pinnedToStartPage = pinned,
            accentColorHex = pickAccentColor(url)
        )
        saveBookmarks(updated)
        return true to updated
    }

    fun removeBookmark(id: String): List<Bookmark> {
        val updated = loadBookmarks().filterNot { it.id == id }
        saveBookmarks(updated)
        return updated
    }

    fun togglePinned(id: String): List<Bookmark> {
        val updated = loadBookmarks().map {
            if (it.id == id) it.copy(pinnedToStartPage = !it.pinnedToStartPage) else it
        }
        saveBookmarks(updated)
        return updated
    }

    fun clearAll() {
        securePrefs.clearAll()
    }

    private fun pickAccentColor(url: String): Long {
        val palette = listOf(0xFF3B82F6L, 0xFF2563EBL, 0xFF0EA5E9L, 0xFF6366F1L, 0xFF8B5CF6L, 0xFFEC4899L)
        return palette[(url.hashCode() and 0x7FFFFFFF) % palette.size]
    }

    companion object {
        private const val PREFS_NAME = "car_browser_bookmarks"
        private const val KEY_BOOKMARKS = "bookmarks_json"

        fun defaultBookmarks(): List<Bookmark> = listOf(
            Bookmark(
                id = "default_ddg",
                title = "DuckDuckGo",
                url = "https://duckduckgo.com",
                pinnedToStartPage = true,
                accentColorHex = 0xFFDE5833L
            ),
            Bookmark(
                id = "default_yt",
                title = "YouTube",
                url = "https://m.youtube.com",
                pinnedToStartPage = true,
                accentColorHex = 0xFFFF0033L
            ),
            Bookmark(
                id = "default_wiki",
                title = "Wikipedia",
                url = "https://en.m.wikipedia.org",
                pinnedToStartPage = true,
                accentColorHex = 0xFF64748BL
            ),
            Bookmark(
                id = "default_reddit",
                title = "Reddit",
                url = "https://www.reddit.com",
                pinnedToStartPage = true,
                accentColorHex = 0xFFFF4500L
            ),
            Bookmark(
                id = "default_news",
                title = "Hacker News",
                url = "https://news.ycombinator.com",
                pinnedToStartPage = true,
                accentColorHex = 0xFFFF6600L
            ),
            Bookmark(
                id = "default_weather",
                title = "Weather",
                url = "https://wttr.in",
                pinnedToStartPage = true,
                accentColorHex = 0xFF0EA5E9L
            )
        )
    }
}
