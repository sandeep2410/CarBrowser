package com.carbrowser.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight inline 24dp vector icons replacing the ~35 MB material-icons-extended dependency.
 */
object AppIcons {

    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
    }

    private fun ImageVector.Builder.fill(d: String, evenOdd: Boolean = false) {
        val fillType = if (evenOdd) PathFillType.EvenOdd else PathFillType.NonZero
        path(
            fill = SolidColor(Color.Black),
            pathFillType = fillType
        ) {
            parsePathString(d)
        }
    }

    private fun ImageVector.Builder.stroke(d: String, width: Float = 2f) {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            parsePathString(d)
        }
    }

    // Simple SVG path parser for standard M, L, H, V, C, Q, Z commands (absolute + relative)
    private fun androidx.compose.ui.graphics.vector.PathBuilder.parsePathString(pathData: String) {
        val tokens = Regex("[MmLlHhVvCcQqZz]|-?\\d*\\.?\\d+").findAll(pathData).map { it.value }.toList()
        var i = 0
        var cmd = ' '
        var curX = 0f
        var curY = 0f
        while (i < tokens.size) {
            val t = tokens[i]
            if (t.length == 1 && t[0].isLetter()) {
                cmd = t[0]
                i++
                if (cmd == 'Z' || cmd == 'z') {
                    close()
                    continue
                }
            }
            when (cmd) {
                'M' -> {
                    val x = tokens[i++].toFloat(); val y = tokens[i++].toFloat()
                    moveTo(x, y); curX = x; curY = y; cmd = 'L'
                }
                'm' -> {
                    val x = curX + tokens[i++].toFloat(); val y = curY + tokens[i++].toFloat()
                    moveTo(x, y); curX = x; curY = y; cmd = 'l'
                }
                'L' -> {
                    val x = tokens[i++].toFloat(); val y = tokens[i++].toFloat()
                    lineTo(x, y); curX = x; curY = y
                }
                'l' -> {
                    val x = curX + tokens[i++].toFloat(); val y = curY + tokens[i++].toFloat()
                    lineTo(x, y); curX = x; curY = y
                }
                'H' -> { val x = tokens[i++].toFloat(); horizontalLineTo(x); curX = x }
                'h' -> { val x = curX + tokens[i++].toFloat(); horizontalLineTo(x); curX = x }
                'V' -> { val y = tokens[i++].toFloat(); verticalLineTo(y); curY = y }
                'v' -> { val y = curY + tokens[i++].toFloat(); verticalLineTo(y); curY = y }
                'C' -> {
                    val x1 = tokens[i++].toFloat(); val y1 = tokens[i++].toFloat()
                    val x2 = tokens[i++].toFloat(); val y2 = tokens[i++].toFloat()
                    val x = tokens[i++].toFloat(); val y = tokens[i++].toFloat()
                    curveTo(x1, y1, x2, y2, x, y); curX = x; curY = y
                }
                'c' -> {
                    val x1 = curX + tokens[i++].toFloat(); val y1 = curY + tokens[i++].toFloat()
                    val x2 = curX + tokens[i++].toFloat(); val y2 = curY + tokens[i++].toFloat()
                    val x = curX + tokens[i++].toFloat(); val y = curY + tokens[i++].toFloat()
                    curveTo(x1, y1, x2, y2, x, y); curX = x; curY = y
                }
                'Q' -> {
                    val x1 = tokens[i++].toFloat(); val y1 = tokens[i++].toFloat()
                    val x = tokens[i++].toFloat(); val y = tokens[i++].toFloat()
                    quadTo(x1, y1, x, y); curX = x; curY = y
                }
                'q' -> {
                    val x1 = curX + tokens[i++].toFloat(); val y1 = curY + tokens[i++].toFloat()
                    val x = curX + tokens[i++].toFloat(); val y = curY + tokens[i++].toFloat()
                    quadTo(x1, y1, x, y); curX = x; curY = y
                }
                else -> i++
            }
        }
    }

    val Shield: ImageVector by lazy {
        icon("Shield") {
            fill("M12 2L4 5v6.09c0 5.05 3.41 9.76 8 10.91 4.59-1.15 8-5.86 8-10.91V5l-8-3z")
        }
    }

    val Search: ImageVector by lazy {
        icon("Search") {
            stroke("M11 4C7.13 4 4 7.13 4 11C4 14.87 7.13 18 11 18C14.87 18 18 14.87 18 11C18 7.13 14.87 4 11 4Z M20 20L16.35 16.35", 2.2f)
        }
    }

    val Menu: ImageVector by lazy {
        icon("Menu") {
            stroke("M4 7H20 M4 12H20 M4 17H20", 2.2f)
        }
    }

    val Close: ImageVector by lazy {
        icon("Close") {
            stroke("M6 6L18 18 M18 6L6 18", 2.2f)
        }
    }

    val Add: ImageVector by lazy {
        icon("Add") {
            stroke("M12 5V19 M5 12H19", 2.2f)
        }
    }

    val ArrowBack: ImageVector by lazy {
        icon("ArrowBack") {
            stroke("M19 12H5 M12 19L5 12L12 5", 2.2f)
        }
    }

    val ArrowForward: ImageVector by lazy {
        icon("ArrowForward") {
            stroke("M5 12H19 M12 5L19 12L12 19", 2.2f)
        }
    }

    val ChevronRight: ImageVector by lazy {
        icon("ChevronRight") {
            stroke("M9 6L15 12L9 18", 2.2f)
        }
    }

    val Refresh: ImageVector by lazy {
        icon("Refresh") {
            stroke("M20 12C20 16.42 16.42 20 12 20C7.58 20 4 16.42 4 12C4 7.58 7.58 4 12 4C14.8 4 17.27 5.44 18.7 7.62 M19 4V8H15", 2.1f)
        }
    }

    val Home: ImageVector by lazy {
        icon("Home") {
            stroke("M3 11L12 3L21 11 M5 10V20H19V10 M10 20V14H14V20", 2f)
        }
    }

    val Lock: ImageVector by lazy {
        icon("Lock") {
            stroke("M7 11V8C7 5.24 9.24 3 12 3C14.76 3 17 5.24 17 8V11 M6 11H18V20H6Z", 2f)
        }
    }

    val Globe: ImageVector by lazy {
        icon("Globe") {
            stroke("M12 3C7.03 3 3 7.03 3 12C3 16.97 7.03 21 12 21C16.97 21 21 16.97 21 12C21 7.03 16.97 3 12 3Z M3 12H21 M12 3C9.5 6 9.5 18 12 21 M12 3C14.5 6 14.5 18 12 21", 1.9f)
        }
    }

    val Tab: ImageVector by lazy {
        icon("Tab") {
            stroke("M4 5H20V19H4Z M4 9H20 M13 5V9", 2f)
        }
    }

    val Bookmarks: ImageVector by lazy {
        icon("Bookmarks") {
            fill("M19 18l2 1V3c0-1.1-.9-2-2-2H8.99C7.89 1 7 1.9 7 3h10c1.1 0 2 .9 2 2v13zM15 5H5c-1.1 0-2 .9-2 2v16l7-3 7 3V7c0-1.1-.9-2-2-2z")
        }
    }

    val BookmarkAdd: ImageVector by lazy {
        icon("BookmarkAdd") {
            stroke("M6 4H14 M6 4V20L12 16L18 20V12 M18 3V9 M15 6H21", 2f)
        }
    }

    val Tune: ImageVector by lazy {
        icon("Tune") {
            stroke("M4 7H9 M13 7H20 M4 17H11 M15 17H20 M9 4V10 M15 14V20", 2f)
        }
    }

    val Desktop: ImageVector by lazy {
        icon("Desktop") {
            stroke("M3 5H21V16H3Z M8 20H16 M12 16V20", 2f)
        }
    }

    val Fullscreen: ImageVector by lazy {
        icon("Fullscreen") {
            stroke("M4 9V4H9 M15 4H20V9 M20 15V20H15 M9 20H4V15", 2.1f)
        }
    }

    val FullscreenExit: ImageVector by lazy {
        icon("FullscreenExit") {
            stroke("M9 4V9H4 M15 4V9H20 M20 15H15V20 M9 20V15H4", 2.1f)
        }
    }

    val Delete: ImageVector by lazy {
        icon("Delete") {
            stroke("M4 7H20 M9 7V4H15V7 M6 7L7 20H17L18 7 M10 11V16 M14 11V16", 1.9f)
        }
    }

    val History: ImageVector by lazy {
        icon("History") {
            stroke("M12 5C8.13 5 5 8.13 5 12C5 15.87 8.13 19 12 19C15.87 19 19 15.87 19 12C19 8.13 15.87 5 12 5Z M12 8V12L15 14", 2f)
        }
    }

    val Restore: ImageVector by lazy {
        icon("Restore") {
            stroke("M4 12C4 16.42 7.58 20 12 20C16.42 20 20 16.42 20 12C20 7.58 16.42 4 12 4C9.2 4 6.73 5.44 5.3 7.62 M4 4V8H8 M12 8V12L15 14", 2f)
        }
    }

    val Pin: ImageVector by lazy {
        icon("Pin") {
            fill("M16 12V4h1V2H7v2h1v8l-2 2v2h5.2v6h1.6v-6H18v-2l-2-2z")
        }
    }

    val Car: ImageVector by lazy {
        icon("Car") {
            stroke("M5 13L7 7H17L19 13 M3 13H21V18H3Z M6 18V20 M18 18V20 M7 15.5H8 M16 15.5H17", 1.9f)
        }
    }

    val Download: ImageVector by lazy {
        icon("Download") {
            stroke("M12 4V15 M7 10L12 15L17 10 M5 19H19", 2.1f)
        }
    }
}
