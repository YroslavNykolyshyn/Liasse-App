package com.liasse.mobile.home.book_to_read

import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.model.BookData
import com.liasse.mobile.model.ReadingStatus
import com.liasse.mobile.model.repository.IBookRepository
import com.liasse.mobile.sharedapp.logger.ILogger
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BookToReadViewModelTest {
    private val bookRepository = mockk<IBookRepository>(relaxed = true)
    private val navigation = mockk<INavigation>(relaxed = true)
    private val logger = mockk<ILogger>(relaxed = true)

    private val book = BookData(
        id = BOOK_ID,
        title = "Middlemarch",
        author = "George Eliot",
        status = ReadingStatus.TO_READ,
        coverPath = "/covers/middlemarch.jpg",
        totalPages = 880,
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        coEvery { bookRepository.getBookById(BOOK_ID) } returns book
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `editing loads the book into the form`() = runTest {
        val state = viewModel(BOOK_ID).uiState.value

        assertTrue(state.isEditing)
        assertEquals("Middlemarch", state.bookToReadItem.name)
        assertEquals("George Eliot", state.bookToReadItem.author)
        assertEquals("880", state.bookToReadItem.totalPages)
        assertEquals("/covers/middlemarch.jpg", state.bookToReadItem.coverPath)
    }

    @Test
    fun `saving an edit updates the same book`() = runTest {
        val saved = slot<BookData>()
        coEvery { bookRepository.saveBook(capture(saved), any()) } returns Unit
        val viewModel = viewModel(BOOK_ID)

        viewModel.onAction(BookToReadUIAction.OnPageChanged("900"))
        viewModel.onAction(BookToReadUIAction.OnSaveClicked)

        assertEquals(book.copy(totalPages = 900), saved.captured)
        verify { navigation.goBack() }
    }

    @Test
    fun `a missing book is never saved as a new one`() = runTest {
        coEvery { bookRepository.getBookById(BOOK_ID) } returns null
        val viewModel = viewModel(BOOK_ID)

        viewModel.onAction(BookToReadUIAction.OnTitleChanged("Middlemarch"))
        viewModel.onAction(BookToReadUIAction.OnAuthorChanged("George Eliot"))
        viewModel.onAction(BookToReadUIAction.OnPageChanged("880"))
        viewModel.onAction(BookToReadUIAction.OnSaveClicked)

        coVerify(exactly = 0) { bookRepository.saveBook(any(), any()) }
    }

    private fun viewModel(bookId: String?) =
        BookToReadViewModel(bookId, navigation, bookRepository, logger)

    private companion object {
        const val BOOK_ID = "book-1"
    }
}
