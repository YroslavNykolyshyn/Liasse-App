package com.liasse.mobile.library.edit

import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.model.BookData
import com.liasse.mobile.model.ReadingStatus
import com.liasse.mobile.model.repository.IBookRepository
import com.liasse.mobile.sharedapp.logger.ILogger
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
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
class EditLibraryBookViewModelTest {
    private val bookRepository = mockk<IBookRepository>(relaxed = true)
    private val navigation = mockk<INavigation>(relaxed = true)
    private val logger = mockk<ILogger>(relaxed = true)
    private val book = BookData(
        id = BOOK_ID,
        title = "Dune",
        author = "Frank Herbert",
        status = ReadingStatus.ALREADY_READ,
        totalPages = 600,
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        coEvery { bookRepository.getBookById(BOOK_ID) } returns book
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `the screen closes only after the edit is saved`() = runTest {
        val saved = CompletableDeferred<Unit>()
        coEvery { bookRepository.saveBook(any(), any()) } coAnswers { saved.await() }
        val viewModel = viewModel()

        viewModel.onAction(EditLibraryBookUIAction.OnTitleChanged("Dune Messiah"))
        viewModel.onAction(EditLibraryBookUIAction.OnSaveClicked)
        viewModel.onAction(EditLibraryBookUIAction.OnSaveClicked)

        assertTrue(viewModel.uiState.value.isSaving)
        verify(exactly = 0) { navigation.goBack() }

        saved.complete(Unit)

        verifyOrder {
            navigation.setLocked(true)
            navigation.setLocked(false)
            navigation.goBack()
        }
        coVerify(exactly = 1) { bookRepository.saveBook(any(), any()) }
    }

    @Test
    fun `a failed save keeps the form open and shows an error`() = runTest {
        coEvery { bookRepository.saveBook(any(), any()) } throws IOException("disk full")
        val viewModel = viewModel()

        viewModel.onAction(EditLibraryBookUIAction.OnTitleChanged("Dune Messiah"))
        viewModel.onAction(EditLibraryBookUIAction.OnSaveClicked)

        val state = viewModel.uiState.value
        assertFalse(state.isSaving)
        assertEquals(CoreR.string.error_save_changes, state.error)
        assertEquals("Dune Messiah", state.bookItem.title)
        verify(exactly = 0) { navigation.goBack() }
    }

    @Test
    fun `saving a book that did not load does not close the screen`() = runTest {
        coEvery { bookRepository.getBookById(BOOK_ID) } throws IOException("disk error") andThen book
        val viewModel = viewModel()

        viewModel.onAction(EditLibraryBookUIAction.OnSaveClicked)

        assertTrue(viewModel.uiState.value.isLoadFailed)
        verify(exactly = 0) { navigation.goBack() }

        viewModel.onAction(EditLibraryBookUIAction.OnRetry)

        assertFalse(viewModel.uiState.value.isLoadFailed)
        assertEquals("Dune", viewModel.uiState.value.bookItem.title)
    }

    private fun viewModel() = EditLibraryBookViewModel(BOOK_ID, bookRepository, navigation, logger)

    private companion object {
        const val BOOK_ID = "book-1"
    }
}
