package com.liasse.mobile.home.book_to_read

import android.net.Uri
import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.core.navigation.ScanIsbn
import com.liasse.mobile.model.BookData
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
class BookToReadViewModelTest {
    private val bookRepository = mockk<IBookRepository>(relaxed = true)
    private val navigation = mockk<INavigation>(relaxed = true)
    private val logger = mockk<ILogger>(relaxed = true)
    private val networkMonitor = mockk<INetworkMonitor> {
        coEvery { isOnline() } returns true
    }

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
    fun `a cover that is too large is not selected and shows the message`() = runTest {
        val uri = mockk<Uri>()
        coEvery { bookRepository.isCoverTooLarge(uri) } returns true
        val viewModel = viewModel(BOOK_ID)

        viewModel.onAction(BookToReadUIAction.OnCoverSelected(uri))

        assertTrue(viewModel.uiState.value.isCoverTooLarge)
        assertEquals(null, viewModel.uiState.value.bookToReadItem.selectedCoverUri)

        viewModel.onAction(BookToReadUIAction.OnCoverTooLargeShown)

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

            viewModel.onAction(BookToReadUIAction.OnCoverSelected(uri))
            viewModel.onAction(BookToReadUIAction.OnSaveClicked)

            assertTrue(viewModel.uiState.value.isCoverTooLarge)
            assertEquals(null, viewModel.uiState.value.bookToReadItem.selectedCoverUri)
            verify(exactly = 0) { navigation.goBack() }
        } finally {
            unmockkStatic(Uri::class)
        }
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

    @Test
    fun `scanning an ISBN while online opens the scanner`() = runTest {
        val viewModel = viewModel(null)

        viewModel.onAction(BookToReadUIAction.OnScanIsbnClicked)

        verify { navigation.replace(ScanIsbn(ReadingStatus.TO_READ)) }
        assertFalse(viewModel.uiState.value.isOfflineDialogVisible)
    }

    @Test
    fun `scanning an ISBN while offline shows the offline dialog instead`() = runTest {
        coEvery { networkMonitor.isOnline() } returns false
        val viewModel = viewModel(null)

        viewModel.onAction(BookToReadUIAction.OnScanIsbnClicked)

        verify(exactly = 0) { navigation.replace(any()) }
        assertTrue(viewModel.uiState.value.isOfflineDialogVisible)

        viewModel.onAction(BookToReadUIAction.OnDismissOfflineDialog)

        assertFalse(viewModel.uiState.value.isOfflineDialogVisible)
    }

    @Test
    fun `the form stays locked until the save is done`() = runTest {
        val saved = CompletableDeferred<Unit>()
        coEvery { bookRepository.saveBook(any(), any()) } coAnswers { saved.await() }
        val viewModel = viewModel(BOOK_ID)

        viewModel.onAction(BookToReadUIAction.OnSaveClicked)
        viewModel.onAction(BookToReadUIAction.OnSaveClicked)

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

        viewModel.onAction(BookToReadUIAction.OnTitleChanged("New title"))
        viewModel.onAction(BookToReadUIAction.OnSaveClicked)

        val state = viewModel.uiState.value
        assertFalse(state.isSaving)
        assertEquals(CoreR.string.error_save_changes, state.error)
        assertEquals("New title", state.bookToReadItem.name)
        verify { navigation.setLocked(false) }
        verify(exactly = 0) { navigation.goBack() }
    }

    @Test
    fun `a failed load can be retried`() = runTest {
        coEvery { bookRepository.getBookById(BOOK_ID) } throws IOException("disk error") andThen book
        val viewModel = viewModel(BOOK_ID)

        assertTrue(viewModel.uiState.value.isLoadFailed)

        viewModel.onAction(BookToReadUIAction.OnRetry)

        assertFalse(viewModel.uiState.value.isLoadFailed)
        assertEquals(book.title, viewModel.uiState.value.bookToReadItem.name)
    }

    private fun viewModel(bookId: String?) =
        BookToReadViewModel(bookId, navigation, bookRepository, networkMonitor, logger)

    private companion object {
        const val BOOK_ID = "book-1"
    }
}
