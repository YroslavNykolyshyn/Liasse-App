package com.bc.database.session

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** Writes are local changes for sync: they set `updatedAt` and `dirty`. See [com.bc.database.BookDao]. */
@Dao
interface ReadingSessionDao {
    /** [session] should carry `updatedAt` and `dirty = true`; see [ReadingSessionEntity]. */
    @Insert
    suspend fun insert(session: ReadingSessionEntity)

    @Transaction
    @Query("SELECT * FROM reading_session WHERE endedAt IS NULL AND deletedAt IS NULL LIMIT 1")
    fun observeActive(): Flow<ActiveSessionWithBook?>

    @Query("SELECT * FROM reading_session WHERE endedAt IS NULL AND deletedAt IS NULL LIMIT 1")
    suspend fun getActive(): ReadingSessionEntity?

    @Query("""UPDATE reading_session
              SET endedAt = :now,
                  endPage = (SELECT COALESCE(currentPage, 0) FROM book WHERE book.id = reading_session.bookId),
                  updatedAt = :now,
                  dirty = 1
              WHERE endedAt IS NULL AND deletedAt IS NULL""")
    suspend fun finishActive(now: Long): Int
}
