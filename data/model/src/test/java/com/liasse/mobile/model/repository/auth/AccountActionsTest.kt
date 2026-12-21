package com.liasse.mobile.model.repository.auth

import com.liasse.mobile.model.image.ProfilePhotoStorage
import com.liasse.mobile.model.repository.settings.ISettingsRepository
import com.liasse.mobile.model.repository.sync.ISyncController
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AccountActionsTest {
    private val auth = mockk<IAuthRepository>(relaxed = true)
    private val sync = mockk<ISyncController>(relaxed = true)
    private val settings = mockk<ISettingsRepository>(relaxed = true)
    private val photos = mockk<ProfilePhotoStorage>(relaxed = true)

    private fun TestScope.actions() = AccountActions(auth, sync, settings, photos, mockk(relaxed = true), this)

    @Test
    fun signOut_withEverythingSynced_signsOutAndClearsTheDevice() = runTest {
        coEvery { sync.syncBeforeSignOut() } returns 0
        val actions = actions()

        actions.signOut()
        advanceUntilIdle()

        coVerify { auth.signOut() }
        coVerify { sync.clearLocalData() }
        coVerify { settings.setProfilePhotoPath(null) }
        coVerify { photos.deleteAll() }
        assertFalse(actions.progress.value.isBusy)
    }

    @Test
    fun signOut_isBusyUntilTheFinalSyncEnds() = runTest {
        val finalSync = CompletableDeferred<Int>()
        coEvery { sync.syncBeforeSignOut() } coAnswers { finalSync.await() }
        val actions = actions()

        actions.signOut()
        runCurrent()
        assertTrue(actions.progress.value.isBusy)

        finalSync.complete(0)
        advanceUntilIdle()
        assertFalse(actions.progress.value.isBusy)
    }

    @Test
    fun signOut_withUnsyncedChanges_asksFirstAndSignsOutOnlyWhenConfirmed() = runTest {
        coEvery { sync.syncBeforeSignOut() } returns 2
        val actions = actions()

        actions.signOut()
        advanceUntilIdle()

        assertEquals(2, actions.progress.value.unsyncedChanges)
        coVerify(exactly = 0) { auth.signOut() }

        actions.signOutDiscardingUnsyncedChanges()
        advanceUntilIdle()

        assertNull(actions.progress.value.unsyncedChanges)
        coVerify { auth.signOut() }
        coVerify { sync.clearLocalData() }
    }

    @Test
    fun keepUnsyncedChanges_staysSignedIn() = runTest {
        coEvery { sync.syncBeforeSignOut() } returns 1
        val actions = actions()
        actions.signOut()
        advanceUntilIdle()

        actions.keepUnsyncedChanges()

        assertNull(actions.progress.value.unsyncedChanges)
        coVerify(exactly = 0) { auth.signOut() }
    }

    @Test
    fun secondTask_whileOneIsRunning_isIgnored() = runTest {
        val finalSync = CompletableDeferred<Int>()
        coEvery { sync.syncBeforeSignOut() } coAnswers { finalSync.await() }
        val actions = actions()

        actions.signOut()
        actions.deleteAccount()
        finalSync.complete(0)
        advanceUntilIdle()

        coVerify(exactly = 0) { auth.deleteAccount() }
        coVerify(exactly = 1) { auth.signOut() }
    }

    @Test
    fun failedSignIn_reportsTheErrorUntilItIsCleared() = runTest {
        coEvery { auth.signInWithGoogle(any(), any()) } throws IOException("offline")
        val actions = actions()

        actions.signInWithGoogle("token", "nonce")
        advanceUntilIdle()

        assertEquals(AccountTaskError.SignIn, actions.progress.value.error)
        assertFalse(actions.progress.value.isBusy)

        actions.clearError()
        assertNull(actions.progress.value.error)
    }

    @Test
    fun failedAccountDeletion_keepsTheLocalData() = runTest {
        coEvery { auth.deleteAccount() } throws IOException("offline")
        val actions = actions()

        actions.deleteAccount()
        advanceUntilIdle()

        assertEquals(AccountTaskError.DeleteAccount, actions.progress.value.error)
        coVerify(exactly = 0) { sync.clearLocalData() }
    }
}
