package com.carbrowser.app.update

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val version: String,
    val tagName: String,
    val releaseNotes: String,
    val releasePageUrl: String,
    val apkDownloadUrl: String?,
    val isForceUpdate: Boolean = false
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: ReleaseInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

/**
 * Lightweight, dependency-free HTTPS update checker using GitHub's public Releases API.
 * - Disables automatic redirects and validates every redirect hop stays HTTPS + allowlisted host
 * - Supports optional "min-version: X.Y.Z" marker in release notes to flag security force-updates
 * - Strictly validates release & APK URLs belong to sandeep2410/CarBrowser
 */
object UpdateChecker {

    const val REPO_SLUG = "sandeep2410/CarBrowser"
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/$REPO_SLUG/releases/latest"
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 8_000
    private const val MAX_REDIRECTS = 5
    const val AUTO_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L // 24 hours

    private val ALLOWED_API_HOSTS = setOf("api.github.com", "github.com")
    private val MIN_VERSION_REGEX = Regex("min-version\\s*:\\s*v?([0-9]+(?:\\.[0-9]+)*)", RegexOption.IGNORE_CASE)

    fun checkLatestRelease(currentVersion: String): UpdateCheckResult {
        return try {
            val (status, body) = fetchWithSafeRedirects(LATEST_RELEASE_API, currentVersion)
            if (status == HttpURLConnection.HTTP_NOT_FOUND) {
                return UpdateCheckResult.UpToDate(currentVersion)
            }
            if (status !in 200..299 || body == null) {
                return UpdateCheckResult.Error("GitHub returned HTTP $status")
            }

            val json = JSONObject(body)
            if (json.optBoolean("draft", false) || json.optBoolean("prerelease", false)) {
                return UpdateCheckResult.UpToDate(currentVersion)
            }

            val tagName = json.optString("tag_name").trim()
            if (tagName.isEmpty()) {
                return UpdateCheckResult.Error("Invalid release metadata")
            }

            val normalizedRemote = tagName.removePrefix("v").removePrefix("V")
            if (!VersionComparator.isNewer(normalizedRemote, currentVersion)) {
                return UpdateCheckResult.UpToDate(currentVersion)
            }

            val htmlUrl = json.optString("html_url").takeIf {
                VersionComparator.isTrustedReleaseUrl(it, REPO_SLUG)
            } ?: "https://github.com/$REPO_SLUG/releases/tag/$tagName"

            val apkUrl = findTrustedApkAssetUrl(json)
            val rawNotes = json.optString("body").trim()
            val minSupported = MIN_VERSION_REGEX.find(rawNotes)?.groupValues?.getOrNull(1)
            val forceUpdate = minSupported != null && VersionComparator.isNewer(minSupported, currentVersion)

            UpdateCheckResult.UpdateAvailable(
                ReleaseInfo(
                    version = normalizedRemote,
                    tagName = tagName,
                    releaseNotes = rawNotes.take(600),
                    releasePageUrl = htmlUrl,
                    apkDownloadUrl = apkUrl,
                    isForceUpdate = forceUpdate
                )
            )
        } catch (_: Exception) {
            UpdateCheckResult.Error("Could not reach GitHub. Check your internet connection.")
        }
    }

    private fun fetchWithSafeRedirects(initialUrl: String, currentVersion: String): Pair<Int, String?> {
        var currentUrl = initialUrl
        for (hop in 0..MAX_REDIRECTS) {
            val url = URL(currentUrl)
            if (!url.protocol.equals("https", ignoreCase = true) ||
                url.host.lowercase() !in ALLOWED_API_HOSTS
            ) {
                throw SecurityException("Refused untrusted update redirect host: ${url.host}")
            }

            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = false
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "CarBrowser/$currentVersion")
            }
            try {
                val status = connection.responseCode
                if (status in listOf(301, 302, 303, 307, 308)) {
                    val location = connection.getHeaderField("Location") ?: return status to null
                    currentUrl = URL(url, location).toString()
                    continue
                }
                val body = if (status in 200..299) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                } else {
                    null
                }
                return status to body
            } finally {
                connection.disconnect()
            }
        }
        throw SecurityException("Too many redirects during update check")
    }

    private fun findTrustedApkAssetUrl(json: JSONObject): String? {
        val assets = json.optJSONArray("assets") ?: return null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name")
            val downloadUrl = asset.optString("browser_download_url")
            if (name.endsWith(".apk", ignoreCase = true) &&
                VersionComparator.isTrustedReleaseUrl(downloadUrl, REPO_SLUG)
            ) {
                return downloadUrl
            }
        }
        return null
    }
}
