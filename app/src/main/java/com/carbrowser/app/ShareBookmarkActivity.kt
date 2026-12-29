package com.carbrowser.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.carbrowser.app.data.UrlFormatter
import java.util.concurrent.Executors

/**
 * Allows sharing any web link from the phone straight into Car Browser's encrypted bookmarks.
 * Enforces strict payload bounds and runs encryption off the main thread.
 */
class ShareBookmarkActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sharedText = if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getStringExtra(Intent.EXTRA_TEXT)?.take(MAX_SHARED_TEXT_CHARS)
        } else {
            null
        }
        val subject = intent?.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty().take(MAX_TITLE_CHARS)
        val rawUrl = UrlFormatter.extractFirstUrl(sharedText)?.take(MAX_URL_CHARS)
        val url = rawUrl?.let { u ->
            if (u.startsWith("http://", ignoreCase = true)) {
                "https://" + u.substring(7)
            } else {
                u
            }
        }

        if (url != null && UrlFormatter.isHttps(url)) {
            val app = application as CarBrowserApp
            val appCtx = applicationContext
            val exec = Executors.newSingleThreadExecutor()
            try {
                val future = exec.submit<Boolean> {
                    app.bookmarks.addBookmark(title = subject, url = url, pinned = false).first
                }
                val added = runCatching { future.get() }.getOrElse {
                    Toast.makeText(appCtx, "Failed to save bookmark", Toast.LENGTH_SHORT).show()
                    finish()
                    return
                }
                val msgRes = if (added) R.string.bookmark_saved else R.string.bookmark_already_exists
                Toast.makeText(appCtx, msgRes, Toast.LENGTH_SHORT).show()
            } finally {
                exec.shutdown()
            }
        } else {
            Toast.makeText(this, R.string.bookmark_no_url, Toast.LENGTH_SHORT).show()
        }
        finish()
    }

    companion object {
        private const val MAX_SHARED_TEXT_CHARS = 4096
        private const val MAX_URL_CHARS = 2048
        private const val MAX_TITLE_CHARS = 200
    }
}
