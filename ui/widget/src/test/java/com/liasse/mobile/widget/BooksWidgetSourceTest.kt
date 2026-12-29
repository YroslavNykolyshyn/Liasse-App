package com.liasse.mobile.widget

import com.liasse.mobile.model.BookData
import com.liasse.mobile.model.ReadingStatus
import com.liasse.mobile.model.repository.IBookRepository
import com.liasse.mobile.widget.books.BooksWidgetSource
import com.liasse.mobile.widget.books.toWidgetBook
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BooksWidgetSourceTest {
    private val reading = MutableStateFlow(emptyList<BookData>())
    private val toRead = MutableStateFlow(emptyList<BookData>())
    private val repository = mockk<IBookRepository> {
        every { observeBooks(ReadingStatus.READING) } returns reading
        every { observeBooks(ReadingStatus.TO_READ) } returns toRead
    }
    private val source = BooksWidgetSource(repository)

    @Test
    fun `no books gives an empty widget`() = runTest {
        val state = source.observe().first()

        assertNull(state.current)
        assertEquals(0, state.shelfCount)
    }

    @Test
    fun `current book keeps its progress`() = runTest {
        reading.value = listOf(book("1").copy(currentPage = 50, totalPages = 200))

        val current = checkNotNull(source.observe().first().current)

        assertEquals("1", current.id)
        assertEquals(0.25f, current.progress)
    }

    @Test
    fun `a long shelf is cut but its full size is kept`() = runTest {
        toRead.value = List(25) { book("$it") }

        val state = source.observe().first()

        assertEquals(BooksWidgetSource.MAX_SHELF_BOOKS, state.shelf.size)
        assertEquals(25, state.shelfCount)
    }

    @Test
    fun `progress stays between empty and full`() {
        assertEquals(0f, book("1").toWidgetBook().progress)
        assertEquals(1f, book("1").copy(currentPage = 300, totalPages = 200).toWidgetBook().progress)
    }

    @Test
    fun `cover is sampled down but not below the target width`() {
        assertEquals(1, coverSampleSize(width = 100, targetWidth = 160))
        assertEquals(4, coverSampleSize(width = 1024, targetWidth = 160))
    }

    private fun book(id: String) = BookData(id = id, title = "Title $id", author = "Author")
}
