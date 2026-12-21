package com.liasse.mobile.sync.schedule

import com.liasse.mobile.database.sync.SyncDao
import com.liasse.mobile.model.repository.auth.AuthState
import com.liasse.mobile.model.repository.auth.IAuthRepository
import com.liasse.mobile.sharedapp.lifecycle.IAppLifecycle
import com.liasse.mobile.sharedapp.network.INetworkMonitor
import com.liasse.mobile.sync.SyncFlow
import com.liasse.mobile.sync.SyncLogger
import com.liasse.mobile.sync.SyncMetaKeys
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncCoordinator @Inject constructor(
    private val auth: IAuthRepository,
    private val syncDao: SyncDao,
    private val network: INetworkMonitor,
    private val appLifecycle: IAppLifecycle,
    private val clock: Clock,
    private val scheduler: SyncScheduler,
    private val log: SyncLogger,
) {
    internal var changeDebounceMillis = CHANGE_DEBOUNCE_MILLIS
    internal var foregroundRefreshMillis = FOREGROUND_REFRESH_MILLIS

    fun start(scope: CoroutineScope): Job = scope.launch {
        auth.authState
            .filter { it !is AuthState.Loading }
            .map { it is AuthState.SignedIn }
            .distinctUntilChanged()
            .collectLatest { signedIn ->
                if (!signedIn) {
                    log.info(SyncFlow.Trigger, "signed out, cancelling all sync work")
                    scheduler.cancelAll()
                    return@collectLatest
                }
                log.info(SyncFlow.Trigger, "signed in, scheduling periodic sync and syncing now")
                scheduler.schedulePeriodic()
                scheduler.syncNow()
                coroutineScope {
                    launch { refreshWhenBackOnline() }
                    launch { refreshWhenAppReturns() }
                    launch { pushPendingChangesWhileOnline() }
                }
            }
    }

    private suspend fun refreshWhenBackOnline() {
        network.isOnlineFlow
            .distinctUntilChanged()
            .drop(1)
            .filter { it }
            .collect {
                log.info(SyncFlow.Trigger, "back online, refreshing")
                scheduler.syncNow()
            }
    }

    private suspend fun refreshWhenAppReturns() {
        appLifecycle.isForegroundFlow
            .distinctUntilChanged()
            .drop(1)
            .filter { it }
            .collect {
                val lastSyncedAt = syncDao.getMeta(SyncMetaKeys.LAST_SYNCED_AT)?.toLongOrNull()
                val ageMillis = lastSyncedAt?.let { clock.millis() - it }
                when {
                    !network.isOnline() -> log.info(SyncFlow.Trigger, "app returned, offline, not refreshing")

                    ageMillis != null && ageMillis < foregroundRefreshMillis ->
                        log.info(SyncFlow.Trigger, "app returned, synced ${ageMillis / 1000}s ago, not refreshing")

                    else -> {
                        log.info(SyncFlow.Trigger, "app returned, refreshing")
                        scheduler.syncNow()
                    }
                }
            }
    }

    @OptIn(FlowPreview::class)
    private suspend fun pushPendingChangesWhileOnline() {
        network.isOnlineFlow
            .distinctUntilChanged()
            .collectLatest { online ->
                if (!online) {
                    log.info(SyncFlow.Trigger, "offline, pending changes wait")
                    return@collectLatest
                }
                syncDao.observePendingChanges()
                    .distinctUntilChanged()
                    .filter { it.count > 0 }
                    .debounce(changeDebounceMillis)
                    .collect { pending ->
                        log.info(SyncFlow.Trigger, "pending=${pending.count} changes, requesting upload")
                        scheduler.requestSync()
                    }
            }
    }

    private companion object {
        const val CHANGE_DEBOUNCE_MILLIS = 5_000L
        const val FOREGROUND_REFRESH_MILLIS = 5 * 60_000L
    }
}
