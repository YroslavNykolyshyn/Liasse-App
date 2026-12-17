package com.liasse.mobile.core.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class AppMetrics(
    val emptyPadding: Dp = 0.dp,
    val dividerSize: Dp = 1.dp,
    val paddingTiny: Dp = 4.dp,
    val paddingTinyExtra: Dp = 2.dp,
    val paddingSmall: Dp = 8.dp,
    val paddingExtraSmall: Dp = 12.dp,
    val paddingMedium: Dp = 16.dp,
    val paddingExtraMedium: Dp = 20.dp,
    val paddingBig: Dp = 24.dp,
    val paddingLarge: Dp = 32.dp,
    val paddingExtraLarge: Dp = 40.dp,

    // Icons
    val iconSizeSmall: Dp = 20.dp,
    val iconSizeTiny: Dp = 32.dp,
    val iconSizeLarge: Dp = 28.dp,
    val iconSizeMedium: Dp = 48.dp,
    val iconContainerSize: Dp = 56.dp,
    val iconSizeExtraLarge: Dp = 128.dp,

    // Shapes
    val cornerRadiusSmall: Dp = 16.dp,
    val cornerRadiusMedium: Dp = 20.dp,
    val cornerRadiusLarge: Dp = 24.dp,
    val cornerRadiusExtraLarge: Dp = 28.dp,
    val borderWidthThick: Dp = 2.dp,

    // Components
    val minTouchTarget: Dp = 48.dp,
    val progressBarHeight: Dp = 8.dp,
)

internal val LocalDimensions = staticCompositionLocalOf { AppMetrics() }
