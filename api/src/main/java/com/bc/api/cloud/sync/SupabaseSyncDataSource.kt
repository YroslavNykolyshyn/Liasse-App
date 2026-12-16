package com.bc.api.cloud.sync

import com.bc.api.cloud.CloudConfig
import dagger.Lazy
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SupabaseSyncDataSource @Inject constructor(
    private val config: CloudConfig,
    private val client: Lazy<SupabaseClient>,
) : RemoteSyncDataSource {

    override val isAvailable: Boolean
        get() = config.isConfigured

    override val userId: String?
        get() = if (isAvailable) client.get().auth.currentUserOrNull()?.id else null

    override suspend fun upsertGenres(rows: List<RemoteGenre>) = upsert(GENRES, rows)

    override suspend fun upsertBooks(rows: List<RemoteBook>) = upsert(BOOKS, rows)

    override suspend fun upsertSessions(rows: List<RemoteReadingSession>) = upsert(SESSIONS, rows)

    override suspend fun genresChangedSince(since: String?, limit: Int): List<RemoteGenre> =
        changedSince(GENRES, since, limit)

    override suspend fun booksChangedSince(since: String?, limit: Int): List<RemoteBook> =
        changedSince(BOOKS, since, limit)

    override suspend fun sessionsChangedSince(since: String?, limit: Int): List<RemoteReadingSession> =
        changedSince(SESSIONS, since, limit)

    override suspend fun findGenreByName(name: String): RemoteGenre? =
        client.get().from(GENRES).select {
            filter {
                eq("name", name)
                exact("deleted_at", null)
            }
            limit(1)
        }.decodeSingleOrNull()

    override suspend fun uploadCover(objectPath: String, bytes: ByteArray) {
        covers().upload(objectPath, bytes) { upsert = true }
    }

    override suspend fun downloadCover(objectPath: String): ByteArray =
        covers().downloadAuthenticated(objectPath)

    override suspend fun deleteCovers(objectPaths: List<String>) {
        if (objectPaths.isNotEmpty()) covers().delete(objectPaths)
    }

    private suspend inline fun <reified T : Any> upsert(table: String, rows: List<T>) {
        if (rows.isEmpty()) return
        client.get().from(table).upsert(rows) {
            onConflict = "user_id,id"
            defaultToNull = false
        }
    }

    private suspend inline fun <reified T : Any> changedSince(
        table: String,
        since: String?,
        limit: Int,
    ): List<T> =
        client.get().from(table).select {
            if (since != null) filter { gte("updated_at", since) }
            order("updated_at", Order.ASCENDING)
            order("id", Order.ASCENDING)
            limit(limit.toLong())
        }.decodeList()

    private fun covers() = client.get().storage.from(COVERS_BUCKET)

    private companion object {
        const val GENRES = "genres"
        const val BOOKS = "books"
        const val SESSIONS = "reading_sessions"
        const val COVERS_BUCKET = "book-covers"
    }
}
