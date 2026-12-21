package com.liasse.mobile.core.utils

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liasse.mobile.core.theme.AppTheme
import kotlin.math.abs

@Composable
fun Modifier.bottomBarPadding(extra: Dp = AppTheme.dimensions.paddingMedium): Modifier {
    val covered = LocalBottomBarInsets.current.covered
    return if (covered > 0.dp) padding(bottom = covered + extra) else this
}

@Composable
fun PaddingValues.plusBottomBar(extra: Dp = AppTheme.dimensions.paddingMedium): PaddingValues {
    val covered = LocalBottomBarInsets.current.covered
    val direction = LocalLayoutDirection.current
    return PaddingValues(
        start = calculateStartPadding(direction),
        top = calculateTopPadding(),
        end = calculateEndPadding(direction),
        bottom = calculateBottomPadding() + if (covered > 0.dp) covered + extra else 0.dp,
    )
}

@Stable
class BottomBarInsets {
    var covered by mutableStateOf(0.dp)
        private set

    fun update(value: Dp) {
        if (abs((value - covered).value) > 0.5f) covered = value
    }

    fun reset() {
        covered = 0.dp
    }
}

val LocalBottomBarInsets = staticCompositionLocalOf { BottomBarInsets() }
