package com.liasse.mobile.home

import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.model.BookData
import com.liasse.mobile.model.ReadingStatus
import com.liasse.mobile.model.repository.IBookRepository
import com.liasse.mobile.model.repository.session.IReadingSessionRepository
import com.liasse.mobile.sharedapp.logger.ILogger
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.io.IOException
import com.liasse.mobile.core.R as CoreR

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val book = BookData(id = "b1", title = "Dune", author = "Frank Herbert", status = ReadingStatus.READING)
    private val bookRepository = mockk<IBookRepository>(relaxed = true) {
        every { observeBooks(ReadingStatus.READING) } returns flowOf(listOf(book))
        every { observeBooks(ReadingStatus.TO_READ) } returns flowOf(emptyList())
    }
    private val sessionRepository = mockk<IReadingSessionRepository>(relaxed = true) {
        every { activeSession } returns flowOf(null)
    }
    private val navigation = mockk<INavigation>(relaxed = true)
    private val logger = mockk<ILogger>(relaxed = true)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `changing the page saves only the page`() = runTest {
        viewModel().onAction(HomeUIAction.OnCurrentPageChanged(42))

        coVerify { bookRepository.updateCurrentPage("b1", 42) }
        coVerify(exactly = 0) { bookRepository.saveBook(any(), any()) }
    }

    @Test
    fun `a failed progress save is logged and shown until dismissed`() = runTest {
        val failure = IOException("disk full")
        coEvery { bookRepository.updateCurrentPage(any(), any()) } throws failure
        val viewModel = viewModel()

        viewModel.onAction(HomeUIAction.OnCurrentPageChanged(42))

        assertEquals(CoreR.string.error_save_changes, viewModel.uiState.value.error)
        verify { logger.e(any(), any(), failure) }

        viewModel.onAction(HomeUIAction.OnErrorShown)

        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `a failed delete shows an error`() = runTest {
        coEvery { bookRepository.deleteBook(any()) } throws IOException("disk full")
        val viewModel = viewModel()

        viewModel.onAction(HomeUIAction.OnDeleteBookToRead(book))

        assertEquals(CoreR.string.error_delete_book, viewModel.uiState.value.error)
    }

    private fun viewModel() = HomeViewModel(bookRepository, sessionRepository, navigation, logger)
}
