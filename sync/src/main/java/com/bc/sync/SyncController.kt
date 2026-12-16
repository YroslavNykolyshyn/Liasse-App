package com.bc.sync

import com.bc.database.sync.SyncDao
import com.bc.model.repository.sync.ISyncController
import com.bc.model.repository.sync.SyncStatus
import com.bc.sync.schedule.SyncScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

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
}
