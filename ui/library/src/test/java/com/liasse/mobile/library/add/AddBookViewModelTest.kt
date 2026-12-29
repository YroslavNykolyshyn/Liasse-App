package com.liasse.mobile.library.add

import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.model.repository.IBookRepository
import com.liasse.mobile.sharedapp.logger.ILogger
import io.mockk.coEvery
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import java.io.IOException
import com.liasse.mobile.core.R as CoreR

@OptIn(ExperimentalCoroutinesApi::class)
class AddBookViewModelTest {
    private val bookRepository = mockk<IBookRepository>(relaxed = true)
    private val navigation = mockk<INavigation>(relaxed = true)
    private val logger = mockk<ILogger>(relaxed = true)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `a failed save keeps the form open and shows an error`() = runBlocking {
        coEvery { bookRepository.saveBook(any(), any()) } throws IOException("disk full")
        val viewModel = AddBookViewModel(bookRepository, navigation, mockk(relaxed = true), logger)

        viewModel.onAction(AddBookUIAction.OnTitleChanged("Dune"))
        viewModel.onAction(AddBookUIAction.OnAuthorChanged("Frank Herbert"))
        viewModel.onAction(AddBookUIAction.OnTotalPagesChanged("600"))
        viewModel.onAction(AddBookUIAction.OnSaveClicked)

        val state = withTimeout(5_000) { viewModel.uiState.first { it.error != null } }
        assertEquals(CoreR.string.error_save_changes, state.error)
        assertFalse(state.isSaving)
        assertEquals("Dune", state.bookItem.title)
        verify(exactly = 0) { navigation.goBack() }
    }
}
