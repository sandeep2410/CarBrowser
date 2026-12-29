package com.sandeep.aafreebrowser.web

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.sandeep.aafreebrowser.adblock.AdBlockEngine
import com.sandeep.aafreebrowser.data.BrowserPreferences

object WebViewFactory {

    private const val DESKTOP_USER_AGENT =
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    @SuppressLint("SetJavaScriptEnabled")
    fun createConfiguredWebView(
        context: Context,
        adBlockEngine: AdBlockEngine,
        preferences: BrowserPreferences,
        desktopMode: Boolean,
        onPageStarted: (String) -> Unit,
        onPageFinished: (String, String?) -> Unit,
        onProgressChanged: (Int) -> Unit,
        onTitleChanged: (String) -> Unit,
        onAdBlocked: () -> Unit,
        onEnterFullscreen: (android.view.View, android.webkit.WebChromeClient.CustomViewCallback) -> Unit,
        onExitFullscreen: () -> Unit,
        onNewTabRequested: (String) -> Unit,
        onRenderProcessGone: () -> Unit
    ): WebView {
        val webView = WebView(context)
        webView.setBackgroundColor(Color.BLACK)
        webView.isHorizontalScrollBarEnabled = false
        webView.isVerticalScrollBarEnabled = true
        WebView.setWebContentsDebuggingEnabled(false)

        val defaultUa = webView.settings.userAgentString
        webView.tag = defaultUa

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            javaScriptCanOpenWindowsAutomatically = !preferences.blockPopups
            setSupportMultipleWindows(true)
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            useWideViewPort = desktopMode
            loadWithOverviewMode = desktopMode
            cacheMode = WebSettings.LOAD_DEFAULT
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            textZoom = preferences.uiScalePercent
            safeBrowsingEnabled = true
            offscreenPreRaster = true
            userAgentString = if (desktopMode) DESKTOP_USER_AGENT else defaultUa
        }

        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(webView, !preferences.blockThirdPartyCookies)
        }

        if (preferences.drmL3Enabled && WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            runCatching {
                WebViewCompat.addDocumentStartJavaScript(webView, WebScripts.DRM_L3_ENFORCER_JS, setOf("*"))
            }
        }

        webView.webViewClient = AdBlockWebViewClient(
            adBlockEngine = adBlockEngine,
            preferences = preferences,
            onPageStartedCallback = onPageStarted,
            onPageFinishedCallback = onPageFinished,
            onAdBlocked = onAdBlocked,
            onRenderProcessGoneCallback = onRenderProcessGone
        )

        webView.webChromeClient = BrowserChromeClient(
            preferences = preferences,
            onProgressChangedCallback = onProgressChanged,
            onTitleChangedCallback = onTitleChanged,
            onEnterFullscreen = onEnterFullscreen,
            onExitFullscreen = onExitFullscreen,
            onNewTabRequested = onNewTabRequested
        )

        return webView
    }

    fun applyDesktopMode(webView: WebView, desktopMode: Boolean) {
        val defaultUa = (webView.tag as? String) ?: WebSettings.getDefaultUserAgent(webView.context)
        webView.settings.apply {
            userAgentString = if (desktopMode) DESKTOP_USER_AGENT else defaultUa
            useWideViewPort = desktopMode
            loadWithOverviewMode = desktopMode
        }
    }

    fun applyPreferences(webView: WebView, preferences: BrowserPreferences) {
        webView.settings.apply {
            textZoom = preferences.uiScalePercent
            javaScriptCanOpenWindowsAutomatically = !preferences.blockPopups
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, !preferences.blockThirdPartyCookies)
    }
}
