package com.sandeep.aafreebrowser.adblock

/**
 * Pure-Kotlin URL pattern rules, cosmetic selectors, and tracking query-parameter stripping.
 * Keeping this framework-free makes it fast and directly unit-testable on the JVM.
 */
object AdBlockRules {

    /** Substring patterns matched against lowercased URL paths/queries (excluding main-frame HTML). */
    val URL_PATH_PATTERNS: List<String> = listOf(
        "/pagead/",
        "/adserver/",
        "/adservice/",
        "/adsystem/",
        "/ads/ga-audiences",
        "/adsense/",
        "/advert/",
        "/adverts/",
        "/adbanner/",
        "/adframe",
        "/popunder",
        "/doubleclick/",
        "/vast.xml",
        "/vpaid",
        "/prebid",
        "/gpt/pubads",
        "/beacon/event",
        "/telemetry/",
        "/analytics.js",
        "/gtm.js",
        "/fbevents.js",
        "/adsbygoogle.js",
        "/api/stats/ads",
        "/youtubei/v1/player/ad_break",
        "/ptracking?",
        "/pagead/interaction",
        "/generate_204?ad",
        "show_ads.js",
        "banner_ad",
        "sponsor_ad"
    )

    /** Extra strict-mode patterns that block third-party social widgets and aggressive telemetry. */
    val STRICT_URL_PATTERNS: List<String> = listOf(
        "/pixel.gif",
        "/pixel.png",
        "/collect?v=",
        "/track?",
        "/tr?",
        "/events/v1/",
        "/log_event",
        "/pingback"
    )

    /** Common marketing/tracking query parameters stripped from top-level navigation URLs. */
    val TRACKING_QUERY_PARAMS: Set<String> = setOf(
        "utm_source",
        "utm_medium",
        "utm_campaign",
        "utm_term",
        "utm_content",
        "utm_id",
        "utm_name",
        "utm_reader",
        "utm_viz_id",
        "utm_pubreferrer",
        "gclid",
        "gclsrc",
        "dclid",
        "gbraid",
        "wbraid",
        "fbclid",
        "msclkid",
        "yclid",
        "twclid",
        "ttclid",
        "mc_cid",
        "mc_eid",
        "igshid",
        "igsh",
        "si",
        "mkt_tok",
        "_hsenc",
        "_hsmi",
        "hsctatracking",
        "vero_id",
        "oly_anon_id",
        "oly_enc_id",
        "s_kwcid",
        "ef_id",
        "ref_src",
        "ref_url",
        "rb_clickid",
        "wickedid",
        "spm"
    )

    /**
     * Strips known tracking parameters from an HTTP/HTTPS URL without mutating unrelated parameters
     * or fragment identifiers. Returns the original URL unchanged if nothing was removed or parsing fails.
     */
    fun stripTrackingParams(url: String): String {
        if (!url.contains('?')) return url
        val schemeEnd = url.indexOf("://")
        if (schemeEnd <= 0) return url
        val scheme = url.substring(0, schemeEnd).lowercase()
        if (scheme != "http" && scheme != "https") return url

        val fragmentIndex = url.indexOf('#')
        val withoutFragment = if (fragmentIndex >= 0) url.substring(0, fragmentIndex) else url
        val fragment = if (fragmentIndex >= 0) url.substring(fragmentIndex) else ""

        val queryIndex = withoutFragment.indexOf('?')
        if (queryIndex < 0) return url

        val base = withoutFragment.substring(0, queryIndex)
        val rawQuery = withoutFragment.substring(queryIndex + 1)
        if (rawQuery.isEmpty()) return base + fragment

        val pairs = rawQuery.split('&')
        var removedAny = false
        val kept = ArrayList<String>(pairs.size)
        for (pair in pairs) {
            if (pair.isEmpty()) continue
            val eqIndex = pair.indexOf('=')
            val key = (if (eqIndex >= 0) pair.substring(0, eqIndex) else pair).lowercase()
            if (key in TRACKING_QUERY_PARAMS) {
                removedAny = true
            } else {
                kept.add(pair)
            }
        }

        if (!removedAny) return url
        return if (kept.isEmpty()) {
            base + fragment
        } else {
            "$base?${kept.joinToString("&")}$fragment"
        }
    }

    /**
     * Normalizes a host/domain filter line (supports plain domains, hosts-file lines like
     * "0.0.0.0 ad.example.com", and simple EasyList domain syntax like "||ad.example.com^").
     * Returns null for comments, blanks, or invalid entries.
     */
    fun parseDomainRule(rawLine: String): String? {
        var line = rawLine.trim().lowercase()
        if (line.isEmpty() || line.startsWith("#") || line.startsWith("!")) return null

        // Hosts-file format: "0.0.0.0 example.com" or "127.0.0.1 example.com"
        if (line.startsWith("0.0.0.0 ") || line.startsWith("127.0.0.1 ")) {
            val parts = line.split(Regex("\\s+"))
            if (parts.size < 2) return null
            line = parts[1]
        }

        // Adblock / EasyList basic domain anchor syntax: "||example.com^"
        if (line.startsWith("||")) {
            line = line.removePrefix("||")
        }
        val caretIdx = line.indexOf('^')
        if (caretIdx >= 0) line = line.substring(0, caretIdx)
        val dollarIdx = line.indexOf('$')
        if (dollarIdx >= 0) line = line.substring(0, dollarIdx)
        val slashIdx = line.indexOf('/')
        if (slashIdx >= 0) line = line.substring(0, slashIdx)

        line = line.removePrefix("http://").removePrefix("https://").removePrefix("*.")
        line = line.trim().trimEnd('.')

        if (line.isEmpty() || line == "localhost" || !line.contains('.')) return null
        if (line.any { !(it in 'a'..'z' || it in '0'..'9' || it == '.' || it == '-') }) return null
        if (line.startsWith('.') || line.startsWith('-') || line.endsWith('-')) return null
        return line
    }
}
