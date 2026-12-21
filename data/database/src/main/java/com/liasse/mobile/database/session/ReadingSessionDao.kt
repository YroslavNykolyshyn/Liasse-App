package com.liasse.mobile.database.session

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ReadingSessionDao {
    @Insert
    suspend fun insert(session: ReadingSessionEntity)

    @Transaction
    @Query("SELECT * FROM reading_session WHERE endedAt IS NULL AND deletedAt IS NULL LIMIT 1")
    fun observeActive(): Flow<ActiveSessionWithBook?>

    @Query("SELECT * FROM reading_session WHERE endedAt IS NULL AND deletedAt IS NULL LIMIT 1")
    suspend fun getActive(): ReadingSessionEntity?

    @Query(
        """UPDATE reading_session
              SET endedAt = :now,
                  endPage = (SELECT COALESCE(currentPage, 0) FROM book WHERE book.id = reading_session.bookId),
                  updatedAt = MAX(:now, updatedAt + 1),
                  dirty = 1
              WHERE endedAt IS NULL AND deletedAt IS NULL""",
    )
    suspend fun finishActive(now: Long): Int

    @Query(
        """
        SELECT s.id, s.bookId, s.startedAt, s.endedAt, s.startPage,
               COALESCE(s.endPage, b.currentPage, s.startPage) AS endPage,
               b.title AS bookTitle, b.author AS bookAuthor, b.coverPath AS bookCoverPath
        FROM reading_session s
        JOIN book b ON b.id = s.bookId
        WHERE s.deletedAt IS NULL AND s.startedAt >= :from AND s.startedAt < :to
        ORDER BY s.startedAt
        """,
    )
    fun observeHistoryBetween(
        from: Long,
        to: Long,
    ): Flow<List<SessionHistoryRow>>
}
