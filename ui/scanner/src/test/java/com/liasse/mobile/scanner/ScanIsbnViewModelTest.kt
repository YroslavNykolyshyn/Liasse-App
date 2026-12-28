package com.liasse.mobile.scanner

import com.liasse.mobile.core.navigation.AddBookToRead
import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.core.utils.BookValidationError
import com.liasse.mobile.model.BookData
import com.liasse.mobile.model.ReadingStatus
import com.liasse.mobile.model.isbn.IsbnBook
import com.liasse.mobile.model.repository.IBookRepository
import com.liasse.mobile.model.repository.isbn.IIsbnBookRepository
import com.liasse.mobile.model.time.ITimeSource
import com.liasse.mobile.sharedapp.logger.ILogger
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class ScanIsbnViewModelTest {
    private val isbnBookRepository = mockk<IIsbnBookRepository>()
    private val bookRepository = mockk<IBookRepository>(relaxed = true)
    private val navigation = mockk<INavigation>(relaxed = true)
    private val time = mockk<ITimeSource> { every { nowMillis() } returns 1_000L }
    private val logger = mockk<ILogger>(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `barcodes are ignored until the camera permission is granted`() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(ScanIsbnUIAction.OnBarcodeDetected(VALID_ISBN))

        assertEquals(ScanPhase.Scanning, viewModel.uiState.value.phase)
        coVerify(exactly = 0) { isbnBookRepository.findByIsbn(any()) }
    }

    @Test
    fun `valid barcode starts a single lookup and stops scanning`() = runTest {
        val pending = CompletableDeferred<Result<List<IsbnBook>>>()
        coEvery { isbnBookRepository.findByIsbn(any()) } coAnswers { pending.await() }
        val viewModel = grantedViewModel()

        viewModel.onAction(ScanIsbnUIAction.OnBarcodeDetected(VALID_ISBN))
        viewModel.onAction(ScanIsbnUIAction.OnBarcodeDetected(VALID_ISBN))

        assertEquals(ScanPhase.Loading(VALID_ISBN), viewModel.uiState.value.phase)
        assertFalse(viewModel.uiState.value.isCameraActive)
        coVerify(exactly = 1) { isbnBookRepository.findByIsbn(any()) }
    }

    @Test
    fun `non ISBN barcode shows a hint and keeps scanning`() = runTest {
        val viewModel = grantedViewModel()

        viewModel.onAction(ScanIsbnUIAction.OnBarcodeDetected("4006381333931"))

        assertEquals(ScanPhase.Scanning, viewModel.uiState.value.phase)
        assertEquals(ScanHint.NOT_AN_ISBN, viewModel.uiState.value.scanHint)
    }

    @Test
    fun `results are shown when books are found`() = runTest {
        coEvery { isbnBookRepository.findByIsbn(any()) } returns Result.success(listOf(isbnBook()))
        val viewModel = grantedViewModel()

        viewModel.onAction(ScanIsbnUIAction.OnBarcodeDetected(VALID_ISBN))

        val phase = viewModel.uiState.value.phase as ScanPhase.Results
        assertEquals(listOf("book"), phase.books.map { it.id })
        assertEquals("Ann, Bob", phase.books.single().authors)
    }

    @Test
    fun `empty state when nothing is found`() = runTest {
        coEvery { isbnBookRepository.findByIsbn(any()) } returns Result.success(emptyList())
        val viewModel = grantedViewModel()

        viewModel.onAction(ScanIsbnUIAction.OnBarcodeDetected(VALID_ISBN))

        assertEquals(ScanPhase.Empty(VALID_ISBN), viewModel.uiState.value.phase)
    }

    @Test
    fun `error state and retry`() = runTest {
        coEvery { isbnBookRepository.findByIsbn(any()) } returns Result.failure(IOException())
        val viewModel = grantedViewModel()
        viewModel.onAction(ScanIsbnUIAction.OnBarcodeDetected(VALID_ISBN))
        assertEquals(ScanPhase.Error(VALID_ISBN), viewModel.uiState.value.phase)

        coEvery { isbnBookRepository.findByIsbn(any()) } returns Result.success(listOf(isbnBook()))
        viewModel.onAction(ScanIsbnUIAction.OnRetryClicked)

        assertTrue(viewModel.uiState.value.phase is ScanPhase.Results)
    }

    @Test
    fun `invalid manual ISBN shows an error`() = runTest {
        val viewModel = grantedViewModel()

        viewModel.onAction(ScanIsbnUIAction.OnEnterIsbnClicked)
        viewModel.onAction(ScanIsbnUIAction.OnManualIsbnChanged("9780306406158"))
        viewModel.onAction(ScanIsbnUIAction.OnManualIsbnSubmitted)

        assertEquals(IsbnInputError.INVALID_CHECKSUM, viewModel.uiState.value.manualEntry?.error)
        coVerify(exactly = 0) { isbnBookRepository.findByIsbn(any()) }
    }

    @Test
    fun `valid manual ISBN-10 starts a lookup`() = runTest {
        coEvery { isbnBookRepository.findByIsbn(any()) } returns Result.success(emptyList())
        val viewModel = grantedViewModel()

        viewModel.onAction(ScanIsbnUIAction.OnEnterIsbnClicked)
        viewModel.onAction(ScanIsbnUIAction.OnManualIsbnChanged("0-306-40615-2"))
        viewModel.onAction(ScanIsbnUIAction.OnManualIsbnSubmitted)

        assertNull(viewModel.uiState.value.manualEntry)
        assertEquals(ScanPhase.Empty(VALID_ISBN), viewModel.uiState.value.phase)
    }

    @Test
    fun `confirmed book is saved with the entry status through the book repository`() = runTest {
        coEvery { isbnBookRepository.findByIsbn(any()) } returns Result.success(listOf(isbnBook()))
        val saved = slot<BookData>()
        coEvery { bookRepository.addRecommendedBook(capture(saved), any()) } returns Unit
        val viewModel = grantedViewModel(ReadingStatus.READING)
        viewModel.onAction(ScanIsbnUIAction.OnBarcodeDetected(VALID_ISBN))

        viewModel.onAction(ScanIsbnUIAction.OnBookSelected("book"))
        viewModel.onAction(ScanIsbnUIAction.OnConfirmAddClicked)

        assertEquals(ScanPhase.Success("Title", ReadingStatus.READING), viewModel.uiState.value.phase)
        assertEquals(ReadingStatus.READING, saved.captured.status)
        assertEquals(1_000L, saved.captured.startedDate)
        coVerify { bookRepository.addRecommendedBook(any(), "https://cover") }
    }

    @Test
    fun `failed save keeps the selection with an error`() = runTest {
        coEvery { isbnBookRepository.findByIsbn(any()) } returns Result.success(listOf(isbnBook()))
        coEvery { bookRepository.addRecommendedBook(any(), any()) } throws IOException()
        val viewModel = grantedViewModel()
        viewModel.onAction(ScanIsbnUIAction.OnBarcodeDetected(VALID_ISBN))
        viewModel.onAction(ScanIsbnUIAction.OnBookSelected("book"))

        viewModel.onAction(ScanIsbnUIAction.OnConfirmAddClicked)

        val selection = (viewModel.uiState.value.phase as ScanPhase.Results).selection!!
        assertTrue(selection.hasSaveError)
        assertFalse(selection.isSaving)
    }

    @Test
    fun `selection is prefilled with the page count from the metadata`() = runTest {
        val viewModel = resultsViewModel(isbnBook())

        viewModel.onAction(ScanIsbnUIAction.OnBookSelected("book"))

        val selection = selection(viewModel)
        assertEquals("300", selection.totalPages)
        assertFalse(selection.isPageCountMissing)
    }

    @Test
    fun `book without page count is not saved until pages are entered`() = runTest {
        val viewModel = resultsViewModel(isbnBook(pageCount = null))
        viewModel.onAction(ScanIsbnUIAction.OnBookSelected("book"))

        viewModel.onAction(ScanIsbnUIAction.OnConfirmAddClicked)

        val selection = selection(viewModel)
        assertTrue(selection.isPageCountMissing)
        assertEquals(setOf(BookValidationError.INVALID_TOTAL_PAGES), selection.validationErrors)
        coVerify(exactly = 0) { bookRepository.addRecommendedBook(any(), any()) }
    }

    @Test
    fun `manually entered page count is validated and saved`() = runTest {
        val saved = slot<BookData>()
        coEvery { bookRepository.addRecommendedBook(capture(saved), any()) } returns Unit
        val viewModel = resultsViewModel(isbnBook(pageCount = null))
        viewModel.onAction(ScanIsbnUIAction.OnBookSelected("book"))

        viewModel.onAction(ScanIsbnUIAction.OnTotalPagesChanged("0"))
        assertEquals(setOf(BookValidationError.INVALID_TOTAL_PAGES), selection(viewModel).validationErrors)

        viewModel.onAction(ScanIsbnUIAction.OnTotalPagesChanged("2a41"))
        assertTrue(selection(viewModel).validationErrors.isEmpty())
        viewModel.onAction(ScanIsbnUIAction.OnConfirmAddClicked)

        assertTrue(viewModel.uiState.value.phase is ScanPhase.Success)
        assertEquals(241L, saved.captured.totalPages)
    }

    @Test
    fun `scan again returns to the scanner`() = runTest {
        coEvery { isbnBookRepository.findByIsbn(any()) } returns Result.success(emptyList())
        val viewModel = grantedViewModel()
        viewModel.onAction(ScanIsbnUIAction.OnBarcodeDetected(VALID_ISBN))

        viewModel.onAction(ScanIsbnUIAction.OnScanAgainClicked)

        assertEquals(ScanPhase.Scanning, viewModel.uiState.value.phase)
        assertTrue(viewModel.uiState.value.isCameraActive)
    }

    @Test
    fun `another book cannot be scanned after adding a book in progress`() = runTest {
        val viewModel = savedBookViewModel(ReadingStatus.READING)

        viewModel.onAction(ScanIsbnUIAction.OnScanAgainClicked)

        assertEquals(ScanPhase.Success("Title", ReadingStatus.READING), viewModel.uiState.value.phase)
    }

    @Test
    fun `scanned book is not saved while another one is in progress`() = runTest {
        coEvery { bookRepository.observeBooksCount(ReadingStatus.READING) } returns flowOf(1)

        val viewModel = savedBookViewModel(ReadingStatus.READING)

        val selection = selection(viewModel)
        assertTrue(selection.hasBookInProgressError)
        assertFalse(selection.isSaving)
        coVerify(exactly = 0) { bookRepository.addRecommendedBook(any(), any()) }
    }

    @Test
    fun `book to read is saved while another one is in progress`() = runTest {
        coEvery { bookRepository.observeBooksCount(ReadingStatus.READING) } returns flowOf(1)

        val viewModel = savedBookViewModel(ReadingStatus.TO_READ)

        assertEquals(ScanPhase.Success("Title", ReadingStatus.TO_READ), viewModel.uiState.value.phase)
    }

    @Test
    fun `another book can be scanned after adding a book to read`() = runTest {
        val viewModel = savedBookViewModel(ReadingStatus.TO_READ)

        viewModel.onAction(ScanIsbnUIAction.OnScanAgainClicked)

        assertEquals(ScanPhase.Scanning, viewModel.uiState.value.phase)
    }

    @Test
    fun `permission denied without asking again is permanent`() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(ScanIsbnUIAction.OnCameraPermissionResult(isGranted = false, canAskAgain = false))

        assertEquals(CameraPermission.PERMANENTLY_DENIED, viewModel.uiState.value.cameraPermission)
    }

    @Test
    fun `add manually opens the matching form`() = runTest {
        val viewModel = viewModel(ReadingStatus.TO_READ)

        viewModel.onAction(ScanIsbnUIAction.OnAddManuallyClicked)

        verify { navigation.replace(AddBookToRead) }
    }

    @Test
    fun `book found by its cover is saved like a scanned one`() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(ScanIsbnUIAction.OnCoverBooksFound(listOf(isbnBook())))
        viewModel.onAction(ScanIsbnUIAction.OnBookSelected("book"))
        viewModel.onAction(ScanIsbnUIAction.OnConfirmAddClicked)

        assertEquals(ScanPhase.Success("Title", ReadingStatus.TO_READ), viewModel.uiState.value.phase)
        coVerify { bookRepository.addRecommendedBook(any(), "https://cover") }
    }

    private fun viewModel(status: ReadingStatus = ReadingStatus.TO_READ) =
        ScanIsbnViewModel(status, isbnBookRepository, bookRepository, navigation, time, logger)

    private fun grantedViewModel(status: ReadingStatus = ReadingStatus.TO_READ) = viewModel(status).apply {
        onAction(ScanIsbnUIAction.OnCameraPermissionResult(isGranted = true, canAskAgain = true))
    }

    private fun resultsViewModel(book: IsbnBook): ScanIsbnViewModel {
        coEvery { isbnBookRepository.findByIsbn(any()) } returns Result.success(listOf(book))
        return grantedViewModel().apply {
            onAction(ScanIsbnUIAction.OnBarcodeDetected(VALID_ISBN))
        }
    }

    private fun savedBookViewModel(status: ReadingStatus): ScanIsbnViewModel {
        coEvery { isbnBookRepository.findByIsbn(any()) } returns Result.success(listOf(isbnBook()))
        return viewModel(status).apply {
            onAction(ScanIsbnUIAction.OnCameraPermissionResult(isGranted = true, canAskAgain = true))
            onAction(ScanIsbnUIAction.OnBarcodeDetected(VALID_ISBN))
            onAction(ScanIsbnUIAction.OnBookSelected("book"))
            onAction(ScanIsbnUIAction.OnConfirmAddClicked)
        }
    }

    private fun selection(viewModel: ScanIsbnViewModel): BookSelection =
        (viewModel.uiState.value.phase as ScanPhase.Results).selection!!

    private fun isbnBook(pageCount: Long? = 300) = IsbnBook(
        id = "book",
        title = "Title",
        authors = listOf("Ann", "Bob"),
        publisher = "Pub",
        publishedYear = 2004,
        isbn13 = VALID_ISBN,
        isbn10 = null,
        coverUrl = "https://cover",
        pageCount = pageCount,
    )

    private companion object {
        const val VALID_ISBN = "9780306406157"
    }
}
