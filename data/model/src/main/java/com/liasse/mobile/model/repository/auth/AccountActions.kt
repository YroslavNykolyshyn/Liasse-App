package com.liasse.mobile.model.repository.auth

import com.liasse.mobile.model.di.ApplicationScope
import com.liasse.mobile.model.image.ProfilePhotoStorage
import com.liasse.mobile.model.repository.settings.ISettingsRepository
import com.liasse.mobile.model.repository.sync.ISyncController
import com.liasse.mobile.sharedapp.logger.ILogger
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AccountTaskError { SignIn, DeleteAccount }

data class AccountProgress(
    val isBusy: Boolean = false,
    val error: AccountTaskError? = null,
    val unsyncedChanges: Int? = null,
)

interface IAccountActions {
    val progress: StateFlow<AccountProgress>

    fun signInWithGoogle(idToken: String, rawNonce: String)

    fun signOut()

    fun signOutDiscardingUnsyncedChanges()

    fun keepUnsyncedChanges()

    fun deleteAccount()

    fun replaceLocalData()

    fun clearError()
}

@Singleton
class AccountActions @Inject constructor(
    private val authRepository: IAuthRepository,
    private val syncController: ISyncController,
    private val settingsRepository: ISettingsRepository,
    private val profilePhotoStorage: ProfilePhotoStorage,
    private val logger: ILogger,
    @ApplicationScope private val appScope: CoroutineScope,
) : IAccountActions {

    private val _progress = MutableStateFlow(AccountProgress())
    override val progress: StateFlow<AccountProgress> = _progress.asStateFlow()

    override fun signInWithGoogle(idToken: String, rawNonce: String) = runTask(AccountTaskError.SignIn) {
        authRepository.signInWithGoogle(idToken, rawNonce)
    }

    override fun signOut() = runTask(AccountTaskError.SignIn) {
        val unsynced = syncController.syncBeforeSignOut()
        if (unsynced > 0) {
            _progress.update { it.copy(unsyncedChanges = unsynced) }
        } else {
            signOutAndClear()
        }
    }

    override fun signOutDiscardingUnsyncedChanges() {
        _progress.update { it.copy(unsyncedChanges = null) }
        runTask(AccountTaskError.SignIn) { signOutAndClear() }
    }

    override fun keepUnsyncedChanges() = _progress.update { it.copy(unsyncedChanges = null) }

    override fun deleteAccount() = runTask(AccountTaskError.DeleteAccount) {
        authRepository.deleteAccount()
        clearLocalAccountData()
    }

    override fun replaceLocalData() = runTask(AccountTaskError.SignIn) {
        syncController.replaceLocalData()
    }

    override fun clearError() = _progress.update { it.copy(error = null) }

    private suspend fun signOutAndClear() {
        authRepository.signOut()
        clearLocalAccountData()
    }

    private suspend fun clearLocalAccountData() {
        syncController.clearLocalData()
        settingsRepository.setProfilePhotoPath(null)
        profilePhotoStorage.deleteAll()
    }

    private fun runTask(error: AccountTaskError, block: suspend () -> Unit) {
        while (true) {
            val current = _progress.value
            if (current.isBusy) {
                logger.w(TAG, "Account task ignored, another one is running")
                return
            }
            if (_progress.compareAndSet(current, current.copy(isBusy = true, error = null))) break
        }
        appScope.launch {
            var failed: AccountTaskError? = null
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.e(TAG, "Account task failed", e)
                failed = error
            } finally {
                _progress.update { it.copy(isBusy = false, error = failed) }
            }
        }
    }

    private companion object {
        const val TAG = "AccountActions"
    }
}
