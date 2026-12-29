package com.liasse.mobile.home.book_in_progress.finish

import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.model.BookData
import com.liasse.mobile.model.ReadingStatus
import com.liasse.mobile.model.repository.IBookRepository
import com.liasse.mobile.sharedapp.logger.ILogger
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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
class FinishBookViewModelTest {
    private val bookRepository = mockk<IBookRepository>(relaxed = true) {
        every { genres } returns MutableStateFlow(emptyList())
    }
    private val navigation = mockk<INavigation>(relaxed = true)
    private val logger = mockk<ILogger>(relaxed = true)
    private val book = BookData(
        id = BOOK_ID,
        title = "Dune",
        author = "Frank Herbert",
        status = ReadingStatus.READING,
        totalPages = 600,
        currentPage = 600,
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        coEvery { bookRepository.getBookById(BOOK_ID) } returns book
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `the screen closes only after the book is finished`() = runTest {
        val finished = CompletableDeferred<Unit>()
        coEvery { bookRepository.finishBook(any()) } coAnswers { finished.await() }
        val viewModel = viewModel()

        viewModel.onAction(FinishBookUIAction.OnConfirm)
        viewModel.onAction(FinishBookUIAction.OnConfirm)

        assertTrue(viewModel.uiState.value.isSaving)
        verify(exactly = 0) { navigation.goBack() }

        finished.complete(Unit)

        verifyOrder {
            navigation.setLocked(true)
            navigation.setLocked(false)
            navigation.goBack()
        }
        coVerify(exactly = 1) { bookRepository.finishBook(any()) }
    }

    @Test
    fun `a failed finish keeps the form open and shows an error`() = runTest {
        coEvery { bookRepository.finishBook(any()) } throws IOException("disk full")
        val viewModel = viewModel()

        viewModel.onAction(FinishBookUIAction.OnNoteChanged("Loved it"))
        viewModel.onAction(FinishBookUIAction.OnConfirm)

        val state = viewModel.uiState.value
        assertFalse(state.isSaving)
        assertEquals(CoreR.string.error_save_changes, state.error)
        assertEquals("Loved it", state.note)
        coVerify { bookRepository.finishBook(any()) }
        verify(exactly = 0) { navigation.goBack() }
    }

    @Test
    fun `a missing book shows the error state`() = runTest {
        coEvery { bookRepository.getBookById(BOOK_ID) } returns null

        assertTrue(viewModel().uiState.value.isLoadFailed)
    }

    private fun viewModel() = FinishBookViewModel(BOOK_ID, bookRepository, navigation, logger)

    private companion object {
        const val BOOK_ID = "book-1"
    }
}
