package com.carbrowser.app.ui

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Dependency-free responsive layout profile that adapts seamlessly across phones,
 * foldables, tablets, compact dashboards, and ultrawide head-unit displays.
 */
enum class DeviceSizeClass {
    COMPACT,   // Portrait phones & narrow screens (< 600dp)
    MEDIUM,    // Small tablets, foldables, landscape phones (600dp..839dp)
    EXPANDED   // Tablets & wide/ultrawide car displays (>= 840dp)
}

data class ResponsiveProfile(
    val sizeClass: DeviceSizeClass,
    val isLandscape: Boolean,
    val widthDp: Int,
    val heightDp: Int,
    val useSideRail: Boolean,
    val quickLinkColumns: Int,
    val horizontalPadding: Dp,
    val maxContentWidth: Dp,
    val dockTouchSize: Dp
)

@Composable
fun rememberResponsiveProfile(): ResponsiveProfile {
    val config = LocalConfiguration.current
    val width = config.screenWidthDp
    val height = config.screenHeightDp
    val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE || width > height

    val sizeClass = when {
        width >= 840 -> DeviceSizeClass.EXPANDED
        width >= 600 -> DeviceSizeClass.MEDIUM
        else -> DeviceSizeClass.COMPACT
    }

    val useSideRail = isLandscape && width >= 680
    val columns = when {
        width >= 1000 -> 4
        width >= 680 -> 3
        width >= 480 || isLandscape -> 2
        else -> 1
    }

    return ResponsiveProfile(
        sizeClass = sizeClass,
        isLandscape = isLandscape,
        widthDp = width,
        heightDp = height,
        useSideRail = useSideRail,
        quickLinkColumns = columns,
        horizontalPadding = when (sizeClass) {
            DeviceSizeClass.EXPANDED -> 28.dp
            DeviceSizeClass.MEDIUM -> 22.dp
            DeviceSizeClass.COMPACT -> 16.dp
        },
        maxContentWidth = when (sizeClass) {
            DeviceSizeClass.EXPANDED -> 1180.dp
            DeviceSizeClass.MEDIUM -> 900.dp
            DeviceSizeClass.COMPACT -> 620.dp
        },
        dockTouchSize = when (sizeClass) {
            DeviceSizeClass.EXPANDED -> 52.dp
            DeviceSizeClass.MEDIUM -> 48.dp
            DeviceSizeClass.COMPACT -> 48.dp
        }
    )
}
