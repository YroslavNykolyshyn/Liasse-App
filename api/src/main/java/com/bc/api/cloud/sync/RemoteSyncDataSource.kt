package com.bc.api.cloud.sync

interface RemoteSyncDataSource {
    val isAvailable: Boolean

    val userId: String?

    suspend fun upsertGenres(rows: List<RemoteGenre>)

    suspend fun upsertBooks(rows: List<RemoteBook>)

    suspend fun upsertSessions(rows: List<RemoteReadingSession>)

    suspend fun genresChangedSince(since: String?, limit: Int): List<RemoteGenre>

    suspend fun booksChangedSince(since: String?, limit: Int): List<RemoteBook>

    suspend fun sessionsChangedSince(since: String?, limit: Int): List<RemoteReadingSession>

    suspend fun findGenreByName(name: String): RemoteGenre?

    suspend fun uploadCover(objectPath: String, bytes: ByteArray)

    suspend fun downloadCover(objectPath: String): ByteArray

    suspend fun deleteCovers(objectPaths: List<String>)
}
