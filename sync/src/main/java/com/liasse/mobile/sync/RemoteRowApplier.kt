package com.liasse.mobile.sync

import com.liasse.mobile.api.cloud.sync.RemoteBook
import com.liasse.mobile.api.cloud.sync.RemoteGenre
import com.liasse.mobile.api.cloud.sync.RemoteReadingSession
import com.liasse.mobile.database.sync.SyncDao
import java.time.Clock

internal class RemoteRowApplier(
    private val syncDao: SyncDao,
    private val clock: Clock,
    private val log: SyncLogger,
) {
    suspend fun applyGenre(row: RemoteGenre) {
        val local = syncDao.getGenre(row.id)
        if (keepsLocal(local?.dirty, local?.updatedAt, row.clientUpdatedAt)) {
            log.item(SyncFlow.Refresh, "genre ${row.id} kept the newer local change")
            return
        }

        if (row.deletedAt != null) {
            if (local != null) syncDao.deleteGenre(row.id)
            log.item(SyncFlow.Refresh, "genre ${row.id} removed")
            return
        }
        log.item(SyncFlow.Refresh, "genre ${row.id} saved")

        val sameName = syncDao.getOtherGenreByName(row.name, row.id)
        if (sameName != null) {
            syncDao.mergeGenreInto(sameName.id, row.toEntity(), clock.millis())
        } else {
            syncDao.upsertGenre(row.toEntity())
        }
    }

    suspend fun applyBook(row: RemoteBook): String? {
        val local = syncDao.getBook(row.id)
        if (keepsLocal(local?.dirty, local?.updatedAt, row.clientUpdatedAt)) {
            log.item(SyncFlow.Refresh, "book ${row.id} kept the newer local change")
            return null
        }

        if (row.deletedAt != null) {
            if (local != null) syncDao.deleteBook(row.id)
            log.item(SyncFlow.Refresh, "book ${row.id} removed")
            return local?.coverPath
        }
        log.item(SyncFlow.Refresh, "book ${row.id} saved")

        val genreId = row.genreId?.takeIf { id ->
            syncDao.getGenre(id)?.let { it.deletedAt == null } == true
        }
        val coverChanged = local?.coverPath != null && local.coverObjectPath != row.coverObjectPath
        val downloadFailures = local?.takeIf { it.coverObjectPath == row.coverObjectPath }?.coverDownloadFailures ?: 0
        syncDao.upsertBook(
            row.copy(genreId = genreId).toEntity(
                localCoverPath = local?.coverPath.takeUnless { coverChanged },
                coverDownloadFailures = downloadFailures,
                refusedCoverPath = local?.refusedCoverPath,
                coverRetryAt = local?.coverRetryAt,
            ),
        )
        return local?.coverPath.takeIf { coverChanged }
    }

    suspend fun applySession(row: RemoteReadingSession) {
        val local = syncDao.getSession(row.id)
        if (keepsLocal(local?.dirty, local?.updatedAt, row.clientUpdatedAt)) {
            log.item(SyncFlow.Refresh, "session ${row.id} kept the newer local change")
            return
        }

        if (row.deletedAt != null) {
            if (local != null) syncDao.deleteSession(row.id)
            log.item(SyncFlow.Refresh, "session ${row.id} removed")
            return
        }

        val book = syncDao.getBook(row.bookId)
        if (book == null || book.deletedAt != null) {
            log.item(SyncFlow.Refresh, "session ${row.id} skipped, its book ${row.bookId} is missing")
            return
        }
        log.item(SyncFlow.Refresh, "session ${row.id} saved")
        syncDao.upsertSession(row.toEntity())
    }

    private fun keepsLocal(
        dirty: Boolean?,
        updatedAt: Long?,
        remoteTime: Long,
    ) = dirty == true && updatedAt != null && updatedAt > remoteTime
}
