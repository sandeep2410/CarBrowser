package com.sandeep.aafreebrowser

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.sandeep.aafreebrowser.data.UrlFormatter

/**
 * Allows sharing any web link from the phone straight into AA Free Browser's bookmarks.
 */
class ShareBookmarkActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sharedText = if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getStringExtra(Intent.EXTRA_TEXT)
        } else {
            null
        }
        val subject = intent?.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty()
        val url = UrlFormatter.extractFirstUrl(sharedText)

        if (url != null) {
            val app = application as AAFreeBrowserApp
            val (added, _) = app.bookmarks.addBookmark(title = subject, url = url, pinned = false)
            val msgRes = if (added) R.string.bookmark_saved else R.string.bookmark_already_exists
            Toast.makeText(this, msgRes, Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, R.string.bookmark_no_url, Toast.LENGTH_SHORT).show()
        }
        finish()
    }
}
