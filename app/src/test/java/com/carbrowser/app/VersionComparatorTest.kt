package com.carbrowser.app.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionComparatorTest {

    @Test
    fun detectsNewerSemanticVersions() {
        assertTrue(VersionComparator.isNewer("1.0.1", "1.0.0"))
        assertTrue(VersionComparator.isNewer("v1.1.0", "1.0.0"))
        assertTrue(VersionComparator.isNewer("1.10.0", "1.2.0"))
        assertTrue(VersionComparator.isNewer("2.0", "1.9.9"))
        assertTrue(VersionComparator.isNewer("1.1.0", "1.1.0-beta.1"))
    }

    @Test
    fun rejectsSameOrOlderVersions() {
        assertFalse(VersionComparator.isNewer("1.0.0", "1.0.0"))
        assertFalse(VersionComparator.isNewer("v1.0.0", "1.0.0"))
        assertFalse(VersionComparator.isNewer("0.9.9", "1.0.0"))
        assertFalse(VersionComparator.isNewer("1.0.0", "1.1.0"))
        assertFalse(VersionComparator.isNewer("1.1.0-beta.1", "1.1.0"))
    }

    @Test
    fun acceptsOnlyTrustedHttpsReleaseUrls() {
        assertTrue(
            VersionComparator.isTrustedReleaseUrl(
                "https://github.com/sandeep2410/CarBrowser/releases/download/v1.1.0/CarBrowser-1.1.0.apk"
            )
        )
        assertTrue(
            VersionComparator.isTrustedReleaseUrl(
                "https://github.com/sandeep2410/CarBrowser/releases/tag/v1.1.0"
            )
        )
        assertFalse(VersionComparator.isTrustedReleaseUrl("http://github.com/sandeep2410/CarBrowser/releases/tag/v1.1.0"))
        assertFalse(VersionComparator.isTrustedReleaseUrl("https://evil.example.com/CarBrowser.apk"))
        assertFalse(VersionComparator.isTrustedReleaseUrl("https://github.com/other/repo/releases/download/v1/a.apk"))
        assertFalse(VersionComparator.isTrustedReleaseUrl(null))
    }
}
