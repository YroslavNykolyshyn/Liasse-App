package com.liasse.mobile.scanner.cover

import com.liasse.mobile.core.navigation.AddBookToRead
import com.liasse.mobile.core.navigation.AddBookToReadFromCover
import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.core.navigation.Preferences
import com.liasse.mobile.model.ReadingStatus
import com.liasse.mobile.model.cover.AiQuota
import com.liasse.mobile.model.cover.CoverRecognition
import com.liasse.mobile.model.cover.CoverText
import com.liasse.mobile.model.isbn.IsbnBook
import com.liasse.mobile.model.repository.auth.AuthState
import com.liasse.mobile.model.repository.auth.IAuthRepository
import com.liasse.mobile.model.repository.cover.ICoverBookRepository
import com.liasse.mobile.model.repository.settings.AppSettings
import com.liasse.mobile.model.repository.settings.ISettingsRepository
import com.liasse.mobile.sharedapp.network.INetworkMonitor
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class CoverScanViewModelTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val currentAuth = MutableStateFlow<AuthState>(AuthState.SignedIn(email = null))
    private val appSettings = MutableStateFlow(AppSettings(isAiEnabled = true))
    private val repository = mockk<ICoverBookRepository> {
        coEvery { getQuota() } returns AiQuota(5, 5)
        coEvery { recognizeCover(any()) } returns CoverRecognition.Recognized(DUNE, AiQuota(5, 4))
        coEvery { findEditions(any()) } returns Result.success(listOf(BOOK))
    }
    private val settingsRepository = mockk<ISettingsRepository> {
        every { settings } returns appSettings
        coEvery { setAiEnabled(any()) } answers { appSettings.update { it.copy(isAiEnabled = firstArg()) } }
    }
    private val authRepository = mockk<IAuthRepository> { every { authState } returns currentAuth }
    private val networkMonitor = mockk<INetworkMonitor> { coEvery { isOnline() } returns true }
    private val navigation = mockk<INavigation>(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `cover scanning is hidden when the cloud is not configured`() = runTest {
        currentAuth.value = AuthState.Unavailable

        assertFalse(viewModel().uiState.value.isAvailable)
    }

    @Test
    fun `guests are asked to sign in`() = runTest {
        currentAuth.value = AuthState.SignedOut
        val viewModel = coverViewModel()
        assertEquals(CoverAccess.SIGNED_OUT, viewModel.uiState.value.access)

        viewModel.onAction(CoverScanUIAction.OnSignInClicked)

        verify { navigation.switchTab(Preferences) }
        coVerify(exactly = 0) { repository.getQuota() }
    }

    @Test
    fun `camera opens only after consent`() = runTest {
        appSettings.value = AppSettings()
        val viewModel = coverViewModel()
        assertEquals(CoverAccess.CONSENT_NEEDED, viewModel.uiState.value.access)

        viewModel.onAction(CoverScanUIAction.OnTurnOnAiClicked)

        assertEquals(CoverAccess.READY, viewModel.uiState.value.access)
        assertEquals(AiQuota(5, 5), viewModel.uiState.value.quota)
    }

    @Test
    fun `declining consent returns to the barcode`() = runTest {
        appSettings.value = AppSettings()
        val viewModel = coverViewModel()

        viewModel.onAction(CoverScanUIAction.OnNotNowClicked)

        assertFalse(viewModel.uiState.value.isCoverSelected)
        coVerify(exactly = 0) { settingsRepository.setAiEnabled(any()) }
    }

    @Test
    fun `quota is not requested while the barcode is selected`() = runTest {
        viewModel()

        coVerify(exactly = 0) { repository.getQuota() }
    }

    @Test
    fun `found books are offered and the photo is deleted`() = runTest {
        val viewModel = coverViewModel()

        val photo = viewModel.takePhoto()

        assertEquals(listOf(BOOK), viewModel.uiState.value.foundBooks)
        assertEquals(AiQuota(5, 4), viewModel.uiState.value.quota)
        assertFalse(photo.exists())

        viewModel.onAction(CoverScanUIAction.OnBooksShown)
        assertTrue(viewModel.uiState.value.foundBooks.isEmpty())
        assertEquals(CoverPhase.Camera, viewModel.uiState.value.phase)
    }

    @Test
    fun `manual form is prefilled when no edition is found`() = runTest {
        coEvery { repository.findEditions(DUNE) } returns Result.success(emptyList())

        coverViewModel().takePhoto()

        verify { navigation.replace(AddBookToReadFromCover("Dune", "Frank Herbert")) }
    }

    @Test
    fun `unreadable cover can be photographed again`() = runTest {
        coEvery { repository.recognizeCover(any()) } returns CoverRecognition.Unreadable(AiQuota(5, 4))
        val viewModel = coverViewModel()

        val photo = viewModel.takePhoto()

        assertEquals(CoverPhase.Unreadable, viewModel.uiState.value.phase)
        assertFalse(photo.exists())
        viewModel.onAction(CoverScanUIAction.OnTakeAnotherPhotoClicked)
        assertEquals(CoverPhase.Camera, viewModel.uiState.value.phase)
    }

    @Test
    fun `failed recognition is retried with the same photo`() = runTest {
        coEvery { repository.recognizeCover(any()) } returns CoverRecognition.Failed
        val viewModel = coverViewModel()
        val photo = viewModel.takePhoto()
        assertEquals(CoverPhase.Failed(isOffline = false), viewModel.uiState.value.phase)
        assertTrue(photo.exists())

        coEvery { repository.recognizeCover(photo) } returns CoverRecognition.Recognized(DUNE, AiQuota(5, 4))
        viewModel.onAction(CoverScanUIAction.OnRetryClicked)

        assertEquals(listOf(BOOK), viewModel.uiState.value.foundBooks)
        assertFalse(photo.exists())
    }

    @Test
    fun `failed search is retried without using another scan`() = runTest {
        coEvery { repository.findEditions(any()) } returns Result.failure(IOException())
        val viewModel = coverViewModel()
        viewModel.takePhoto()

        coEvery { repository.findEditions(any()) } returns Result.success(listOf(BOOK))
        viewModel.onAction(CoverScanUIAction.OnRetryClicked)

        assertEquals(listOf(BOOK), viewModel.uiState.value.foundBooks)
        coVerify(exactly = 1) { repository.recognizeCover(any()) }
    }

    @Test
    fun `nothing is sent while offline`() = runTest {
        coEvery { networkMonitor.isOnline() } returns false
        val viewModel = coverViewModel()

        viewModel.takePhoto()

        assertEquals(CoverPhase.Failed(isOffline = true), viewModel.uiState.value.phase)
        coVerify(exactly = 0) { repository.recognizeCover(any()) }
    }

    @Test
    fun `used up quota closes the camera`() = runTest {
        coEvery { repository.getQuota() } returns AiQuota(5, 0)

        assertEquals(CoverPhase.LimitReached, coverViewModel().uiState.value.phase)
    }

    @Test
    fun `limit reached on the server closes the camera`() = runTest {
        coEvery { repository.recognizeCover(any()) } returns CoverRecognition.LimitReached
        val viewModel = coverViewModel()

        viewModel.takePhoto()

        assertEquals(CoverPhase.LimitReached, viewModel.uiState.value.phase)
    }

    @Test
    fun `photo that arrives after leaving the cover tab is dropped`() = runTest {
        val viewModel = coverViewModel()
        viewModel.onAction(CoverScanUIAction.OnCaptureStarted)
        viewModel.onAction(CoverScanUIAction.OnBarcodeSelected)
        val photo = folder.newFile()

        viewModel.onAction(CoverScanUIAction.OnPhotoTaken(photo))

        assertFalse(photo.exists())
        coVerify(exactly = 0) { repository.recognizeCover(any()) }
    }

    @Test
    fun `manual form is empty before a cover is recognized`() = runTest {
        coverViewModel().onAction(CoverScanUIAction.OnAddManuallyClicked)

        verify { navigation.replace(AddBookToRead) }
    }

    private fun viewModel() = CoverScanViewModel(
        entryStatus = ReadingStatus.TO_READ,
        coverBookRepository = repository,
        settingsRepository = settingsRepository,
        authRepository = authRepository,
        networkMonitor = networkMonitor,
        navigation = navigation,
        logger = mockk(relaxed = true),
    )

    private fun coverViewModel() = viewModel().apply { onAction(CoverScanUIAction.OnCoverSelected) }

    private fun CoverScanViewModel.takePhoto(): File {
        val photo = folder.newFile()
        onAction(CoverScanUIAction.OnCaptureStarted)
        onAction(CoverScanUIAction.OnPhotoTaken(photo))
        return photo
    }

    private companion object {
        val DUNE = CoverText("Dune", "Frank Herbert")
        val BOOK = IsbnBook(
            id = "book",
            title = "Dune",
            authors = listOf("Frank Herbert"),
            publisher = null,
            publishedYear = null,
            isbn13 = null,
            isbn10 = null,
            coverUrl = null,
            pageCount = 600,
        )
    }
}
