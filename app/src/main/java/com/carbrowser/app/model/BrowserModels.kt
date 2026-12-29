package com.carbrowser.app.model

import java.util.UUID

enum class BrowserTheme(val label: String) {
    AMOLED("True Black (AMOLED)"),
    DARK("Car Dark"),
    LIGHT("Daylight"),
    SYSTEM("System Default")
}

enum class UserAgentProfile(val label: String) {
    MOBILE("Mobile"),
    DESKTOP("Desktop")
}

enum class SearchEngine(val label: String, val queryPrefix: String) {
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q="),
    BRAVE("Brave Search", "https://search.brave.com/search?q="),
    STARTPAGE("Startpage", "https://www.startpage.com/do/search?q="),
    GOOGLE("Google", "https://www.google.com/search?q=")
}

data class Bookmark(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val pinnedToStartPage: Boolean = false,
    val accentColorHex: Long = 0xFF3B82F6
)

data class HistoryEntry(
    val url: String,
    val title: String,
    val visitedAtMs: Long = System.currentTimeMillis()
)

data class TabState(
    val id: String = UUID.randomUUID().toString(),
    val url: String = "",
    val title: String = "New Tab",
    val isStartPage: Boolean = true,
    val isDesktopMode: Boolean = false,
    val progress: Int = 0,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isSecure: Boolean = false
)

enum class ActiveSheet {
    NONE,
    MENU,
    ADDRESS_BAR,
    TABS,
    BOOKMARKS,
    AD_BLOCK,
    SETTINGS
}
