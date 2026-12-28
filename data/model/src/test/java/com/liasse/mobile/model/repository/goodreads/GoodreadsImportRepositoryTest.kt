package com.liasse.mobile.model.repository.goodreads

import android.content.Context
import android.net.Uri
import com.liasse.mobile.database.BookDao
import com.liasse.mobile.database.BookEntity
import com.liasse.mobile.database.LibraryBookRow
import com.liasse.mobile.model.stats.FakeTimeSource
import com.liasse.mobile.model.stats.millis
import io.mockk.coEvery
import io.mockk.coJustRun
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GoodreadsImportRepositoryTest {
    private val uri = mockk<Uri>()
    private val context = mockk<Context>()
    private val time = FakeTimeSource()
    private val saved = slot<List<BookEntity>>()
    private val dao = mockk<BookDao> {
        coEvery { getLibraryBooks() } returns emptyList()
        every { observeBookCount("reading") } returns flowOf(0)
        coJustRun { importBooks(capture(saved), any()) }
    }
    private val repository = GoodreadsImportRepository(context, dao, time, mockk(relaxed = true))

    @Test
    fun `finished book keeps its rating, dates, pages and genre`() = runTest {
        val result = import("7,Dune,Frank Herbert,read,4,412,2024/03/09,2024/01/01,\"sci, science-fiction\"")

        val book = saved.captured.single()
        assertEquals(GoodreadsImportResult.Imported(added = 1, alreadyInLibrary = 0, unreadable = 0), result)
        assertEquals("goodreads_7", book.id)
        assertEquals("already_read", book.status)
        assertEquals(4f, book.rating)
        assertEquals(millis(2024, 3, 9), book.finishedDate)
        assertEquals(412L, book.totalPages)
        assertEquals("science_fiction", book.genreId)
        coVerify { dao.importBooks(any(), time.now) }
    }

    @Test
    fun `only the latest currently reading book is put in progress`() = runTest {
        import(
            "1,Dune,Frank Herbert,currently-reading,0,412,,2024/01/01,",
            "2,Emma,Jane Austen,currently-reading,0,474,,2024/05/01,",
            "3,Ulysses,James Joyce,currently-reading,0,,,2024/06/01,",
        )

        assertEquals(mapOf("Dune" to "to_read", "Emma" to "reading", "Ulysses" to "to_read"), savedStatuses())
        assertEquals(millis(2024, 5, 1), saved.captured.single { it.title == "Emma" }.startedDate)
    }

    @Test
    fun `book already in progress in the app stays the only one`() = runTest {
        every { dao.observeBookCount("reading") } returns flowOf(1)

        import("1,Dune,Frank Herbert,currently-reading,0,412,,2024/01/01,")

        assertEquals(mapOf("Dune" to "to_read"), savedStatuses())
    }

    @Test
    fun `books already in the library are skipped`() = runTest {
        coEvery { dao.getLibraryBooks() } returns listOf(
            LibraryBookRow("goodreads_1", "Renamed by the reader", "Frank Herbert"),
            LibraryBookRow("b2", "a game of thrones", "George R.R. Martin"),
        )

        val result = import(
            "1,Dune,Frank Herbert,read,0,,,,",
            "2,\"A Game of Thrones (A Song of Ice and Fire, #1)\",George R.R. Martin,read,0,,,,",
            "3,Emma,Jane Austen,to-read,0,,,,",
            "4,Emma,Jane Austen,read,5,,,,",
        )

        assertEquals(GoodreadsImportResult.Imported(added = 1, alreadyInLibrary = 3, unreadable = 0), result)
        assertEquals(mapOf("Emma" to "already_read"), savedStatuses())
    }

    @Test
    fun `values the app does not accept are adjusted`() = runTest {
        import("1,${"x".repeat(200)},,read,0,0,,,")

        val book = saved.captured.single()
        assertEquals(120, book.title.length)
        assertEquals("Unknown author", book.author)
        assertNull(book.totalPages)
        assertNull(book.rating)
        assertNull(book.finishedDate)
    }

    @Test
    fun `other file changes nothing`() = runTest {
        givenFile("name,amount\nCoffee,3")

        assertEquals(GoodreadsImportResult.NotGoodreadsExport, repository.importBooks(uri))
        coVerify(exactly = 0) { dao.importBooks(any(), any()) }
    }

    private suspend fun import(vararg rows: String): GoodreadsImportResult {
        givenFile((listOf(HEADER) + rows).joinToString("\n"))
        return repository.importBooks(uri)
    }

    private fun givenFile(content: String) {
        every { context.contentResolver.openInputStream(uri) } returns content.byteInputStream()
    }

    private fun savedStatuses() = saved.captured.associate { it.title to it.status }

    private companion object {
        const val HEADER =
            "Book Id,Title,Author,Exclusive Shelf,My Rating,Number of Pages,Date Read,Date Added,Bookshelves"
    }
}
