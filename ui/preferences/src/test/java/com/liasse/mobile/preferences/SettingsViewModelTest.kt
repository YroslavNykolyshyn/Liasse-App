package com.liasse.mobile.preferences

import com.liasse.mobile.core.navigation.Guide
import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.model.image.ProfilePhotoStorage
import com.liasse.mobile.model.repository.auth.AuthState
import com.liasse.mobile.model.repository.auth.IAuthRepository
import com.liasse.mobile.model.repository.settings.AppSettings
import com.liasse.mobile.model.repository.settings.ISettingsRepository
import com.liasse.mobile.model.repository.sync.ISyncController
import com.liasse.mobile.model.repository.sync.SyncStatus
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val navigation = mockk<INavigation>(relaxed = true)
    private val auth = mockk<IAuthRepository>(relaxed = true) {
        every { authState } returns flowOf(AuthState.SignedIn(email = "reader@example.com"))
    }
    private val sync = mockk<ISyncController>(relaxed = true) {
        every { status } returns flowOf(SyncStatus())
    }
    private val settingsRepository = mockk<ISettingsRepository>(relaxed = true) {
        every { settings } returns flowOf(AppSettings())
    }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun guideClick_opensGuide() = runTest(dispatcher) {
        viewModel().onAction(PreferencesUIAction.OnGuideClick)

        verify { navigation.goTo(Guide) }
    }

    @Test
    fun signOut_locksNavigationUntilItFinishes() = runTest(dispatcher) {
        val finalSync = CompletableDeferred<Int>()
        coEvery { sync.syncBeforeSignOut() } coAnswers { finalSync.await() }
        val viewModel = viewModel()

        viewModel.onAction(PreferencesUIAction.OnSignOutConfirmed)
        runCurrent()

        verify { navigation.setLocked(true) }
        verify(exactly = 0) { navigation.setLocked(false) }

        finalSync.complete(0)
        runCurrent()

        verifyOrder {
            navigation.setLocked(true)
            navigation.setLocked(false)
        }
        coVerify { auth.signOut() }
        coVerify { sync.clearLocalData() }
    }

    @Test
    fun signOut_turnsAiFeaturesOff() = runTest(dispatcher) {
        coEvery { sync.syncBeforeSignOut() } returns 0
        val viewModel = viewModel()

        viewModel.onAction(PreferencesUIAction.OnSignOutConfirmed)
        runCurrent()

        coVerify { settingsRepository.setAiEnabled(false) }
    }

    @Test
    fun signIn_takingLongerThan10Seconds_unlocksAndOffersToTryAgain() = runTest(dispatcher) {
        coEvery { auth.signInWithGoogle(any(), any()) } coAnswers { awaitCancellation() }
        val viewModel = viewModel()

        viewModel.onAction(PreferencesUIAction.OnGoogleTokenReceived("token", "nonce"))
        advanceTimeBy(9_999.milliseconds)
        runCurrent()
        assertNull(viewModel.uiState.value.account.failedTask)
        verify(exactly = 0) { navigation.setLocked(false) }

        advanceTimeBy(1.milliseconds)
        runCurrent()

        assertEquals(AccountTask.SignIn, viewModel.uiState.value.account.failedTask)
        assertFalse(viewModel.uiState.value.account.isBusy)
        verify { navigation.setLocked(false) }
    }

    @Test
    fun failedAccountDeletion_tryAgain_runsItAgain() = runTest(dispatcher) {
        var attempts = 0
        coEvery { auth.deleteAccount() } coAnswers {
            if (++attempts == 1) throw IOException("offline")
        }
        val viewModel = viewModel()

        viewModel.onAction(PreferencesUIAction.OnDeleteAccountConfirmed)
        runCurrent()
        assertEquals(AccountTask.DeleteAccount, viewModel.uiState.value.account.failedTask)
        coVerify(exactly = 0) { sync.clearLocalData() }

        viewModel.onAction(PreferencesUIAction.OnFailedTaskRetry)
        runCurrent()

        assertEquals(2, attempts)
        assertNull(viewModel.uiState.value.account.failedTask)
        coVerify(exactly = 1) { sync.clearLocalData() }
    }

    @Test
    fun failedTask_cancel_closesTheDialogWithoutRetrying() = runTest(dispatcher) {
        coEvery { sync.replaceLocalData() } throws IOException("offline")
        val viewModel = viewModel()
        viewModel.onAction(PreferencesUIAction.OnReplaceLocalDataConfirmed)
        runCurrent()

        viewModel.onAction(PreferencesUIAction.OnFailedTaskDismissed)
        runCurrent()

        assertNull(viewModel.uiState.value.account.failedTask)
        coVerify(exactly = 1) { sync.replaceLocalData() }
    }

    @Test
    fun failedSignIn_tryAgain_leavesTheGooglePickerToTheScreen() = runTest(dispatcher) {
        coEvery { auth.signInWithGoogle(any(), any()) } throws IOException("offline")
        val viewModel = viewModel()
        viewModel.onAction(PreferencesUIAction.OnGoogleTokenReceived("token", "nonce"))
        runCurrent()

        viewModel.onAction(PreferencesUIAction.OnFailedTaskRetry)
        runCurrent()

        assertNull(viewModel.uiState.value.account.failedTask)
        coVerify(exactly = 1) { auth.signInWithGoogle(any(), any()) }
    }

    private fun TestScope.viewModel(): SettingsViewModel {
        val viewModel = SettingsViewModel(
            repository = settingsRepository,
            navigation = navigation,
            authRepository = auth,
            syncController = sync,
            profilePhotoStorage = mockk<ProfilePhotoStorage>(relaxed = true),
            logger = mockk(relaxed = true),
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }
}
