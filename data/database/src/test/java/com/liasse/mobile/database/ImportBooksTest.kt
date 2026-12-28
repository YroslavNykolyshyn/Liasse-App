package com.liasse.mobile.database

import androidx.room.Room
import com.liasse.mobile.database.genre.BookGenreEntity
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
class ImportBooksTest {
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
    fun importedBooks_areMarkedForSync() = runBlocking {
        dao.importBooks(listOf(book("b1"), book("b2")), now = 100)

        assertEquals(2, dao.getLibraryBooks().size)
        val saved = requireNotNull(dao.getBookEntity("b1"))
        assertTrue(saved.dirty)
        assertEquals(100L, saved.updatedAt)
    }

    @Test
    fun importedBooks_useOnlyGenresThatExist() = runBlocking {
        dao.insertGenre(BookGenreEntity(id = "fantasy", name = "Fantasy", isCustom = false))
        dao.insertGenre(BookGenreEntity(id = "horror", name = "Horror", isCustom = false))
        dao.tombstoneGenre("horror", now = 50)

        dao.importBooks(
            listOf(
                book("b1", genreId = "fantasy"),
                book("b2", genreId = "horror"),
                book("b3", genreId = "missing"),
            ),
            now = 100,
        )

        assertEquals("fantasy", dao.getBookEntity("b1")?.genreId)
        assertNull(dao.getBookEntity("b2")?.genreId)
        assertNull(dao.getBookEntity("b3")?.genreId)
    }

    private fun book(
        id: String,
        genreId: String? = null,
    ) = BookEntity(id = id, title = id, author = "Author", status = "to_read", genreId = genreId)
}
