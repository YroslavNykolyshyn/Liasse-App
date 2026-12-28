package com.liasse.mobile.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.liasse.mobile.database.genre.BookGenreEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    @Query("SELECT * FROM book WHERE id = :id AND deletedAt IS NULL")
    suspend fun getBookById(id: String): BookWithGenre?

    @Query("SELECT * FROM book WHERE id = :id")
    suspend fun getBookEntity(id: String): BookEntity?

    @Query("SELECT COUNT(*) FROM book WHERE status = :status AND deletedAt IS NULL")
    fun observeBookCount(status: String): Flow<Int>

    @Query("SELECT EXISTS(SELECT 1 FROM book WHERE deletedAt IS NULL)")
    fun observeHasBooks(): Flow<Boolean>

    @Query("SELECT * FROM book WHERE status = :status AND deletedAt IS NULL")
    fun observeBooksByStatus(status: String): Flow<List<BookWithGenre>>

    @Query(
        """
        SELECT id, title, finishedDate, totalPages FROM book
        WHERE status = :status AND deletedAt IS NULL
          AND finishedDate >= :from AND finishedDate < :to
        ORDER BY finishedDate
        """,
    )
    fun observeFinishedBetween(
        status: String,
        from: Long,
        to: Long,
    ): Flow<List<FinishedBookRow>>

    @Query("SELECT id, title, author FROM book WHERE deletedAt IS NULL")
    suspend fun getLibraryBooks(): List<LibraryBookRow>

    @Query("SELECT coverPath FROM book WHERE id = :id AND deletedAt IS NULL")
    suspend fun getCoverPath(id: String): String?

    @Upsert
    suspend fun upsertBook(bookEntity: BookEntity)

    @Transaction
    suspend fun saveBook(
        book: BookEntity,
        now: Long,
    ) {
        val existing = getBookEntity(book.id)
        val coverObjectPath = existing?.coverObjectPath
            ?.takeIf { existing.coverPath == book.coverPath }

        upsertBook(
            book.copy(
                coverObjectPath = coverObjectPath,
                coverDownloadFailures = existing?.coverDownloadFailures?.takeIf { coverObjectPath != null } ?: 0,
                refusedCoverPath = existing?.refusedCoverPath,
                coverRetryAt = existing?.coverRetryAt,
                updatedAt = existing?.let { maxOf(now, it.updatedAt + 1) } ?: now,
                deletedAt = null,
                dirty = true,
            ),
        )
    }

    @Transaction
    suspend fun updateBook(
        book: BookEntity,
        now: Long,
    ) {
        val existing = getBookEntity(book.id)
        if (existing == null || existing.deletedAt != null) return
        saveBook(book, now)
    }

    @Transaction
    suspend fun finishBook(
        book: BookEntity,
        now: Long,
    ) {
        updateBook(book, now)
        endActiveSessionOfBook(book.id, now)
    }

    @Query(
        """
    UPDATE reading_session
    SET endedAt = :now,
        endPage = (SELECT COALESCE(currentPage, 0) FROM book WHERE book.id = reading_session.bookId),
        updatedAt = MAX(:now, updatedAt + 1),
        dirty = 1
    WHERE bookId = :bookId AND endedAt IS NULL AND deletedAt IS NULL
    """,
    )
    suspend fun endActiveSessionOfBook(
        bookId: String,
        now: Long,
    )

    @Transaction
    suspend fun insertBookEnsuringGenre(
        book: BookEntity,
        genre: BookGenreEntity?,
        now: Long,
        keepCover: Boolean = false,
    ) {
        val genreId = genre?.let { g ->
            val row = getGenreById(g.id) // already there
                ?: getGenreByName(g.name) // same name under another id: reuse that row
                ?: g.copy(updatedAt = now, deletedAt = null, dirty = true)
                    .also { insertGenre(it) } // genuinely new

            if (row.deletedAt != null) restoreGenre(row.id, now)
            row.id
        }
        val existing = getBookEntity(book.id)?.takeIf { it.deletedAt == null }
        saveBook(book.copy(genreId = genreId).keepingProgressOf(existing, keepCover), now)
    }

    @Transaction
    suspend fun importBooks(
        books: List<BookEntity>,
        now: Long,
    ) {
        books.forEach { book ->
            val genreId = book.genreId?.let { getGenreById(it) }?.takeIf { it.deletedAt == null }?.id
            saveBook(book.copy(genreId = genreId), now)
        }
    }

    private fun BookEntity.keepingProgressOf(
        existing: BookEntity?,
        keepCover: Boolean,
    ): BookEntity {
        if (existing == null) return this
        return copy(
            status = existing.status,
            favorite = existing.favorite,
            currentPage = existing.currentPage?.coerceAtMost(totalPages ?: Long.MAX_VALUE),
            coverPath = if (keepCover) existing.coverPath else coverPath,
        )
    }

    @Transaction
    suspend fun deleteBook(
        id: String,
        now: Long,
    ) {
        tombstoneBook(id, now)
        tombstoneSessionsOfBook(id, now)
    }

    @Query(
        """
    UPDATE book
    SET deletedAt = :now, coverPath = NULL, updatedAt = MAX(:now, updatedAt + 1), dirty = 1
    WHERE id = :id AND deletedAt IS NULL
    """,
    )
    suspend fun tombstoneBook(
        id: String,
        now: Long,
    )

    @Query(
        """
    UPDATE reading_session
    SET deletedAt = :now, updatedAt = MAX(:now, updatedAt + 1), dirty = 1
    WHERE bookId = :bookId AND deletedAt IS NULL
    """,
    )
    suspend fun tombstoneSessionsOfBook(
        bookId: String,
        now: Long,
    )

    @Query(
        """
    UPDATE book
    SET favorite = NOT COALESCE(favorite, 0), updatedAt = MAX(:now, updatedAt + 1), dirty = 1
    WHERE id = :bookId AND deletedAt IS NULL
    """,
    )
    suspend fun toggleFavorite(
        bookId: String,
        now: Long,
    ): Int

    @Query(
        """
    UPDATE book
    SET status = :status,
        startedDate = :now,
        currentPage = COALESCE(currentPage, 0),
        updatedAt = MAX(:now, updatedAt + 1),
        dirty = 1
    WHERE id = :id AND deletedAt IS NULL
    """,
    )
    suspend fun markAsReading(
        id: String,
        status: String,
        now: Long,
    )

    @Query(
        """
    UPDATE book
    SET status = :status,
        startedDate = null,
        updatedAt = MAX(:now, updatedAt + 1),
        dirty = 1
    WHERE id = :id AND deletedAt IS NULL
    """,
    )
    suspend fun moveToShelf(
        id: String,
        status: String,
        now: Long,
    )

    @Query(
        """
    UPDATE book
    SET currentPage = MAX(0, MIN(COALESCE(currentPage, 0) + :delta,
                                 COALESCE(totalPages, COALESCE(currentPage, 0) + :delta))),
        updatedAt = MAX(:now, updatedAt + 1),
        dirty = 1
    WHERE id = :id AND deletedAt IS NULL
    """,
    )
    suspend fun changeCurrentPage(
        id: String,
        delta: Long,
        now: Long,
    )

    @Query(
        """
    UPDATE book
    SET currentPage = MAX(0, MIN(:page, COALESCE(totalPages, :page))),
        updatedAt = MAX(:now, updatedAt + 1),
        dirty = 1
    WHERE id = :id AND deletedAt IS NULL
    """,
    )
    suspend fun setCurrentPageClamped(
        id: String,
        page: Long,
        now: Long,
    )

    @Query("SELECT * FROM book_genres WHERE id = :id LIMIT 1")
    suspend fun getGenreById(id: String): BookGenreEntity?

    @Query("SELECT * FROM book_genres WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun getGenreByName(name: String): BookGenreEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGenre(genre: BookGenreEntity)

    @Query(
        """
    UPDATE book_genres
    SET deletedAt = NULL, updatedAt = MAX(:now, updatedAt + 1), dirty = 1
    WHERE id = :id AND deletedAt IS NOT NULL
    """,
    )
    suspend fun restoreGenre(
        id: String,
        now: Long,
    )

    @Transaction
    suspend fun addCustomGenre(
        genre: BookGenreEntity,
        now: Long,
    ): BookGenreEntity {
        getGenreByName(genre.name)?.let { existing ->
            if (existing.deletedAt != null) restoreGenre(existing.id, now)
            return existing.copy(deletedAt = null)
        }

        val row = genre.copy(updatedAt = now, deletedAt = null, dirty = true)
        insertGenre(row)
        return row
    }

    @Transaction
    suspend fun deleteGenre(
        id: String,
        now: Long,
    ) {
        clearGenreOfBooks(id, now)
        tombstoneGenre(id, now)
    }

    @Query("UPDATE book SET genreId = NULL, updatedAt = MAX(:now, updatedAt + 1), dirty = 1 WHERE genreId = :genreId")
    suspend fun clearGenreOfBooks(
        genreId: String,
        now: Long,
    )

    @Query(
        """
    UPDATE book_genres
    SET deletedAt = :now, updatedAt = MAX(:now, updatedAt + 1), dirty = 1
    WHERE id = :id AND deletedAt IS NULL
    """,
    )
    suspend fun tombstoneGenre(
        id: String,
        now: Long,
    )

    @Query(
        """
    UPDATE book_genres
    SET name = :name, isCustom = :isCustom, deletedAt = NULL, updatedAt = MAX(:now, updatedAt + 1), dirty = 1
    WHERE id = :id AND (name != :name OR isCustom != :isCustom OR deletedAt IS NOT NULL)
    """,
    )
    suspend fun updateGenreDetails(
        id: String,
        name: String,
        isCustom: Boolean,
        now: Long,
    )

    @Query("UPDATE book_genres SET name = :name, updatedAt = MAX(:now, updatedAt + 1), dirty = 1 WHERE id = :id")
    suspend fun renameGenre(
        id: String,
        name: String,
        now: Long,
    )

    @Query("UPDATE book SET genreId = :toId, updatedAt = MAX(:now, updatedAt + 1), dirty = 1 WHERE genreId = :fromId")
    suspend fun moveBooksToGenre(
        fromId: String,
        toId: String,
        now: Long,
    )

    @Query(
        """
    UPDATE book_genres
    SET isCustom = 1, updatedAt = MAX(:now, updatedAt + 1), dirty = 1
    WHERE id NOT IN (:predefinedIds) AND isCustom = 0
    """,
    )
    suspend fun markCustomGenres(
        predefinedIds: List<String>,
        now: Long,
    )

    @Transaction
    suspend fun syncBuiltInGenres(
        catalog: List<BookGenreEntity>,
        seedIds: Set<String>,
        now: Long,
    ) {
        for (genre in catalog) {
            val existing = getGenreById(genre.id)
            if (existing == null && genre.id !in seedIds) continue

            val duplicate = getGenreByName(genre.name)?.takeIf { it.id != genre.id }
            // Free the name first, because genre names are unique.
            duplicate?.let { renameGenre(it.id, "${it.name} (${it.id})", now) }

            if (existing == null) {
                insertGenre(genre.copy(updatedAt = now, deletedAt = null, dirty = true))
            } else {
                updateGenreDetails(genre.id, genre.name, isCustom = false, now = now)
            }

            duplicate?.let {
                moveBooksToGenre(fromId = it.id, toId = genre.id, now = now)
                tombstoneGenre(it.id, now)
            }
        }
        markCustomGenres(catalog.map { it.id }, now)
    }
}
