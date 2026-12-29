package com.carbrowser.app.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveContrastTest {

    @Test
    fun selectsWhiteTextOnAmoledBlackAndDarkSurfaces() {
        assertEquals(AdaptiveContrast.PURE_WHITE_ARGB, AdaptiveContrast.onColorArgb(0xFF000000L))
        assertEquals(AdaptiveContrast.PURE_WHITE_ARGB, AdaptiveContrast.onColorArgb(0xFF0D1117L))
        assertEquals(AdaptiveContrast.PURE_WHITE_ARGB, AdaptiveContrast.onColorArgb(0xFF1E3A8AL))
        assertTrue(AdaptiveContrast.isDark(0xFF000000L))
        assertTrue(AdaptiveContrast.contrastRatio(0xFFFFFFFFL, 0xFF000000L) > 20.9)
    }

    @Test
    fun selectsDarkInkOnBrightAndLightSurfaces() {
        assertEquals(AdaptiveContrast.DEEP_INK_ARGB, AdaptiveContrast.onColorArgb(0xFFFFFFFFL))
        assertEquals(AdaptiveContrast.DEEP_INK_ARGB, AdaptiveContrast.onColorArgb(0xFFFDE047L)) // Bright yellow
        assertEquals(AdaptiveContrast.DEEP_INK_ARGB, AdaptiveContrast.onColorArgb(0xFF34D399L)) // Bright emerald
        assertEquals(AdaptiveContrast.DEEP_INK_ARGB, AdaptiveContrast.onColorArgb(0xFFF8FAACL))
        assertFalse(AdaptiveContrast.isDark(0xFFFFFFFFL))
    }

    @Test
    fun choosesMutedColorWithReadableContrast() {
        assertEquals(AdaptiveContrast.MUTED_LIGHT_ARGB, AdaptiveContrast.mutedOnColorArgb(0xFF000000L))
        assertEquals(AdaptiveContrast.MUTED_DARK_ARGB, AdaptiveContrast.mutedOnColorArgb(0xFFFFFFFFL))
        assertTrue(AdaptiveContrast.contrastRatio(AdaptiveContrast.MUTED_LIGHT_ARGB, 0xFF000000L) >= 7.0)
        assertTrue(AdaptiveContrast.contrastRatio(AdaptiveContrast.MUTED_DARK_ARGB, 0xFFFFFFFFL) >= 7.0)
    }

    @Test
    fun compositesSemiTransparentAccentsCorrectly() {
        val blended = AdaptiveContrast.compositeOver(0xFFFFFFFFL, 0xFF000000L, 0.5f)
        val lum = AdaptiveContrast.relativeLuminance(blended)
        assertTrue(lum in 0.15..0.30)
    }
}
