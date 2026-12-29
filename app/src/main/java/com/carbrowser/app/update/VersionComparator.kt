package com.carbrowser.app.update

/**
 * Pure-Kotlin semantic version parser & comparator (handles optional "v" prefix and suffixes).
 * Unit-testable on the JVM without Android dependencies.
 */
object VersionComparator {

    data class ParsedVersion(
        val numbers: List<Int>,
        val isPrerelease: Boolean
    )

    fun parse(raw: String): ParsedVersion {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
        val dashIndex = cleaned.indexOf('-')
        val numericPart = if (dashIndex >= 0) cleaned.substring(0, dashIndex) else cleaned
        val isPrerelease = dashIndex >= 0
        val parts = numericPart
            .split('.')
            .map { segment -> segment.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
            .ifEmpty { listOf(0) }
        return ParsedVersion(numbers = parts, isPrerelease = isPrerelease)
    }

    /** Returns true if [remoteVersion] is strictly newer than [currentVersion]. */
    fun isNewer(remoteVersion: String, currentVersion: String): Boolean {
        val remote = parse(remoteVersion)
        val current = parse(currentVersion)
        val maxLen = maxOf(remote.numbers.size, current.numbers.size)
        for (i in 0 until maxLen) {
            val r = remote.numbers.getOrElse(i) { 0 }
            val c = current.numbers.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        // Same numeric parts: stable release is newer than a prerelease
        return current.isPrerelease && !remote.isPrerelease
    }

    /** Ensures release download links strictly point to this repository's official HTTPS release path. */
    fun isTrustedReleaseUrl(url: String?, repoSlug: String = "sandeep2410/CarBrowser"): Boolean {
        if (url.isNullOrBlank()) return false
        val normalized = url.trim()
        return normalized.startsWith("https://github.com/$repoSlug/releases/", ignoreCase = true)
    }
}
