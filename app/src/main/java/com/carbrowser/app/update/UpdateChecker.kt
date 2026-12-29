package com.carbrowser.app.update

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val version: String,
    val tagName: String,
    val releaseNotes: String,
    val releasePageUrl: String,
    val apkDownloadUrl: String?
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: ReleaseInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

/**
 * Lightweight, dependency-free HTTPS update checker using GitHub's public Releases API.
 * Strictly validates that returned release & APK URLs belong to sandeep2410/CarBrowser.
 */
object UpdateChecker {

    const val REPO_SLUG = "sandeep2410/CarBrowser"
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/$REPO_SLUG/releases/latest"
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 8_000
    const val AUTO_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L // 24 hours

    fun checkLatestRelease(currentVersion: String): UpdateCheckResult {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(LATEST_RELEASE_API)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "CarBrowser/$currentVersion")
            }

            val status = connection.responseCode
            if (status == HttpURLConnection.HTTP_NOT_FOUND) {
                return UpdateCheckResult.UpToDate(currentVersion)
            }
            if (status !in 200..299) {
                return UpdateCheckResult.Error("GitHub returned HTTP $status")
            }

            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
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
            val notes = json.optString("body").trim().take(600)

            UpdateCheckResult.UpdateAvailable(
                ReleaseInfo(
                    version = normalizedRemote,
                    tagName = tagName,
                    releaseNotes = notes,
                    releasePageUrl = htmlUrl,
                    apkDownloadUrl = apkUrl
                )
            )
        } catch (_: Exception) {
            UpdateCheckResult.Error("Could not reach GitHub. Check your internet connection.")
        } finally {
            connection?.disconnect()
        }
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
