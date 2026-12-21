package com.liasse.mobile.nav3.bottom_nav

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.navigation3.runtime.NavKey
import com.liasse.mobile.R
import com.liasse.mobile.core.navigation.Home
import com.liasse.mobile.core.navigation.Library
import com.liasse.mobile.core.navigation.Preferences
import com.liasse.mobile.core.navigation.Stats
import com.liasse.mobile.core.R as CoreR

sealed class BottomBarItem(
    val key: NavKey,
    @StringRes val label: Int,
    val icon: @Composable () -> Painter,
) {
    data object HomeBottomBarItem : BottomBarItem(
        key = Home,
        label = R.string.nav_home,
        icon = {
            rememberVectorPainter(Icons.Outlined.Home)
        },
    )

    data object LibraryBottomBarItem : BottomBarItem(
        key = Library,
        label = R.string.nav_library,
        icon = {
            painterResource(CoreR.drawable.ic_library)
        },
    )

    data object StatsBottomBarItem : BottomBarItem(
        key = Stats,
        label = R.string.nav_stats,
        icon = {
            rememberVectorPainter(Icons.Outlined.BarChart)
        },
    )

    data object PreferencesBottomBarItem : BottomBarItem(
        key = Preferences,
        label = R.string.nav_preferences,
        icon = {
            rememberVectorPainter(Icons.Outlined.Settings)
        },
    )

    companion object {
        val bottomBarItems = listOf(
            HomeBottomBarItem,
            LibraryBottomBarItem,
            StatsBottomBarItem,
            PreferencesBottomBarItem,
        )

        val bottomBarKeys: Set<NavKey> = bottomBarItems.map { it.key }.toSet()
    }
}
