package com.liasse.mobile.preferences

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.liasse.mobile.model.image.ProfilePhotoStorage
import com.liasse.mobile.model.repository.auth.AccountActions
import com.liasse.mobile.model.repository.auth.IAuthRepository
import com.liasse.mobile.model.repository.settings.AppSettings
import com.liasse.mobile.model.repository.settings.ISettingsRepository
import com.liasse.mobile.model.repository.sync.ISyncController
import com.liasse.mobile.model.repository.sync.SyncStatus
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val auth = mockk<IAuthRepository>(relaxed = true)
    private val sync = mockk<ISyncController>(relaxed = true) {
        every { status } returns flowOf(SyncStatus())
    }
    private val settingsRepository = mockk<ISettingsRepository>(relaxed = true) {
        every { settings } returns flowOf(AppSettings())
    }
    private val photos = mockk<ProfilePhotoStorage>(relaxed = true)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun signOut_screenLeftDuringTheFinalSync_stillSignsOutAndClearsTheDevice() = runTest(dispatcher) {
        val finalSync = CompletableDeferred<Int>()
        coEvery { sync.syncBeforeSignOut() } coAnswers { finalSync.await() }
        val store = ViewModelStore()
        val viewModel = viewModelIn(store)

        viewModel.onAction(PreferencesUIAction.OnSignOutConfirmed)
        runCurrent()
        store.clear()
        finalSync.complete(0)
        advanceUntilIdle()

        coVerify { auth.signOut() }
        coVerify { sync.clearLocalData() }
    }

    @Test
    fun signIn_screenLeftWhileSigningIn_stillSignsIn() = runTest(dispatcher) {
        val signIn = CompletableDeferred<Unit>()
        var signedIn = false
        coEvery { auth.signInWithGoogle(any(), any()) } coAnswers {
            signIn.await()
            signedIn = true
        }
        val store = ViewModelStore()
        val viewModel = viewModelIn(store)

        viewModel.onAction(PreferencesUIAction.OnGoogleTokenReceived("token", "nonce"))
        runCurrent()
        store.clear()
        signIn.complete(Unit)
        advanceUntilIdle()

        assertTrue(signedIn)
    }

    private fun TestScope.viewModelIn(store: ViewModelStore): SettingsViewModel {
        val actions = AccountActions(auth, sync, settingsRepository, photos, mockk(relaxed = true), this)
        val factory = viewModelFactory {
            initializer { SettingsViewModel(settingsRepository, mockk(relaxed = true), auth, sync, actions, photos) }
        }
        return ViewModelProvider.create(store, factory)[SettingsViewModel::class]
    }
}
