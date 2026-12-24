package com.liasse.mobile.sync

import com.liasse.mobile.api.cloud.sync.RemoteRejectedException
import com.liasse.mobile.api.cloud.sync.RemoteSyncDataSource
import com.liasse.mobile.database.BookEntity
import com.liasse.mobile.database.sync.SyncDao
import com.liasse.mobile.model.image.BookCoverStorage
import kotlinx.coroutines.CancellationException
import java.time.Clock
import java.time.Duration
import java.util.UUID

internal class SyncCovers(
    private val syncDao: SyncDao,
    private val remote: RemoteSyncDataSource,
    private val coverStorage: BookCoverStorage,
    private val clock: Clock,
    private val log: SyncLogger,
) {
    suspend fun upload(userId: String) {
        for (book in syncDao.booksWithCoverToUpload(clock.millis())) {
            val coverPath = book.coverPath ?: continue
            val bytes = coverStorage.read(coverPath) ?: continue
            log.start(SyncFlow.Upload, "cover for book ${book.id} (${bytes.size} bytes)")
            val objectPath = "$userId/${book.id}/${UUID.randomUUID()}.jpg"
            try {
                remote.uploadCover(objectPath, bytes)
            } catch (e: RemoteRejectedException) {
                syncDao.markCoverRefused(book.id, coverPath, clock.millis() + REFUSED_COVER_RETRY_DELAY.toMillis())
                log.warn(SyncFlow.Upload, "cover for book ${book.id} rejected, keeping the book without it", e)
                continue
            }
            if (syncDao.setCoverObjectPath(book.id, coverPath, objectPath) == 0) {
                log.info(SyncFlow.Upload, "cover for book ${book.id} changed meanwhile, removing the upload")
                deleteRemote(listOf(objectPath))
            } else {
                removeStale(userId, book.id, keep = objectPath)
            }
            log.end(SyncFlow.Upload, "cover for book ${book.id}")
        }
    }

    suspend fun download() {
        for (book in syncDao.booksWithCoverToDownload(MAX_COVER_DOWNLOAD_FAILURES)) {
            val objectPath = book.coverObjectPath ?: continue
            log.start(SyncFlow.Refresh, "cover for book ${book.id}")
            val localPath = try {
                coverStorage.saveBytes(remote.downloadCover(objectPath))
            } catch (e: CancellationException) {
                throw e
            } catch (e: RemoteRejectedException) {
                syncDao.markCoverDownloadFailed(book.id, objectPath)
                val failures = book.coverDownloadFailures + 1
                val next = if (failures < MAX_COVER_DOWNLOAD_FAILURES) "will retry on the next sync" else "giving up"
                log.warn(SyncFlow.Refresh, "cover for book ${book.id} refused ($failures times), $next", e)
                continue
            } catch (e: Exception) {
                log.warn(SyncFlow.Refresh, "cover for book ${book.id} failed, will retry on the next sync", e)
                continue
            }
            if (syncDao.setCoverPath(book.id, objectPath, localPath) == 0) {
                deleteLocal(listOf(localPath))
            }
            log.end(SyncFlow.Refresh, "cover for book ${book.id}")
        }
    }

    suspend fun removeForDeletedBooks(
        userId: String,
        deletedBooks: List<BookEntity>,
    ) {
        deletedBooks.filter { syncDao.getBook(it.id) == null }.forEach { book ->
            deleteRemote(listOfNotNull(book.coverObjectPath))
            removeStale(userId, book.id, keep = null)
        }
    }

    suspend fun deleteLocal(paths: List<String>) {
        paths.forEach { path ->
            runCatching { coverStorage.delete(path) }
                .onFailure { log.warn(SyncFlow.Refresh, "failed to delete a local cover file", it) }
        }
    }

    private suspend fun removeStale(
        userId: String,
        bookId: String,
        keep: String?,
    ) {
        try {
            val covers = remote.listCovers("$userId/$bookId")
            val stale = if (keep == null) {
                covers.map { it.objectPath }
            } else {
                val keptAt = covers.firstOrNull { it.objectPath == keep }?.createdAt ?: return
                covers.filter { cover -> cover.objectPath != keep && cover.createdAt?.let { it < keptAt } == true }
                    .map { it.objectPath }
            }
            if (stale.isNotEmpty()) log.info(SyncFlow.Upload, "removing ${stale.size} old covers of book $bookId")
            deleteRemote(stale)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.warn(SyncFlow.Upload, "failed to list the covers of book $bookId", e)
        }
    }

    private suspend fun deleteRemote(objectPaths: List<String>) {
        if (objectPaths.isEmpty()) return
        try {
            remote.deleteCovers(objectPaths)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.warn(SyncFlow.Upload, "failed to delete ${objectPaths.size} remote covers", e)
        }
    }

    private companion object {
        const val MAX_COVER_DOWNLOAD_FAILURES = 3
        val REFUSED_COVER_RETRY_DELAY: Duration = Duration.ofDays(1)
    }
}
