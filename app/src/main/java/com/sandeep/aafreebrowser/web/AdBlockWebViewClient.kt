package com.sandeep.aafreebrowser.web

import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.sandeep.aafreebrowser.adblock.AdBlockEngine
import com.sandeep.aafreebrowser.data.BrowserPreferences
import java.io.ByteArrayInputStream

/**
 * WebViewClient that:
 * - Intercepts ad/tracker sub-resource requests via [AdBlockEngine]
 * - Strips marketing/tracking query parameters on top-level navigations
 * - Injects cosmetic CSS hiding, popup guard, and optional video ad-skipping
 * - Safely refuses invalid SSL certificates
 * - Surfaces clean dark-mode error pages for failed main-frame loads
 */
class AdBlockWebViewClient(
    private val adBlockEngine: AdBlockEngine,
    private val preferences: BrowserPreferences,
    private val onPageStartedCallback: (url: String) -> Unit,
    private val onPageFinishedCallback: (url: String, title: String?) -> Unit,
    private val onAdBlocked: () -> Unit,
    private val onRenderProcessGoneCallback: () -> Unit
) : WebViewClient() {

    private val emptyBlockedBytes = ByteArray(0)
    @Volatile
    var currentPageUrl: String? = null

    override fun shouldInterceptRequest(
        view: WebView,
        request: WebResourceRequest
    ): WebResourceResponse? {
        val reqUrl = request.url?.toString() ?: return null
        val blocked = adBlockEngine.shouldBlock(
            requestUrl = reqUrl,
            pageUrl = currentPageUrl,
            isMainFrame = request.isForMainFrame
        )
        if (blocked) {
            onAdBlocked()
            return WebResourceResponse(
                "text/plain",
                "UTF-8",
                204,
                "No Content",
                mapOf("Cache-Control" to "no-store"),
                ByteArrayInputStream(emptyBlockedBytes)
            )
        }
        return super.shouldInterceptRequest(view, request)
    }

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        val uri = request.url ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false

        // Keep browser isolated: block unknown external schemes (like intent:, geo:, tel:) from hijacking navigation
        if (scheme !in ALLOWED_SCHEMES) {
            return true
        }

        if (request.isForMainFrame && (scheme == "http" || scheme == "https")) {
            val rawUrl = uri.toString()
            val cleaned = adBlockEngine.cleanNavigationUrl(rawUrl)
            if (cleaned != rawUrl) {
                currentPageUrl = cleaned
                view.loadUrl(cleaned)
                return true
            }
            currentPageUrl = rawUrl
        }
        return false
    }

    override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
        super.onPageStarted(view, url, favicon)
        if (!url.isNullOrBlank()) {
            currentPageUrl = url
            adBlockEngine.onNewPageStarted()
            onPageStartedCallback(url)
        }
    }

    override fun onPageFinished(view: WebView, url: String?) {
        super.onPageFinished(view, url)
        val currentUrl = url ?: return
        currentPageUrl = currentUrl
        val isWebPage = currentUrl.startsWith("http://") || currentUrl.startsWith("https://")
        if (isWebPage) {
            val pageHost = AdBlockEngine.safeExtractHost(currentUrl)
            val protectionActive = adBlockEngine.isEnabled && !adBlockEngine.isAllowlisted(pageHost)

            if (protectionActive) {
                view.evaluateJavascript(WebScripts.COSMETIC_AD_BLOCK_JS, null)
                if (preferences.blockPopups) {
                    view.evaluateJavascript(WebScripts.POPUP_GUARD_JS, null)
                }
                if (preferences.videoAdSkipEnabled) {
                    view.evaluateJavascript(WebScripts.VIDEO_AD_SKIP_JS, null)
                }
            }
            if (preferences.drmL3Enabled) {
                view.evaluateJavascript(WebScripts.DRM_L3_ENFORCER_JS, null)
            }
        }

        onPageFinishedCallback(currentUrl, view.title)
    }

    override fun onReceivedError(
        view: WebView,
        request: WebResourceRequest,
        error: WebResourceError
    ) {
        super.onReceivedError(view, request, error)
        if (!request.isForMainFrame) return
        val failedUrl = request.url?.toString().orEmpty()
        if (failedUrl.startsWith("file:///android_asset/")) return

        val message = error.description?.toString().orEmpty()
        val code = error.errorCode
        val errorPage = "file:///android_asset/error.html" +
            "?failedUrl=${Uri.encode(failedUrl)}" +
            "&code=$code" +
            "&message=${Uri.encode(message)}"
        view.loadUrl(errorPage)
    }

    override fun onReceivedSslError(
        view: WebView,
        handler: SslErrorHandler,
        error: SslError
    ) {
        // Security-first: never silently bypass invalid TLS certificates
        handler.cancel()
    }

    override fun onRenderProcessGone(
        view: WebView,
        detail: RenderProcessGoneDetail
    ): Boolean {
        onRenderProcessGoneCallback()
        return true
    }

    companion object {
        private val ALLOWED_SCHEMES = setOf("http", "https", "about", "file", "data", "blob")
    }
}
