package com.bc.sync

import android.util.Log
import com.bc.database.sync.SyncDao
import com.bc.model.repository.sync.ISyncController
import com.bc.model.repository.sync.SyncStatus
import com.bc.sync.schedule.SyncScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.milliseconds

@Singleton
class SyncController @Inject constructor(
    private val engine: SyncEngine,
    private val syncDao: SyncDao,
    private val scheduler: SyncScheduler,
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
        try {
            withTimeoutOrNull(FINAL_SYNC_TIMEOUT_MILLIS.milliseconds) { engine.sync() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Final sync before sign-out failed", e)
        }
        return engine.unsyncedChanges()
    }

    override suspend fun clearLocalData() = engine.clearLocalData()

    override suspend fun replaceLocalData() {
        engine.clearLocalData()
        scheduler.syncNow()
    }

    private companion object {
        const val TAG = "SyncController"
        const val FINAL_SYNC_TIMEOUT_MILLIS = 30_000L
    }
}
