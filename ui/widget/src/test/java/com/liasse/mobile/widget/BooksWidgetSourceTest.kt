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
    private val repository = mockk<IBookRepository> {
        every { observeBooks(ReadingStatus.READING) } returns reading
    }
    private val source = BooksWidgetSource(repository)
    private val book = BookData(id = "1", title = "Dune", author = "Frank Herbert")

    @Test
    fun `no book in progress gives an empty widget`() = runTest {
        assertNull(source.observe().first().current)
    }

    @Test
    fun `current book keeps its progress`() = runTest {
        reading.value = listOf(book.copy(currentPage = 50, totalPages = 200))

        val current = checkNotNull(source.observe().first().current)

        assertEquals("Dune", current.title)
        assertEquals(0.25f, current.progress)
        assertEquals(25, current.percent)
    }

    @Test
    fun `progress stays between empty and full`() {
        assertEquals(0f, book.toWidgetBook().progress)
        assertEquals(1f, book.copy(currentPage = 300, totalPages = 200).toWidgetBook().progress)
    }

    @Test
    fun `cover is sampled down but not below the target width`() {
        assertEquals(1, coverSampleSize(width = 100, targetWidth = 160))
        assertEquals(4, coverSampleSize(width = 1024, targetWidth = 160))
    }
}
