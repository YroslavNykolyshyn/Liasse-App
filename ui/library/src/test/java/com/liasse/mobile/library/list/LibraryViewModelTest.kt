package com.liasse.mobile.library.list

import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.model.BookData
import com.liasse.mobile.model.ReadingStatus
import com.liasse.mobile.model.repository.IBookRepository
import com.liasse.mobile.sharedapp.logger.ILogger
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import com.liasse.mobile.core.R as CoreR

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelTest {
    private val bookRepository = mockk<IBookRepository>(relaxed = true)
    private val navigation = mockk<INavigation>(relaxed = true)
    private val logger = mockk<ILogger>(relaxed = true)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `favorites come first`() = runBlocking {
        val state = viewModel(book("b1"), book("b2", isFavorite = true)).awaitState { !it.isLoading }

        assertEquals(listOf("b2", "b1"), state.books.map { it.id })
    }

    @Test
    fun `a search without matches does not make the library empty`() = runBlocking {
        val viewModel = viewModel(book("b1"))
        viewModel.awaitState { !it.isLoading }

        viewModel.onAction(LibraryUIAction.OnSearchChanged("nothing like this"))
        assertFalse(viewModel.awaitState { it.books.isEmpty() }.isLibraryEmpty)

        viewModel.onAction(LibraryUIAction.OnSearchStopped)
        assertEquals(1, viewModel.awaitState { it.books.isNotEmpty() }.books.size)
    }

    @Test
    fun `a library without books is empty`() = runBlocking {
        assertTrue(viewModel().awaitState { !it.isLoading }.isLibraryEmpty)
    }

    @Test
    fun `a failed delete shows an error`() = runBlocking {
        coEvery { bookRepository.deleteBookById(any()) } throws IOException("disk full")
        val viewModel = viewModel(book("b1"))

        viewModel.onAction(LibraryUIAction.OnDeleteBook("b1"))

        assertEquals(CoreR.string.error_delete_book, viewModel.awaitState { it.error != null }.error)
    }

    @Test
    fun `a failed load shows the error state`() = runBlocking {
        every { bookRepository.observeBooks(ReadingStatus.ALREADY_READ) } returns
            flow { throw IOException("disk error") }

        val state = LibraryViewModel(navigation, bookRepository, logger).awaitState { !it.isLoading }

        assertTrue(state.isLoadFailed)
    }

    private fun viewModel(vararg books: BookData): LibraryViewModel {
        every { bookRepository.observeBooks(ReadingStatus.ALREADY_READ) } returns flowOf(books.toList())
        return LibraryViewModel(navigation, bookRepository, logger)
    }

    private suspend fun LibraryViewModel.awaitState(predicate: (LibraryUiState) -> Boolean) =
        withTimeout(5_000) { uiState.first(predicate) }

    private fun book(
        id: String,
        isFavorite: Boolean = false,
    ) = BookData(id = id, title = "Dune", author = "Frank Herbert", isFavorite = isFavorite)
}
