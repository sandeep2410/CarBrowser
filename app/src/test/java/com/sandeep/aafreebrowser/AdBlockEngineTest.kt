package com.sandeep.aafreebrowser.adblock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdBlockEngineTest {

    @Test
    fun blocksExactAndSubdomainAdHosts() {
        val engine = AdBlockEngine(
            initialBlockedHosts = listOf("doubleclick.net", "||googlesyndication.com^", "0.0.0.0 taboola.com")
        )

        assertTrue(engine.shouldBlock("https://doubleclick.net/ad.js", "https://example.com", false))
        assertTrue(engine.shouldBlock("https://pubads.g.doubleclick.net/gampad/ads", "https://example.com", false))
        assertTrue(engine.shouldBlock("https://www.doubleclick.net/pixel", "https://example.com", false))
        assertTrue(engine.shouldBlock("https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js", "https://news.com", false))
        assertTrue(engine.shouldBlock("https://cdn.taboola.com/libtrc/loader.js", "https://news.com", false))
        assertFalse(engine.shouldBlock("https://notdoubleclick.net/script.js", "https://example.com", false))
        assertFalse(engine.shouldBlock("https://example.com/app.js", "https://example.com", false))
    }

    @Test
    fun neverBlocksMainFrameNavigations() {
        val engine = AdBlockEngine(initialBlockedHosts = listOf("doubleclick.net"))
        assertFalse(engine.shouldBlock("https://doubleclick.net/info", "https://doubleclick.net/info", true))
    }

    @Test
    fun respectsPerSiteAllowlistIncludingSubdomains() {
        val engine = AdBlockEngine(
            initialBlockedHosts = listOf("doubleclick.net"),
            initialAllowlist = listOf("www.example.com")
        )

        assertFalse(engine.shouldBlock("https://pubads.g.doubleclick.net/ad", "https://example.com/article", false))
        assertFalse(engine.shouldBlock("https://pubads.g.doubleclick.net/ad", "https://sub.example.com/article", false))
        assertTrue(engine.shouldBlock("https://pubads.g.doubleclick.net/ad", "https://other.com/article", false))

        assertTrue(engine.snapshot().isHostAllowlisted("https://www.example.com/page"))
        assertTrue(engine.snapshot().isHostAllowlisted("sub.example.com"))
        assertFalse(engine.snapshot().isHostAllowlisted("other.com"))
    }

    @Test
    fun toggleAllowlistRemovesParentDomainMatch() {
        val engine = AdBlockEngine(
            initialBlockedHosts = listOf("doubleclick.net"),
            initialAllowlist = listOf("example.com")
        )
        assertTrue(engine.isAllowlisted("sub.example.com"))
        val nowAllowlisted = engine.toggleAllowlistForUrl("https://sub.example.com/page")
        assertFalse(nowAllowlisted)
        assertFalse(engine.isAllowlisted("sub.example.com"))
        assertTrue(engine.shouldBlock("https://doubleclick.net/ad.js", "https://sub.example.com/page", false))
    }

    @Test
    fun blocksPathPatternsAndStrictModeOnlyWhenThirdParty() {
        val engine = AdBlockEngine()
        assertTrue(engine.shouldBlock("https://cdn.site.org/pagead/show.js", "https://news.com", false))
        assertTrue(engine.shouldBlock("https://video.site.org/vast.xml?id=1", "https://news.com", false))

        engine.strictMode = false
        assertFalse(engine.shouldBlock("https://tracker.thirdparty.net/pixel.gif", "https://example.com", false))

        engine.strictMode = true
        assertTrue(engine.shouldBlock("https://tracker.thirdparty.net/pixel.gif", "https://example.com", false))
        // Same-origin (including www prefix mismatch) should NOT be caught by strict generic heuristic
        assertFalse(engine.shouldBlock("https://www.example.com/pixel.gif", "https://example.com", false))
    }

    @Test
    fun disablesBlockingWhenSwitchIsOff() {
        val engine = AdBlockEngine(initialBlockedHosts = listOf("doubleclick.net"), isEnabled = false)
        assertFalse(engine.shouldBlock("https://doubleclick.net/ad.js", "https://example.com", false))
        assertEquals(0L, engine.snapshot().totalBlocked)
    }

    @Test
    fun parsesAndTracksCustomRulesAndCounters() {
        val engine = AdBlockEngine()
        assertNull(engine.addCustomRule("# comment"))
        assertNull(engine.addCustomRule("   "))
        assertNull(engine.addCustomRule("localhost"))
        assertNotNull(engine.addCustomRule("||ads.custom.test^"))
        assertEquals(setOf("ads.custom.test"), engine.getCustomRules())

        assertTrue(engine.shouldBlock("https://ads.custom.test/banner.js", "https://example.com", false))
        assertEquals(1L, engine.snapshot().totalBlocked)
        assertEquals(1, engine.snapshot().currentPageBlocked)
        assertTrue(engine.snapshot().recentBlockedHosts.contains("ads.custom.test"))

        engine.onNewPageStarted()
        assertEquals(1L, engine.snapshot().totalBlocked)
        assertEquals(0, engine.snapshot().currentPageBlocked)

        assertTrue(engine.removeCustomRule("ads.custom.test"))
        assertFalse(engine.shouldBlock("https://ads.custom.test/banner.js", "https://example.com", false))
    }

    @Test
    fun parseDomainRuleSupportsMultipleFormats() {
        assertEquals("ads.example.com", AdBlockRules.parseDomainRule("ads.example.com"))
        assertEquals("ads.example.com", AdBlockRules.parseDomainRule("0.0.0.0 ads.example.com"))
        assertEquals("ads.example.com", AdBlockRules.parseDomainRule("127.0.0.1 ads.example.com"))
        assertEquals("ads.example.com", AdBlockRules.parseDomainRule("||ads.example.com^\$third-party"))
        assertEquals("ads.example.com", AdBlockRules.parseDomainRule("*.ads.example.com/path"))
        assertNull(AdBlockRules.parseDomainRule("! EasyList comment"))
        assertNull(AdBlockRules.parseDomainRule("invalid"))
    }
}
