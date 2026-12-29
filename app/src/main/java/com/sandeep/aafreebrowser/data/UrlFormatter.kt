package com.sandeep.aafreebrowser.data

import com.sandeep.aafreebrowser.model.SearchEngine
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Pure-Kotlin URL normalization, search fallback, and safe display helpers.
 */
object UrlFormatter {

    private val SCHEME_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://.*")
    private val IPV4_REGEX = Regex("^(\\d{1,3}\\.){3}\\d{1,3}(:\\d+)?(/.*)?$")
    private val DOMAIN_LIKE_REGEX = Regex("^([a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,}(:\\d+)?(/.*)?$")
    private val LOCALHOST_REGEX = Regex("^localhost(:\\d+)?(/.*)?$", RegexOption.IGNORE_CASE)
    private val EXTRACT_URL_REGEX = Regex("https?://[^\\s<>\"']+", RegexOption.IGNORE_CASE)

    /**
     * Turns raw omnibox input into a safe HTTP/HTTPS URL or search query URL.
     * Rejects dangerous schemes like javascript: or file: from user entry by treating them as searches.
     */
    fun toNavigableUrl(
        rawInput: String,
        searchEngine: SearchEngine = SearchEngine.DUCKDUCKGO
    ): String {
        val input = rawInput.trim()
        if (input.isEmpty()) return ""

        if (SCHEME_REGEX.matches(input)) {
            val scheme = input.substringBefore("://").lowercase()
            if (scheme == "http" || scheme == "https") {
                return input
            }
            return buildSearchUrl(input, searchEngine)
        }

        val lower = input.lowercase()
        if (lower.startsWith("javascript:") || lower.startsWith("file:") || lower.startsWith("data:") || lower.startsWith("content:")) {
            return buildSearchUrl(input, searchEngine)
        }

        if (!input.contains(' ')) {
            if (LOCALHOST_REGEX.matches(input) || IPV4_REGEX.matches(input)) {
                return "http://$input"
            }
            if (DOMAIN_LIKE_REGEX.matches(input)) {
                return "https://$input"
            }
        }

        return buildSearchUrl(input, searchEngine)
    }

    fun buildSearchUrl(query: String, searchEngine: SearchEngine = SearchEngine.DUCKDUCKGO): String {
        val encoded = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8.name())
        return "${searchEngine.queryPrefix}$encoded"
    }

    fun displayHost(url: String): String {
        if (url.isBlank()) return "New Tab"
        return try {
            val uri = URI(url)
            val host = uri.host ?: return url
            host.removePrefix("www.").ifBlank { url }
        } catch (_: Exception) {
            url
        }
    }

    fun isHttpOrHttps(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        return try {
            val scheme = URI(url).scheme?.lowercase()
            scheme == "http" || scheme == "https"
        } catch (_: Exception) {
            false
        }
    }

    fun isHttps(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        return try {
            URI(url).scheme?.lowercase() == "https"
        } catch (_: Exception) {
            false
        }
    }

    /** Extracts the first HTTP(S) URL from shared plain text (used by ShareBookmarkActivity). */
    fun extractFirstUrl(text: String?): String? {
        if (text.isNullOrBlank()) return null
        val match = EXTRACT_URL_REGEX.find(text)?.value ?: return null
        return match.trimEnd('.', ',', ';', ')', ']')
    }
}
