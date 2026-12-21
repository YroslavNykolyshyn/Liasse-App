package com.liasse.mobile.api.cloud.sync

data class SyncCursor(
    val updatedAt: String,
    val afterId: String = "",
)

data class RemoteCover(
    val objectPath: String,
    val createdAt: Long?,
)

interface RemoteSyncDataSource {
    val isAvailable: Boolean

    val userId: String?

    suspend fun upsertGenres(rows: List<RemoteGenre>): Set<String>

    suspend fun upsertBooks(rows: List<RemoteBook>): Set<String>

    suspend fun upsertSessions(rows: List<RemoteReadingSession>): Set<String>

    suspend fun genresChangedSince(
        cursor: SyncCursor?,
        limit: Int,
    ): List<RemoteGenre>

    suspend fun booksChangedSince(
        cursor: SyncCursor?,
        limit: Int,
    ): List<RemoteBook>

    suspend fun sessionsChangedSince(
        cursor: SyncCursor?,
        limit: Int,
    ): List<RemoteReadingSession>

    suspend fun genresByIds(ids: Collection<String>): List<RemoteGenre>

    suspend fun booksByIds(ids: Collection<String>): List<RemoteBook>

    suspend fun sessionsByIds(ids: Collection<String>): List<RemoteReadingSession>

    suspend fun findGenreByName(name: String): RemoteGenre?

    suspend fun uploadCover(
        objectPath: String,
        bytes: ByteArray,
    )

    suspend fun downloadCover(objectPath: String): ByteArray

    suspend fun listCovers(folder: String): List<RemoteCover>

    suspend fun deleteCovers(objectPaths: List<String>)
}
