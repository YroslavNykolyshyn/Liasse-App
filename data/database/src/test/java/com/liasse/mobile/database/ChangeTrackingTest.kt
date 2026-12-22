package com.liasse.mobile.database

import androidx.room.Room
import com.liasse.mobile.database.genre.BookGenreEntity
import com.liasse.mobile.database.session.ReadingSessionEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ChangeTrackingTest {
    private lateinit var db: BookDatabase
    private lateinit var dao: BookDao

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), BookDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.bookDao()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun saveBook_marksDirtyAndStampsTime() = runBlocking {
        dao.saveBook(book(), now = 100)

        val saved = requireNotNull(dao.getBookEntity("b1"))
        assertTrue(saved.dirty)
        assertEquals(100L, saved.updatedAt)
    }

    @Test
    fun localWrites_whenTheClockGoesBack_stillGetALaterTime() = runBlocking {
        dao.saveBook(book(totalPages = 50), now = 1_000)

        dao.toggleFavorite("b1", now = 500)
        assertEquals(1_001L, dao.getBookEntity("b1")?.updatedAt)

        dao.saveBook(requireNotNull(dao.getBookEntity("b1")).copy(title = "Edited"), now = 400)
        assertEquals(1_002L, dao.getBookEntity("b1")?.updatedAt)

        dao.changeCurrentPage("b1", delta = 5, now = 2_000)
        assertEquals(2_000L, dao.getBookEntity("b1")?.updatedAt)
    }

    @Test
    fun localWrites_markDirty() = runBlocking {
        dao.saveBook(book(totalPages = 50), now = 100)

        markAllClean()
        dao.toggleFavorite("b1", now = 200)
        assertChanged("b1", at = 200)
        assertEquals(true, dao.getBookEntity("b1")?.favorite)

        markAllClean()
        dao.markAsReading("b1", "reading", now = 300)
        assertChanged("b1", at = 300)
        assertEquals(300L, dao.getBookEntity("b1")?.startedDate)

        markAllClean()
        dao.changeCurrentPage("b1", delta = 5, now = 400)
        assertChanged("b1", at = 400)

        markAllClean()
        dao.setCurrentPageClamped("b1", page = 80, now = 500)
        assertChanged("b1", at = 500)
        assertEquals(50L, dao.getBookEntity("b1")?.currentPage)

        markAllClean()
        dao.moveToShelf("b1", "to_read", now = 600)
        assertChanged("b1", at = 600)
    }

    @Test
    fun deleteBook_tombstonesBookAndSessions() = runBlocking {
        dao.saveBook(book(coverPath = "/covers/a.jpg"), now = 100)
        db.readingSessionDao().insert(session())

        dao.deleteBook("b1", now = 200)

        assertNull(dao.getBookById("b1"))
        assertTrue(dao.observeBooksByStatus("to_read").first().isEmpty())
        assertEquals(0, dao.observeBookCount("to_read").first())
        assertNull(db.readingSessionDao().getActive())

        val tombstone = requireNotNull(dao.getBookEntity("b1"))
        assertEquals(200L, tombstone.deletedAt)
        assertNull(tombstone.coverPath)
        assertTrue(tombstone.dirty)
    }

    @Test
    fun saveBook_bringsBackDeletedBook() = runBlocking {
        dao.saveBook(book(), now = 100)
        dao.deleteBook("b1", now = 200)

        dao.saveBook(book(), now = 300)

        val book = requireNotNull(dao.getBookById("b1")).book
        assertNull(book.deletedAt)
        assertEquals(300L, book.updatedAt)
    }

    @Test
    fun updateBook_ignoresDeletedBook() = runBlocking {
        dao.saveBook(book(), now = 100)
        dao.deleteBook("b1", now = 200)

        dao.updateBook(book(title = "Changed"), now = 300)

        assertEquals(200L, dao.getBookEntity("b1")?.deletedAt)
        assertEquals("Dune", dao.getBookEntity("b1")?.title)
    }

    @Test
    fun finishBook_endsActiveSessionOfThatBookAtLastPage() = runBlocking {
        dao.saveBook(book(totalPages = 300), now = 100)
        db.readingSessionDao().insert(session())

        dao.finishBook(
            book(totalPages = 300).copy(status = "already_read", currentPage = 300, finishedDate = 400),
            now = 400,
        )

        val session = requireNotNull(db.syncDao().getSession("s1"))
        assertEquals(400L, session.endedAt)
        assertEquals(300L, session.endPage)
        assertTrue(session.dirty)
        assertNull(db.readingSessionDao().getActive())
    }

    @Test
    fun saveBook_keepsRemoteCoverOnlyWhileLocalCoverIsUnchanged() = runBlocking {
        dao.upsertBook(book(coverPath = "/covers/a.jpg").copy(coverObjectPath = "u/b1/a.jpg"))

        dao.saveBook(book(title = "Dune Messiah", coverPath = "/covers/a.jpg"), now = 100)
        assertEquals("u/b1/a.jpg", dao.getBookEntity("b1")?.coverObjectPath)

        dao.saveBook(book(coverPath = "/covers/b.jpg"), now = 200)
        assertNull(dao.getBookEntity("b1")?.coverObjectPath)
    }

    @Test
    fun savingAnEdit_keepsTheProgressChangedMeanwhile() = runBlocking {
        dao.saveBook(book(coverPath = "synced.jpg", totalPages = 300).copy(status = "reading"), now = 100)
        dao.setCurrentPageClamped("b1", page = 80, now = 200)
        dao.toggleFavorite("b1", now = 300)
        val staleEdit = book(title = "Edited", coverPath = "old.jpg", totalPages = 300).copy(currentPage = 10)

        dao.insertBookEnsuringGenre(staleEdit, genre = null, now = 400, keepCover = true)

        val saved = requireNotNull(dao.getBookEntity("b1"))
        assertEquals("Edited", saved.title)
        assertEquals(80L, saved.currentPage)
        assertEquals("reading", saved.status)
        assertEquals(true, saved.favorite)
        assertEquals("synced.jpg", saved.coverPath)
    }

    @Test
    fun savingAnEdit_withFewerPages_clampsTheSavedProgress() = runBlocking {
        dao.saveBook(book(totalPages = 300), now = 100)
        dao.setCurrentPageClamped("b1", page = 250, now = 200)

        dao.insertBookEnsuringGenre(book(coverPath = "new.jpg", totalPages = 200), genre = null, now = 300)

        assertEquals(200L, dao.getBookEntity("b1")?.currentPage)
        assertEquals("new.jpg", dao.getBookEntity("b1")?.coverPath)
    }

    @Test
    fun deleteGenre_tombstonesGenreAndClearsItFromBooks() = runBlocking {
        dao.insertBookEnsuringGenre(book(), genre("poetry", "Poetry", isCustom = true), now = 100)
        markAllClean()

        dao.deleteGenre("poetry", now = 200)

        assertTrue(db.bookGenreDao().observeGenres().first().isEmpty())
        assertEquals(200L, dao.getGenreById("poetry")?.deletedAt)
        val book = requireNotNull(dao.getBookEntity("b1"))
        assertNull(book.genreId)
        assertChanged("b1", at = 200)
    }

    @Test
    fun addCustomGenre_restoresDeletedGenreWithSameName() = runBlocking {
        dao.addCustomGenre(genre("g1", "Poetry", isCustom = true), now = 100)
        dao.deleteGenre("g1", now = 200)

        val added = dao.addCustomGenre(genre("g2", "poetry", isCustom = true), now = 300)

        assertEquals("g1", added.id)
        assertNull(dao.getGenreById("g2"))
        val restored = requireNotNull(dao.getGenreById("g1"))
        assertNull(restored.deletedAt)
        assertEquals(300L, restored.updatedAt)
        assertTrue(restored.dirty)
    }

    @Test
    fun addCustomGenre_returnsExistingGenreWithSameName() = runBlocking {
        dao.addCustomGenre(genre("g1", "Poetry", isCustom = true), now = 100)

        val added = dao.addCustomGenre(genre("g2", "Poetry", isCustom = true), now = 200)

        assertEquals("g1", added.id)
        assertEquals(1, db.bookGenreDao().observeGenres().first().size)
    }

    @Test
    fun insertBookEnsuringGenre_restoresDeletedGenre() = runBlocking {
        dao.addCustomGenre(genre("g1", "Poetry", isCustom = true), now = 100)
        dao.deleteGenre("g1", now = 200)

        dao.insertBookEnsuringGenre(book(), genre("g1", "Poetry", isCustom = true), now = 300)

        assertEquals("g1", dao.getBookById("b1")?.genre?.id)
        assertNull(dao.getGenreById("g1")?.deletedAt)
    }

    @Test
    fun syncBuiltInGenres_doesNotMarkUnchangedRowsDirty() = runBlocking {
        val catalog = listOf(genre("fantasy", "Fantasy"), genre("fiction", "Fiction"))
        val seedIds = setOf("fantasy", "fiction")

        dao.syncBuiltInGenres(catalog, seedIds, now = 100)
        markAllClean()
        dao.syncBuiltInGenres(catalog, seedIds, now = 200)

        assertTrue(db.bookGenreDao().observeGenres().first().none { it.dirty })
    }

    @Test
    fun syncBuiltInGenres_mergesUserGenreWithBuiltInName() = runBlocking {
        dao.insertBookEnsuringGenre(book(), genre("custom-1", "Fantasy", isCustom = true), now = 100)

        dao.syncBuiltInGenres(listOf(genre("fantasy", "Fantasy")), setOf("fantasy"), now = 200)

        assertEquals("fantasy", dao.getBookEntity("b1")?.genreId)
        val duplicate = requireNotNull(dao.getGenreById("custom-1"))
        assertEquals(200L, duplicate.deletedAt)
        assertEquals(listOf("fantasy"), db.bookGenreDao().observeGenres().first().map { it.id })
    }

    @Test
    fun finishActive_marksSessionDirty() = runBlocking {
        dao.saveBook(book(), now = 100)
        db.readingSessionDao().insert(session())
        markAllClean()

        db.readingSessionDao().finishActive(now = 500)

        val row = db.query("SELECT endedAt, updatedAt, dirty FROM reading_session", null).use {
            it.moveToFirst()
            Triple(it.getLong(0), it.getLong(1), it.getInt(2))
        }
        assertEquals(Triple(500L, 500L, 1), row)
    }

    private fun book(
        title: String = "Dune",
        coverPath: String? = null,
        totalPages: Long? = null,
    ) = BookEntity(
        id = "b1",
        title = title,
        author = "Frank Herbert",
        status = "to_read",
        coverPath = coverPath,
        totalPages = totalPages,
    )

    private fun genre(
        id: String,
        name: String,
        isCustom: Boolean = false,
    ) = BookGenreEntity(id = id, name = name, isCustom = isCustom)

    private fun session() = ReadingSessionEntity(
        id = "s1",
        bookId = "b1",
        startedAt = 100,
        startPage = 0,
        updatedAt = 100,
    )

    private fun markAllClean() {
        for (table in listOf("book", "book_genres", "reading_session")) {
            db.openHelper.writableDatabase.execSQL("UPDATE $table SET dirty = 0")
        }
    }

    private suspend fun assertChanged(
        bookId: String,
        at: Long,
    ) {
        val book = requireNotNull(dao.getBookEntity(bookId))
        assertTrue("book should be dirty", book.dirty)
        assertEquals(at, book.updatedAt)
    }
}
