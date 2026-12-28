package com.liasse.mobile.preferences.goodreads

import android.net.Uri
import com.liasse.mobile.model.repository.goodreads.GoodreadsImportResult
import com.liasse.mobile.model.repository.goodreads.IGoodreadsImportRepository
import com.liasse.mobile.preferences.R
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class GoodreadsImportViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val uri = mockk<Uri>()
    private val repository = mockk<IGoodreadsImportRepository>()
    private val viewModel by lazy { GoodreadsImportViewModel(repository, mockk(relaxed = true)) }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun openAndDismiss_showsAndHidesTheInstructions() {
        viewModel.onAction(GoodreadsImportUIAction.OnOpen)
        assertEquals(GoodreadsImportUiState.Instructions, viewModel.uiState.value)

        viewModel.onAction(GoodreadsImportUIAction.OnDismiss)
        assertEquals(GoodreadsImportUiState.Hidden, viewModel.uiState.value)
    }

    @Test
    fun runningImport_ignoresOtherActionsAndThenShowsTheResult() = runTest(dispatcher) {
        val result = CompletableDeferred<GoodreadsImportResult>()
        coEvery { repository.importBooks(uri) } coAnswers { result.await() }

        viewModel.onAction(GoodreadsImportUIAction.OnFilePicked(uri))
        viewModel.onAction(GoodreadsImportUIAction.OnFilePicked(uri))
        viewModel.onAction(GoodreadsImportUIAction.OnDismiss)
        runCurrent()
        assertEquals(GoodreadsImportUiState.Importing, viewModel.uiState.value)

        result.complete(GoodreadsImportResult.Imported(added = 3, alreadyInLibrary = 2, unreadable = 1))
        runCurrent()

        assertEquals(
            GoodreadsImportUiState.Finished(added = 3, alreadyInLibrary = 2, unreadable = 1),
            viewModel.uiState.value,
        )
        coVerify(exactly = 1) { repository.importBooks(uri) }
    }

    @Test
    fun wrongFile_showsTheFormatError() = runTest(dispatcher) {
        coEvery { repository.importBooks(uri) } returns GoodreadsImportResult.NotGoodreadsExport

        viewModel.onAction(GoodreadsImportUIAction.OnFilePicked(uri))
        runCurrent()

        assertEquals(
            GoodreadsImportUiState.Failed(R.string.goodreads_import_error_format),
            viewModel.uiState.value,
        )
    }

    @Test
    fun unreadableFile_showsTheReadError() = runTest(dispatcher) {
        coEvery { repository.importBooks(uri) } throws IOException("gone")

        viewModel.onAction(GoodreadsImportUIAction.OnFilePicked(uri))
        runCurrent()

        assertEquals(GoodreadsImportUiState.Failed(R.string.goodreads_import_error_read), viewModel.uiState.value)
    }
}
