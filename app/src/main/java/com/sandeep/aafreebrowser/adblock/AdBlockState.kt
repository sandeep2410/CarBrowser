package com.sandeep.aafreebrowser.adblock

/**
 * Snapshot of ad-blocker configuration and runtime counters exposed to the UI.
 */
data class AdBlockStats(
    val isEnabled: Boolean = true,
    val strictMode: Boolean = false,
    val stripTrackingParams: Boolean = true,
    val totalBlocked: Long = 0L,
    val currentPageBlocked: Int = 0,
    val hostRuleCount: Int = 0,
    val customRuleCount: Int = 0,
    val allowlistedDomains: Set<String> = emptySet(),
    val recentBlockedHosts: List<String> = emptyList()
) {
    fun isHostAllowlisted(host: String?): Boolean {
        val normalized = AdBlockEngine.normalizeHost(host) ?: return false
        var candidate = normalized
        while (candidate.isNotEmpty()) {
            if (candidate in allowlistedDomains) return true
            val dot = candidate.indexOf('.')
            if (dot == -1) break
            candidate = candidate.substring(dot + 1)
        }
        return false
    }
}
