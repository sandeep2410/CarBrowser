package com.sandeep.aafreebrowser.adblock

import java.net.URI
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Thread-safe, zero-allocation-friendly ad and tracker blocking engine.
 * Supports:
 * - O(labels) exact + parent-domain HashSet matching (default + user custom rules)
 * - URL path/query pattern blocking (standard + strict mode)
 * - Per-site allowlisting (including subdomains)
 * - Tracking query parameter stripping
 * - Live counters and recent blocked-host log
 */
class AdBlockEngine(
    initialBlockedHosts: Collection<String> = emptyList(),
    initialCustomHosts: Collection<String> = emptyList(),
    initialAllowlist: Collection<String> = emptyList(),
    @Volatile var isEnabled: Boolean = true,
    @Volatile var strictMode: Boolean = false,
    @Volatile var stripTrackingParams: Boolean = true,
    initialTotalBlocked: Long = 0L
) {
    private val defaultHosts: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val customHosts: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val allowlist: MutableSet<String> = ConcurrentHashMap.newKeySet()

    private val totalBlockedCounter = AtomicLong(initialTotalBlocked)
    private val pageBlockedCounter = AtomicInteger(0)
    private val recentBlockedLock = Any()
    private val recentBlocked = ArrayDeque<String>(MAX_RECENT_HOSTS)

    init {
        initialBlockedHosts.forEach { raw ->
            AdBlockRules.parseDomainRule(raw)?.let(defaultHosts::add)
        }
        initialCustomHosts.forEach { raw ->
            AdBlockRules.parseDomainRule(raw)?.let(customHosts::add)
        }
        initialAllowlist.forEach { raw ->
            normalizeHost(raw)?.let(allowlist::add)
        }
    }

    /** Load additional host rules from lines (e.g., bundled asset file). */
    fun loadHostRulesFromLines(lines: Sequence<String>): Int {
        var added = 0
        for (line in lines) {
            val domain = AdBlockRules.parseDomainRule(line) ?: continue
            if (defaultHosts.add(domain)) added++
        }
        return added
    }

    /**
     * Returns true if the sub-resource request should be blocked.
     * Never blocks top-level main-frame navigations or non-HTTP(S) schemes.
     */
    fun shouldBlock(
        requestUrl: String,
        pageUrl: String?,
        isMainFrame: Boolean
    ): Boolean {
        if (!isEnabled || isMainFrame) return false

        val requestUri = safeParseUri(requestUrl) ?: return false
        val scheme = requestUri.scheme?.lowercase() ?: return false
        if (scheme != "http" && scheme != "https") return false

        val pageHost = pageUrl?.let { safeExtractHost(it) }
        if (isAllowlisted(pageHost)) return false

        val reqHost = normalizeHost(requestUri.host) ?: return false
        if (isDomainBlocked(reqHost)) {
            recordBlocked(reqHost)
            return true
        }

        val lowerUrl = requestUrl.lowercase()
        // Avoid strict generic path heuristics against same-origin resources
        val sameHost = pageHost != null && (reqHost == pageHost || reqHost.endsWith(".$pageHost"))
        val pathAndQuery = buildString {
            append(requestUri.rawPath ?: "")
            val q = requestUri.rawQuery
            if (!q.isNullOrEmpty()) {
                append('?')
                append(q)
            }
        }.lowercase()

        for (pattern in AdBlockRules.URL_PATH_PATTERNS) {
            if (pathAndQuery.contains(pattern)) {
                recordBlocked("$reqHost$pattern")
                return true
            }
        }

        if (strictMode && !sameHost) {
            for (pattern in AdBlockRules.STRICT_URL_PATTERNS) {
                if (lowerUrl.contains(pattern)) {
                    recordBlocked("$reqHost$pattern")
                    return true
                }
            }
        }

        return false
    }

    fun isDomainBlocked(host: String?): Boolean {
        val normalized = normalizeHost(host) ?: return false
        var candidate = normalized
        while (candidate.isNotEmpty()) {
            if (candidate in defaultHosts || candidate in customHosts) return true
            val dot = candidate.indexOf('.')
            if (dot == -1) break
            candidate = candidate.substring(dot + 1)
        }
        return false
    }

    fun isAllowlisted(host: String?): Boolean {
        val normalized = normalizeHost(host) ?: return false
        var candidate = normalized
        while (candidate.isNotEmpty()) {
            if (candidate in allowlist) return true
            val dot = candidate.indexOf('.')
            if (dot == -1) break
            candidate = candidate.substring(dot + 1)
        }
        return false
    }

    fun cleanNavigationUrl(url: String): String {
        return if (isEnabled && stripTrackingParams) {
            AdBlockRules.stripTrackingParams(url)
        } else {
            url
        }
    }

    fun onNewPageStarted() {
        pageBlockedCounter.set(0)
        synchronized(recentBlockedLock) {
            recentBlocked.clear()
        }
    }

    fun addCustomRule(rawRule: String): String? {
        val parsed = AdBlockRules.parseDomainRule(rawRule) ?: return null
        customHosts.add(parsed)
        return parsed
    }

    fun removeCustomRule(domain: String): Boolean {
        val normalized = normalizeHost(domain) ?: return false
        return customHosts.remove(normalized)
    }

    fun getCustomRules(): Set<String> = Collections.unmodifiableSet(customHosts.toSet())

    fun addAllowlistedDomain(rawDomain: String): String? {
        val normalized = normalizeHost(rawDomain) ?: return null
        allowlist.add(normalized)
        return normalized
    }

    fun removeAllowlistedDomain(rawDomain: String): Boolean {
        val normalized = normalizeHost(rawDomain) ?: return false
        return allowlist.remove(normalized)
    }

    fun toggleAllowlistForUrl(url: String?): Boolean {
        val host = url?.let(::safeExtractHost) ?: return false
        return if (isAllowlisted(host)) {
            removeAllowlistedDomain(host)
            // Also remove any matching parent domain if present
            var candidate = host
            while (candidate.isNotEmpty()) {
                allowlist.remove(candidate)
                val dot = candidate.indexOf('.')
                if (dot == -1) break
                candidate = candidate.substring(dot + 1)
            }
            false
        } else {
            addAllowlistedDomain(host)
            true
        }
    }

    fun getAllowlist(): Set<String> = Collections.unmodifiableSet(allowlist.toSet())

    fun resetStats() {
        totalBlockedCounter.set(0L)
        pageBlockedCounter.set(0)
        synchronized(recentBlockedLock) {
            recentBlocked.clear()
        }
    }

    fun snapshot(): AdBlockStats {
        val recent = synchronized(recentBlockedLock) { recentBlocked.toList() }
        return AdBlockStats(
            isEnabled = isEnabled,
            strictMode = strictMode,
            stripTrackingParams = stripTrackingParams,
            totalBlocked = totalBlockedCounter.get(),
            currentPageBlocked = pageBlockedCounter.get(),
            hostRuleCount = defaultHosts.size,
            customRuleCount = customHosts.size,
            allowlistedDomains = allowlist.toSet(),
            recentBlockedHosts = recent
        )
    }

    private fun recordBlocked(label: String) {
        totalBlockedCounter.incrementAndGet()
        pageBlockedCounter.incrementAndGet()
        synchronized(recentBlockedLock) {
            recentBlocked.remove(label)
            recentBlocked.addFirst(label)
            while (recentBlocked.size > MAX_RECENT_HOSTS) {
                recentBlocked.removeLast()
            }
        }
    }

    companion object {
        private const val MAX_RECENT_HOSTS = 25

        fun normalizeHost(raw: String?): String? {
            if (raw.isNullOrBlank()) return null
            var h = raw.trim().lowercase()
            if (h.contains("://")) {
                h = safeParseUri(h)?.host?.lowercase() ?: return null
            }
            val slash = h.indexOf('/')
            if (slash >= 0) h = h.substring(0, slash)
            val colon = h.indexOf(':')
            if (colon >= 0) h = h.substring(0, colon)
            h = h.removePrefix("www.").trimEnd('.')
            return h.ifEmpty { null }
        }

        fun safeExtractHost(url: String): String? {
            return normalizeHost(safeParseUri(url)?.host)
        }

        private fun safeParseUri(url: String): URI? {
            return try {
                URI(url)
            } catch (_: Exception) {
                null
            }
        }
    }
}
