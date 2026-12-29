package com.sandeep.aafreebrowser.data

import android.content.Context
import com.sandeep.aafreebrowser.model.HistoryEntry
import com.sandeep.aafreebrowser.security.SecurePrefs
import org.json.JSONArray
import org.json.JSONObject

class HistoryRepository(context: Context) {

    private val securePrefs = SecurePrefs(context, PREFS_NAME)

    fun loadHistory(): List<HistoryEntry> {
        val raw = securePrefs.getString(KEY_HISTORY) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val url = obj.optString("url")
                    if (url.isNotBlank()) {
                        add(
                            HistoryEntry(
                                url = url,
                                title = obj.optString("title", UrlFormatter.displayHost(url)),
                                visitedAtMs = obj.optLong("ts", 0L)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun recordVisit(url: String, title: String): List<HistoryEntry> {
        if (!UrlFormatter.isHttpOrHttps(url)) return loadHistory()
        val current = loadHistory().filterNot { it.url == url }
        val entry = HistoryEntry(
            url = url,
            title = title.trim().ifEmpty { UrlFormatter.displayHost(url) },
            visitedAtMs = System.currentTimeMillis()
        )
        val updated = (listOf(entry) + current).take(MAX_ENTRIES)
        saveHistory(updated)
        return updated
    }

    fun clear() {
        securePrefs.remove(KEY_HISTORY)
    }

    private fun saveHistory(entries: List<HistoryEntry>) {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("url", e.url)
                    put("title", e.title)
                    put("ts", e.visitedAtMs)
                }
            )
        }
        securePrefs.putString(KEY_HISTORY, arr.toString())
    }

    companion object {
        private const val PREFS_NAME = "aa_free_browser_history"
        private const val KEY_HISTORY = "history_json"
        private const val MAX_ENTRIES = 100
    }
}
