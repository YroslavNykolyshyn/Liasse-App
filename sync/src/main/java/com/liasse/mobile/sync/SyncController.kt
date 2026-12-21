package com.liasse.mobile.sync

import com.liasse.mobile.database.sync.SyncDao
import com.liasse.mobile.model.repository.sync.ISyncController
import com.liasse.mobile.model.repository.sync.SyncStatus
import com.liasse.mobile.sync.schedule.SyncScheduler
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withTimeoutOrNull

@Singleton
class SyncController @Inject constructor(
    private val engine: SyncEngine,
    private val syncDao: SyncDao,
    private val scheduler: SyncScheduler,
    private val log: SyncLogger,
) : ISyncController {

    override val status: Flow<SyncStatus> = combine(
        syncDao.observeMeta(SyncMetaKeys.LAST_SYNCED_AT),
        engine.isSyncing,
        engine.otherAccountData,
    ) { lastSyncedAt, isSyncing, otherAccountData ->
        SyncStatus(lastSyncedAt?.toLongOrNull(), isSyncing, otherAccountData)
    }

    override fun syncNow() = scheduler.syncNow()

    override suspend fun syncBeforeSignOut(): Int {
        log.start(SyncFlow.Trigger, "final sync before sign-out")
        try {
            if (withTimeoutOrNull(FINAL_SYNC_TIMEOUT_MILLIS.milliseconds) { engine.sync() } == null) {
                log.warn(SyncFlow.Trigger, "final sync before sign-out timed out")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.warn(SyncFlow.Trigger, "final sync before sign-out failed", e)
        }
        val unsynced = engine.unsyncedChanges()
        log.end(SyncFlow.Trigger, "final sync before sign-out, unsynced=$unsynced")
        return unsynced
    }

    override suspend fun clearLocalData() = engine.clearLocalData()

    override suspend fun replaceLocalData() {
        engine.clearLocalData()
        scheduler.syncNow()
    }

    private companion object {
        const val FINAL_SYNC_TIMEOUT_MILLIS = 30_000L
    }
}
