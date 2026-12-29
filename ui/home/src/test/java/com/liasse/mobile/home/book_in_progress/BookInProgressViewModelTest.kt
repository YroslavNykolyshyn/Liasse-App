package com.liasse.mobile.home.book_in_progress

import android.net.Uri
import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.core.navigation.ScanIsbn
import com.liasse.mobile.model.BookData
import com.liasse.mobile.model.BookGenre
import com.liasse.mobile.model.ReadingStatus
import com.liasse.mobile.model.image.CoverTooLargeException
import com.liasse.mobile.model.repository.IBookRepository
import com.liasse.mobile.sharedapp.logger.ILogger
import com.liasse.mobile.sharedapp.network.INetworkMonitor
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import io.mockk.verify
import io.mockk.verifyOrder
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import com.liasse.mobile.core.R as CoreR

@OptIn(ExperimentalCoroutinesApi::class)
class BookInProgressViewModelTest {
    private val bookRepository = mockk<IBookRepository>(relaxed = true)
    private val navigation = mockk<INavigation>(relaxed = true)
    private val logger = mockk<ILogger>(relaxed = true)
    private val networkMonitor = mockk<INetworkMonitor> {
        coEvery { isOnline() } returns true
    }

    private val book = BookData(
        id = BOOK_ID,
        title = "Dune",
        author = "Frank Herbert",
        genre = BookGenre(id = "sf", name = "Sci-fi"),
        status = ReadingStatus.READING,
        startedDate = 42L,
        coverPath = "/covers/dune.jpg",
        totalPages = 600,
        currentPage = 250,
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
        assertFalse(state.isLoading)
        assertEquals("Dune", state.bookInProgressItem.name)
        assertEquals("Frank Herbert", state.bookInProgressItem.author)
        assertEquals("600", state.bookInProgressItem.totalPages)
        assertEquals("/covers/dune.jpg", state.bookInProgressItem.coverPath)
        assertEquals(book.genre, state.bookInProgressItem.genre)
    }

    @Test
    fun `saving an edit keeps the book id and its other fields`() = runTest {
        val saved = slot<BookData>()
        coEvery { bookRepository.saveBook(capture(saved), any()) } returns Unit
        val viewModel = viewModel(BOOK_ID)

        viewModel.onAction(BookInProgressUIAction.OnTitleChanged("Dune Messiah "))
        viewModel.onAction(BookInProgressUIAction.OnAuthorChanged("F. Herbert"))
        viewModel.onAction(BookInProgressUIAction.OnSaveClicked)

        assertEquals(
            book.copy(title = "Dune Messiah", author = "F. Herbert"),
            saved.captured,
        )
        verify { navigation.goBack() }
    }

    @Test
    fun `lowering the page count below the current page clamps the progress`() = runTest {
        val saved = slot<BookData>()
        coEvery { bookRepository.saveBook(capture(saved), any()) } returns Unit
        val viewModel = viewModel(BOOK_ID)

        viewModel.onAction(BookInProgressUIAction.OnPageChanged("200"))
        viewModel.onAction(BookInProgressUIAction.OnSaveClicked)

        assertEquals(200L, saved.captured.totalPages)
        assertEquals(200L, saved.captured.currentPage)
    }

    @Test
    fun `a new cover is passed to the repository`() = runTest {
        val uri = mockk<Uri>()
        mockkStatic(Uri::class)
        every { Uri.parse(any()) } returns uri
        try {
            val viewModel = viewModel(BOOK_ID)

            viewModel.onAction(BookInProgressUIAction.OnCoverSelected(uri))
            viewModel.onAction(BookInProgressUIAction.OnSaveClicked)

            coVerify { bookRepository.saveBook(book, uri) }
        } finally {
            unmockkStatic(Uri::class)
        }
    }

    @Test
    fun `a cover that is too large is not selected and shows the message`() = runTest {
        val uri = mockk<Uri>()
        coEvery { bookRepository.isCoverTooLarge(uri) } returns true
        val viewModel = viewModel(BOOK_ID)

        viewModel.onAction(BookInProgressUIAction.OnCoverSelected(uri))

        assertTrue(viewModel.uiState.value.isCoverTooLarge)
        assertEquals(null, viewModel.uiState.value.bookInProgressItem.selectedCoverUri)

        viewModel.onAction(BookInProgressUIAction.OnCoverTooLargeShown)

        assertFalse(viewModel.uiState.value.isCoverTooLarge)
    }

    @Test
    fun `a cover refused while saving clears it and shows the message`() = runTest {
        val uri = mockk<Uri>()
        mockkStatic(Uri::class)
        every { Uri.parse(any()) } returns uri
        coEvery { bookRepository.saveBook(any(), any()) } throws CoverTooLargeException()
        try {
            val viewModel = viewModel(BOOK_ID)

            viewModel.onAction(BookInProgressUIAction.OnCoverSelected(uri))
            viewModel.onAction(BookInProgressUIAction.OnSaveClicked)

            assertTrue(viewModel.uiState.value.isCoverTooLarge)
            assertEquals(null, viewModel.uiState.value.bookInProgressItem.selectedCoverUri)
            verify(exactly = 0) { navigation.goBack() }
        } finally {
            unmockkStatic(Uri::class)
        }
    }

    @Test
    fun `an invalid edit is not saved`() = runTest {
        val viewModel = viewModel(BOOK_ID)

        viewModel.onAction(BookInProgressUIAction.OnTitleChanged(""))
        viewModel.onAction(BookInProgressUIAction.OnSaveClicked)

        assertTrue(viewModel.uiState.value.validationErrors.isNotEmpty())
        coVerify(exactly = 0) { bookRepository.saveBook(any(), any()) }
    }

    @Test
    fun `a missing book is never saved as a new one`() = runTest {
        coEvery { bookRepository.getBookById(BOOK_ID) } returns null
        val viewModel = viewModel(BOOK_ID)

        viewModel.onAction(BookInProgressUIAction.OnTitleChanged("Dune"))
        viewModel.onAction(BookInProgressUIAction.OnAuthorChanged("Frank Herbert"))
        viewModel.onAction(BookInProgressUIAction.OnPageChanged("600"))
        viewModel.onAction(BookInProgressUIAction.OnSaveClicked)

        coVerify(exactly = 0) { bookRepository.saveBook(any(), any()) }
    }

    @Test
    fun `adding a book creates a new reading book`() = runTest {
        val saved = slot<BookData>()
        coEvery { bookRepository.saveBook(capture(saved), any()) } returns Unit
        val viewModel = viewModel(null)

        assertFalse(viewModel.uiState.value.isEditing)
        viewModel.onAction(BookInProgressUIAction.OnTitleChanged("Dune"))
        viewModel.onAction(BookInProgressUIAction.OnAuthorChanged("Frank Herbert"))
        viewModel.onAction(BookInProgressUIAction.OnPageChanged("600"))
        viewModel.onAction(BookInProgressUIAction.OnSaveClicked)

        assertTrue(saved.captured.id != BOOK_ID)
        assertEquals(ReadingStatus.READING, saved.captured.status)
        coVerify(exactly = 0) { bookRepository.getBookById(any()) }
    }

    @Test
    fun `new book is not saved while another one is in progress`() = runTest {
        coEvery { bookRepository.observeBooksCount(ReadingStatus.READING) } returns flowOf(1)
        val viewModel = viewModel(null)

        viewModel.onAction(BookInProgressUIAction.OnTitleChanged("Dune"))
        viewModel.onAction(BookInProgressUIAction.OnAuthorChanged("Frank Herbert"))
        viewModel.onAction(BookInProgressUIAction.OnPageChanged("600"))
        viewModel.onAction(BookInProgressUIAction.OnSaveClicked)

        assertEquals(CoreR.string.error_book_in_progress_exists, viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isSaving)
        coVerify(exactly = 0) { bookRepository.saveBook(any(), any()) }
        verify(exactly = 0) { navigation.goBack() }
    }

    @Test
    fun `editing the book in progress is still saved`() = runTest {
        coEvery { bookRepository.observeBooksCount(ReadingStatus.READING) } returns flowOf(1)
        val viewModel = viewModel(BOOK_ID)

        viewModel.onAction(BookInProgressUIAction.OnSaveClicked)

        coVerify { bookRepository.saveBook(any(), any()) }
    }

    @Test
    fun `scanning an ISBN while online opens the scanner`() = runTest {
        val viewModel = viewModel(null)

        viewModel.onAction(BookInProgressUIAction.OnScanIsbnClicked)

        verify { navigation.replace(ScanIsbn(ReadingStatus.READING)) }
        assertFalse(viewModel.uiState.value.isOfflineDialogVisible)
    }

    @Test
    fun `scanning an ISBN while offline shows the offline dialog instead`() = runTest {
        coEvery { networkMonitor.isOnline() } returns false
        val viewModel = viewModel(null)

        viewModel.onAction(BookInProgressUIAction.OnScanIsbnClicked)

        verify(exactly = 0) { navigation.replace(any()) }
        assertTrue(viewModel.uiState.value.isOfflineDialogVisible)

        viewModel.onAction(BookInProgressUIAction.OnDismissOfflineDialog)

        assertFalse(viewModel.uiState.value.isOfflineDialogVisible)
    }

    @Test
    fun `the form stays locked until the save is done`() = runTest {
        val saved = CompletableDeferred<Unit>()
        coEvery { bookRepository.saveBook(any(), any()) } coAnswers { saved.await() }
        val viewModel = viewModel(BOOK_ID)

        viewModel.onAction(BookInProgressUIAction.OnSaveClicked)
        viewModel.onAction(BookInProgressUIAction.OnSaveClicked)

        assertTrue(viewModel.uiState.value.isSaving)
        verify { navigation.setLocked(true) }
        verify(exactly = 0) { navigation.goBack() }

        saved.complete(Unit)

        verifyOrder {
            navigation.setLocked(false)
            navigation.goBack()
        }
        coVerify(exactly = 1) { bookRepository.saveBook(any(), any()) }
    }

    @Test
    fun `a failed save keeps the form open and shows an error`() = runTest {
        coEvery { bookRepository.saveBook(any(), any()) } throws IOException("disk full")
        val viewModel = viewModel(BOOK_ID)

        viewModel.onAction(BookInProgressUIAction.OnTitleChanged("New title"))
        viewModel.onAction(BookInProgressUIAction.OnSaveClicked)

        val state = viewModel.uiState.value
        assertFalse(state.isSaving)
        assertEquals(CoreR.string.error_save_changes, state.error)
        assertEquals("New title", state.bookInProgressItem.name)
        verify { navigation.setLocked(false) }
        verify(exactly = 0) { navigation.goBack() }
    }

    @Test
    fun `a failed load can be retried`() = runTest {
        coEvery { bookRepository.getBookById(BOOK_ID) } throws IOException("disk error") andThen book
        val viewModel = viewModel(BOOK_ID)

        assertTrue(viewModel.uiState.value.isLoadFailed)

        viewModel.onAction(BookInProgressUIAction.OnRetry)

        assertFalse(viewModel.uiState.value.isLoadFailed)
        assertEquals(book.title, viewModel.uiState.value.bookInProgressItem.name)
    }

    private fun viewModel(bookId: String?) =
        BookInProgressViewModel(bookId, navigation, bookRepository, networkMonitor, logger)

    private companion object {
        const val BOOK_ID = "book-1"
    }
}
