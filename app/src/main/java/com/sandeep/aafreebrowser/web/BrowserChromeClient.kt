package com.sandeep.aafreebrowser.web

import android.os.Message
import android.view.View
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebView
import com.sandeep.aafreebrowser.data.BrowserPreferences

/**
 * WebChromeClient supporting progress updates, page titles, HTML5 fullscreen video overlays,
 * Widevine protected media ID permissions, and popup window suppression.
 */
class BrowserChromeClient(
    private val preferences: BrowserPreferences,
    private val onProgressChangedCallback: (Int) -> Unit,
    private val onTitleChangedCallback: (String) -> Unit,
    private val onEnterFullscreen: (View, CustomViewCallback) -> Unit,
    private val onExitFullscreen: () -> Unit,
    private val onNewTabRequested: (String) -> Unit
) : WebChromeClient() {

    override fun onProgressChanged(view: WebView?, newProgress: Int) {
        onProgressChangedCallback(newProgress.coerceIn(0, 100))
    }

    override fun onReceivedTitle(view: WebView?, title: String?) {
        if (!title.isNullOrBlank()) {
            onTitleChangedCallback(title)
        }
    }

    override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
        if (view != null && callback != null) {
            onEnterFullscreen(view, callback)
        } else {
            super.onShowCustomView(view, callback)
        }
    }

    override fun onHideCustomView() {
        onExitFullscreen()
        super.onHideCustomView()
    }

    override fun onPermissionRequest(request: PermissionRequest?) {
        if (request == null) return
        val grantable = request.resources.filter {
            it == PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID
        }.toTypedArray()

        if (grantable.isNotEmpty()) {
            request.grant(grantable)
        } else {
            request.deny()
        }
    }

    override fun onCreateWindow(
        view: WebView?,
        isDialog: Boolean,
        isUserGesture: Boolean,
        resultMsg: Message?
    ): Boolean {
        if (preferences.blockPopups && !isUserGesture) {
            return false
        }
        val parent = view ?: return false
        val hitTest = parent.hitTestResult
        val targetUrl = hitTest.extra
        if (!targetUrl.isNullOrBlank() && (targetUrl.startsWith("http://") || targetUrl.startsWith("https://"))) {
            onNewTabRequested(targetUrl)
        }
        return false
    }
}
