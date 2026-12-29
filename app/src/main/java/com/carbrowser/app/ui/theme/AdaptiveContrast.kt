package com.carbrowser.app.ui.theme

import kotlin.math.pow

/**
 * Pure-Kotlin WCAG 2.1 luminance & contrast engine.
 * Automatically chooses crisp white (#FFFFFF) or deep ink (#050507) foreground text
 * for any background ARGB color so typography stays legible across every surface & theme.
 */
object AdaptiveContrast {

    const val PURE_WHITE_ARGB: Long = 0xFFFFFFFFL
    const val DEEP_INK_ARGB: Long = 0xFF050507L
    const val MUTED_LIGHT_ARGB: Long = 0xFFB8C0CCL
    const val MUTED_DARK_ARGB: Long = 0xFF374151L

    /** Computes WCAG 2.1 relative luminance in [0.0, 1.0] for an ARGB color. */
    fun relativeLuminance(argb: Long): Double {
        val r = linearize(((argb shr 16) and 0xFFL) / 255.0)
        val g = linearize(((argb shr 8) and 0xFFL) / 255.0)
        val b = linearize((argb and 0xFFL) / 255.0)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    /** Computes WCAG 2.1 contrast ratio in [1.0, 21.0] between two ARGB colors. */
    fun contrastRatio(foregroundArgb: Long, backgroundArgb: Long): Double {
        val l1 = relativeLuminance(foregroundArgb)
        val l2 = relativeLuminance(backgroundArgb)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    /**
     * Picks pure white (#FFFFFF) or deep obsidian ink (#050507) depending on which yields
     * higher WCAG contrast against [backgroundArgb].
     */
    fun onColorArgb(backgroundArgb: Long): Long {
        val whiteContrast = contrastRatio(PURE_WHITE_ARGB, backgroundArgb)
        val inkContrast = contrastRatio(DEEP_INK_ARGB, backgroundArgb)
        return if (whiteContrast >= inkContrast) PURE_WHITE_ARGB else DEEP_INK_ARGB
    }

    /** Picks a readable secondary/muted label color suited to [backgroundArgb]. */
    fun mutedOnColorArgb(backgroundArgb: Long): Long {
        return if (onColorArgb(backgroundArgb) == PURE_WHITE_ARGB) {
            MUTED_LIGHT_ARGB
        } else {
            MUTED_DARK_ARGB
        }
    }

    /** True when the given background color is visually dark and prefers light text. */
    fun isDark(backgroundArgb: Long): Boolean {
        return onColorArgb(backgroundArgb) == PURE_WHITE_ARGB
    }

    /** Blends [foregroundArgb] over [backgroundArgb] using [alpha] in [0f, 1f]. */
    fun compositeOver(foregroundArgb: Long, backgroundArgb: Long, alpha: Float): Long {
        val a = alpha.coerceIn(0f, 1f)
        val fr = (foregroundArgb shr 16) and 0xFFL
        val fg = (foregroundArgb shr 8) and 0xFFL
        val fb = foregroundArgb and 0xFFL

        val br = (backgroundArgb shr 16) and 0xFFL
        val bg = (backgroundArgb shr 8) and 0xFFL
        val bb = backgroundArgb and 0xFFL

        val r = (fr * a + br * (1f - a)).toLong().coerceIn(0L, 255L)
        val g = (fg * a + bg * (1f - a)).toLong().coerceIn(0L, 255L)
        val b = (fb * a + bb * (1f - a)).toLong().coerceIn(0L, 255L)
        return (0xFFL shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun linearize(channel: Double): Double {
        return if (channel <= 0.04045) {
            channel / 12.92
        } else {
            ((channel + 0.055) / 1.055).pow(2.4)
        }
    }
}
