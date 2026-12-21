package com.liasse.mobile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.liasse.mobile.core.navigation.EntryProviderInstaller
import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.core.utils.BottomBarInsets
import com.liasse.mobile.core.utils.LocalBottomBarInsets
import com.liasse.mobile.nav3.NavigationLockOverlay
import com.liasse.mobile.nav3.bottom_nav.BottomBarItem
import com.liasse.mobile.nav3.bottom_nav.BottomBarNavigation
import com.liasse.mobile.sync.SyncingPill

@Composable
fun LiasseApp(
    navigation: INavigation,
    entryProviderInstallers: Set<EntryProviderInstaller>,
    isSyncingPillVisible: Boolean,
) {
    val currentKey = navigation.mainBackStack.lastOrNull()
    val bottomBarInsets = remember { BottomBarInsets() }

    val showBottomBar = currentKey in BottomBarItem.bottomBarKeys
    CompositionLocalProvider(LocalBottomBarInsets provides bottomBarInsets) {
        Box(Modifier.fillMaxSize()) {
            Scaffold(
                floatingActionButton = {
                    if (showBottomBar) {
                        BottomBarNavigation(
                            selectedDestination = currentKey,
                            onDestinationClick = navigation::switchTab,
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
            SyncingPill(
                visible = isSyncingPillVisible,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = AppTheme.dimensions.paddingSmall),
            )
            NavigationLockOverlay(locked = navigation.isLocked)
        }
    }
}
