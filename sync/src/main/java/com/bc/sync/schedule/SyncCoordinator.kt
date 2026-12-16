package com.bc.sync.schedule

import com.bc.database.sync.SyncDao
import com.bc.model.repository.auth.AuthState
import com.bc.model.repository.auth.IAuthRepository
import com.bc.sharedapp.network.INetworkMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncCoordinator @Inject constructor(
    private val auth: IAuthRepository,
    private val syncDao: SyncDao,
    private val network: INetworkMonitor,
    private val scheduler: SyncScheduler,
) {
    internal var changeDebounceMillis = CHANGE_DEBOUNCE_MILLIS

    fun start(scope: CoroutineScope): Job = scope.launch {
        auth.authState
            .filter { it !is AuthState.Loading }
            .map { it is AuthState.SignedIn }
            .distinctUntilChanged()
            .collectLatest { signedIn ->
                if (!signedIn) {
                    scheduler.cancelAll()
                    return@collectLatest
                }
                scheduler.schedulePeriodic()
                scheduler.syncNow()
                coroutineScope {
                    launch { refreshWhenBackOnline() }
                    launch { pushPendingChangesWhileOnline() }
                }
            }
    }

    private suspend fun refreshWhenBackOnline() {
        network.isOnlineFlow
            .distinctUntilChanged()
            .drop(1)
            .filter { it }
            .collect { scheduler.syncNow() }
    }

    @OptIn(FlowPreview::class)
    private suspend fun pushPendingChangesWhileOnline() {
        network.isOnlineFlow
            .distinctUntilChanged()
            .collectLatest { online ->
                if (!online) return@collectLatest
                syncDao.observeDirtyCount()
                    .filter { it > 0 }
                    .debounce(changeDebounceMillis)
                    .collect { scheduler.requestSync() }
            }
    }

    private companion object {
        const val CHANGE_DEBOUNCE_MILLIS = 5_000L
    }
}
