package com.sandeep.aafreebrowser.adblock

import org.junit.Assert.assertEquals
import org.junit.Test

class TrackingParamStripperTest {

    @Test
    fun stripsMarketingParamsAndPreservesFunctionalParamsAndFragment() {
        val input = "https://example.com/article?id=42&utm_source=newsletter&utm_medium=email&fbclid=abc123&page=2#comments"
        val expected = "https://example.com/article?id=42&page=2#comments"
        assertEquals(expected, AdBlockRules.stripTrackingParams(input))
    }

    @Test
    fun removesQueryDelimiterWhenAllParamsWereTrackers() {
        val input = "https://example.com/video?gclid=999&utm_campaign=launch#top"
        assertEquals("https://example.com/video#top", AdBlockRules.stripTrackingParams(input))
    }

    @Test
    fun leavesCleanUrlsAndNonHttpSchemesUntouched() {
        val clean = "https://m.youtube.com/watch?v=dQw4w9WgXcQ&t=42"
        assertEquals(clean, AdBlockRules.stripTrackingParams(clean))

        val about = "about:blank?utm_source=test"
        assertEquals(about, AdBlockRules.stripTrackingParams(about))
    }
}
