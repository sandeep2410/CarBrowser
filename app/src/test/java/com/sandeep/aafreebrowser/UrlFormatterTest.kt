package com.sandeep.aafreebrowser.data

import com.sandeep.aafreebrowser.model.SearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlFormatterTest {

    @Test
    fun normalizesDomainsLocalhostAndHttpUrls() {
        assertEquals("https://example.com", UrlFormatter.toNavigableUrl("example.com"))
        assertEquals("https://news.ycombinator.com/newest", UrlFormatter.toNavigableUrl("news.ycombinator.com/newest"))
        assertEquals("http://localhost:8080", UrlFormatter.toNavigableUrl("localhost:8080"))
        assertEquals("http://192.168.1.10/status", UrlFormatter.toNavigableUrl("192.168.1.10/status"))
        assertEquals("https://duckduckgo.com", UrlFormatter.toNavigableUrl("https://duckduckgo.com"))
    }

    @Test
    fun treatsQueriesAndUnsafeSchemesAsSearches() {
        assertEquals(
            "https://duckduckgo.com/?q=android+auto+news",
            UrlFormatter.toNavigableUrl("android auto news", SearchEngine.DUCKDUCKGO)
        )
        assertTrue(
            UrlFormatter.toNavigableUrl("javascript:alert(1)").startsWith(SearchEngine.DUCKDUCKGO.queryPrefix)
        )
        assertTrue(
            UrlFormatter.toNavigableUrl("file:///etc/passwd").startsWith(SearchEngine.DUCKDUCKGO.queryPrefix)
        )
    }

    @Test
    fun displaysCleanHostAndExtractsSharedUrls() {
        assertEquals("youtube.com", UrlFormatter.displayHost("https://www.youtube.com/watch?v=1"))
        assertEquals("New Tab", UrlFormatter.displayHost(""))
        assertEquals("https://example.com/post", UrlFormatter.extractFirstUrl("Check this out: https://example.com/post."))
        assertNull(UrlFormatter.extractFirstUrl("no link here"))
        assertTrue(UrlFormatter.isHttps("https://example.com"))
        assertFalse(UrlFormatter.isHttps("http://example.com"))
    }
}
