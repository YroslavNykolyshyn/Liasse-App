package com.liasse.mobile.nav3

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.platform.LocalUriHandler
import androidx.navigation3.runtime.NavKey
import com.liasse.mobile.core.navigation.Home
import com.liasse.mobile.core.navigation.INavigation
import dagger.hilt.android.scopes.ActivityRetainedScoped
import javax.inject.Inject

@ActivityRetainedScoped
class Navigation @Inject constructor() : INavigation {

    override val mainBackStack: SnapshotStateList<NavKey> = mutableStateListOf(Home)

    private var lockedState by mutableStateOf(false)
    override val isLocked: Boolean get() = lockedState

    override fun setLocked(locked: Boolean) {
        lockedState = locked
    }

    override fun goTo(destination: NavKey) {
        if (isLocked || mainBackStack.lastOrNull() == destination) return
        mainBackStack.add(destination)
    }

    override fun replace(destination: NavKey) {
        if (isLocked) return
        if (mainBackStack.size == 1) {
            goTo(destination)
            return
        }
        Snapshot.withMutableSnapshot {
            mainBackStack.removeAt(mainBackStack.lastIndex)
            mainBackStack.add(destination)
        }
    }

    override fun switchTab(destination: NavKey) {
        if (isLocked || mainBackStack.lastOrNull() == destination) return
        val root = mainBackStack.first()
        val tabStack = if (destination == root) listOf(root) else listOf(root, destination)
        Snapshot.withMutableSnapshot {
            mainBackStack.clear()
            mainBackStack.addAll(tabStack)
        }
    }

    override fun goBack() {
        if (isLocked) return
        when (mainBackStack.size) {
            1 -> Log.d("Navigation", "Go back rejected!")
            else -> mainBackStack.removeLastOrNull()
        }
    }

    @Composable
    override fun openUri(): (String) -> Unit {
        val uriHandler = LocalUriHandler.current

        return remember(uriHandler) {
            { url ->
                uriHandler.openUri(url)
            }
        }
    }
}
