package com.liasse.mobile.bookcritic

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.liasse.mobile.bookcritic.nav3.bottom_nav.BottomBarNavigation
import com.liasse.mobile.core.navigation.EntryProviderInstaller
import com.liasse.mobile.core.navigation.Home
import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.core.navigation.Library
import com.liasse.mobile.core.navigation.Preferences
import com.liasse.mobile.core.utils.BottomBarInsets
import com.liasse.mobile.core.utils.LocalBottomBarInsets

@Composable
fun BookCriticApp(
    navigation: INavigation,
    entryProviderInstallers: Set<EntryProviderInstaller>,
) {
    val currentKey = navigation.mainBackStack.lastOrNull()
    val bottomBarInsets = remember { BottomBarInsets() }

    val showBottomBar = currentKey in setOf(
        Home,
        Library,
        Preferences
    )
    CompositionLocalProvider(LocalBottomBarInsets provides bottomBarInsets) {
        Scaffold(
            floatingActionButton = {
                if (showBottomBar) {
                    BottomBarNavigation(
                        selectedDestination = currentKey,
                        onDestinationClick = navigation::goTo,
                    )
                }
            },
            floatingActionButtonPosition = FabPosition.Center,
        ) { innerPadding ->
            NavDisplay(
                backStack = navigation.mainBackStack,
                onBack = dropUnlessResumed {
                    navigation.goBack()
                },
                modifier = Modifier.padding(innerPadding),
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
                entryProvider = entryProvider {
                    entryProviderInstallers.forEach { installer ->
                        installer()
                    }
                },
            )
        }
    }
}