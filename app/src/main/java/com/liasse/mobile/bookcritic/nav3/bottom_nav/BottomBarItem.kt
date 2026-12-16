package com.liasse.mobile.bookcritic.nav3.bottom_nav

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.navigation3.runtime.NavKey
import com.liasse.mobile.core.R
import com.liasse.mobile.core.navigation.Home
import com.liasse.mobile.core.navigation.Library
import com.liasse.mobile.core.navigation.Preferences

sealed class BottomBarItem(
    val key: NavKey,
    val label: String,
    val icon: @Composable () -> Painter,
) {
    data object HomeBottomBarItem : BottomBarItem(
        key = Home,
        label = "Home",
        icon = {
            rememberVectorPainter(Icons.Outlined.Home)
        },
    )

    data object LibraryBottomBarItem : BottomBarItem(
        key = Library,
        label = "Library",
        icon = {
            painterResource(R.drawable.ic_library)
        },
    )

    data object PreferencesBottomBarItem : BottomBarItem(
        key = Preferences,
        label = "Preferences",
        icon = {
            rememberVectorPainter(Icons.Outlined.Settings)
        }
    )

    companion object {
        val bottomBarItems = listOf(
            HomeBottomBarItem,
            LibraryBottomBarItem,
            PreferencesBottomBarItem
        )
    }
}