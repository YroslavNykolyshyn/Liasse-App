package com.liasse.mobile.sync

import com.liasse.mobile.api.cloud.sync.RemoteNotAllowedException
import com.liasse.mobile.api.cloud.sync.RemoteSyncDataSource
import com.liasse.mobile.database.BookDatabase
import com.liasse.mobile.database.sync.SyncDao
import com.liasse.mobile.database.sync.SyncMetaEntity
import com.liasse.mobile.model.BookGenres
import com.liasse.mobile.model.image.BookCoverStorage
import com.liasse.mobile.model.toEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

sealed interface SyncResult {
    data object NotSignedIn : SyncResult

    data object OtherAccountData : SyncResult

    data object NotAllowed : SyncResult

    data class Synced(
        val rejectedRows: Int,
    ) : SyncResult
}

@Singleton
class SyncEngine @Inject constructor(
    private val db: BookDatabase,
    private val syncDao: SyncDao,
    private val remote: RemoteSyncDataSource,
    private val coverStorage: BookCoverStorage,
    private val clock: Clock,
    private val log: SyncLogger,
) {
    private val mutex = Mutex()
    private val covers = SyncCovers(syncDao, remote, coverStorage, clock, log)
    private val applier = RemoteRowApplier(syncDao, clock, log)
    private val pusher = SyncPusher(db, syncDao, remote, covers, applier, clock, log)
    private val puller = SyncPuller(db, syncDao, remote, covers, applier, log)

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _otherAccountData = MutableStateFlow(false)
    val otherAccountData: StateFlow<Boolean> = _otherAccountData.asStateFlow()

    internal var pageSize: Int
        get() = puller.pageSize
        set(value) {
            puller.pageSize = value
        }

    suspend fun sync(): SyncResult = withContext(Dispatchers.Default) {
        mutex.withLock { syncLocked() }
    }

    private suspend fun syncLocked(): SyncResult {
        val userId = remote.userId
        if (!remote.isAvailable || userId == null) {
            log.info(SyncFlow.Upload, "SKIP not signed in")
            return SyncResult.NotSignedIn
        }

        val owner = syncDao.getMeta(SyncMetaKeys.OWNER)
        if (owner != null && owner != userId) {
            _otherAccountData.value = true
            log.warn(SyncFlow.Upload, "SKIP this device holds another account's data")
            return SyncResult.OtherAccountData
        }
        _otherAccountData.value = false
        if (owner == null) syncDao.putMeta(SyncMetaEntity(SyncMetaKeys.OWNER, userId))

        _isSyncing.value = true
        return try {
            log.start(SyncFlow.Upload, "pending=${syncDao.dirtyCount()}")
            val rejected = pusher.push(userId)
            log.end(SyncFlow.Upload, "rejected=$rejected")

            log.start(SyncFlow.Refresh, "all tables")
            puller.pull()
            covers.download()
            log.end(SyncFlow.Refresh, "all tables")
            syncDao.putMeta(SyncMetaEntity(SyncMetaKeys.LAST_SYNCED_AT, clock.millis().toString()))
            SyncResult.Synced(rejected)
        } catch (e: RemoteNotAllowedException) {
            log.warn(SyncFlow.Upload, "STOP the server does not allow this account to sync", e)
            SyncResult.NotAllowed
        } finally {
            _isSyncing.value = false
        }
    }

    suspend fun unsyncedChanges(): Int = syncDao.dirtyCount()

    suspend fun clearLocalData() = mutex.withLock {
        withContext(Dispatchers.IO) { db.clearAllTables() }
        coverStorage.deleteAll()
        db.bookDao().syncBuiltInGenres(
            catalog = BookGenres.predefined.map { it.toEntity() },
            seedIds = BookGenres.ordered.toSet(),
            now = clock.millis(),
        )
        _otherAccountData.value = false
    }
}
