package com.liasse.mobile.core.navigation

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey

typealias EntryProviderInstaller = EntryProviderScope<NavKey>.() -> Unit

interface INavigation {
    val mainBackStack: List<NavKey>

    val isLocked: Boolean

    fun setLocked(locked: Boolean)

    fun goTo(destination: NavKey)

    fun replace(destination: NavKey)

    fun switchTab(destination: NavKey)

    fun goBack()

    @Composable
    fun openUri(): (String) -> Unit
}
