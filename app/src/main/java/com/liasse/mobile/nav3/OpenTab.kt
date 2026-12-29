package com.liasse.mobile.nav3

import androidx.navigation3.runtime.NavKey
import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.nav3.bottom_nav.BottomBarItem

fun INavigation.openTab(tab: NavKey) {
    val isFormOpen = mainBackStack.lastOrNull() !in BottomBarItem.bottomBarKeys
    if (!isFormOpen) switchTab(tab)
}
