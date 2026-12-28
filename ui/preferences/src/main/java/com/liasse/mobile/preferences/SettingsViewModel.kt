package com.liasse.mobile.preferences

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liasse.mobile.core.navigation.BookFlight
import com.liasse.mobile.core.navigation.Guide
import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.model.image.ProfilePhotoStorage
import com.liasse.mobile.model.repository.auth.IAuthRepository
import com.liasse.mobile.model.repository.settings.AppSettings
import com.liasse.mobile.model.repository.settings.ISettingsRepository
import com.liasse.mobile.model.repository.sync.ISyncController
import com.liasse.mobile.sharedapp.logger.ILogger
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: ISettingsRepository,
    private val navigation: INavigation,
    private val authRepository: IAuthRepository,
    private val syncController: ISyncController,
    private val profilePhotoStorage: ProfilePhotoStorage,
    private val logger: ILogger,
) : ViewModel() {
    private val accountProgress = MutableStateFlow(AccountUiState())

    val googleWebClientId: String? get() = authRepository.googleWebClientId

    val uiState: StateFlow<PreferencesUiState> =
        combine(
            repository.settings,
            authRepository.authState,
            accountProgress,
            syncController.status,
        ) { settings, auth, progress, sync ->
            settings.toUiState().copy(account = progress.copy(auth = auth, sync = sync))
        }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = PreferencesUiState(),
            )

    fun onAction(action: PreferencesUIAction) {
        when (action) {
            is PreferencesUIAction.OnThemeModeChanged -> save { repository.setThemeMode(action.mode) }

            is PreferencesUIAction.OnAccentColorChanged -> save { repository.setAccentColor(action.accent) }

            is PreferencesUIAction.OnFontScaleChanged -> save { repository.setFontScale(action.scale) }

            is PreferencesUIAction.OnAiEnabledChanged -> save { repository.setAiEnabled(action.enabled) }

            PreferencesUIAction.OnEasterEggFound -> navigation.goTo(BookFlight)

            PreferencesUIAction.OnGuideClick -> navigation.goTo(Guide)

            PreferencesUIAction.OnGoogleSignInClick ->
                accountProgress.update { it.copy(isBusy = true, errorMessage = null) }

            is PreferencesUIAction.OnGoogleTokenReceived -> runAccountTask(AccountTask.SignIn) {
                withTimeout(SIGN_IN_TIMEOUT) {
                    authRepository.signInWithGoogle(action.idToken, action.rawNonce)
                }
            }

            PreferencesUIAction.OnGoogleSignInCancelled ->
                accountProgress.update { it.copy(isBusy = false) }

            is PreferencesUIAction.OnGoogleSignInFailed ->
                accountProgress.update { it.copy(isBusy = false, errorMessage = action.message) }

            PreferencesUIAction.OnDeleteAccountClick ->
                accountProgress.update { it.copy(isDeleteDialogVisible = true) }

            PreferencesUIAction.OnDeleteAccountDismissed ->
                accountProgress.update { it.copy(isDeleteDialogVisible = false) }

            PreferencesUIAction.OnDeleteAccountConfirmed -> {
                accountProgress.update { it.copy(isDeleteDialogVisible = false) }
                deleteAccount()
            }

            PreferencesUIAction.OnSignOutClick ->
                accountProgress.update { it.copy(isSignOutDialogVisible = true) }

            PreferencesUIAction.OnSignOutConfirmed -> {
                accountProgress.update { it.copy(isSignOutDialogVisible = false) }
                signOut()
            }

            PreferencesUIAction.OnSignOutDismissed ->
                accountProgress.update { it.copy(isSignOutDialogVisible = false) }

            PreferencesUIAction.OnUnsyncedSignOutConfirmed -> {
                accountProgress.update { it.copy(unsyncedChanges = null) }
                runAccountTask(AccountTask.SignOutDiscardingChanges) { signOutAndClear() }
            }

            PreferencesUIAction.OnUnsyncedSignOutDismissed ->
                accountProgress.update { it.copy(unsyncedChanges = null) }

            PreferencesUIAction.OnReplaceLocalDataClick ->
                accountProgress.update { it.copy(isReplaceDialogVisible = true) }

            PreferencesUIAction.OnReplaceLocalDataDismissed ->
                accountProgress.update { it.copy(isReplaceDialogVisible = false) }

            PreferencesUIAction.OnReplaceLocalDataConfirmed -> {
                accountProgress.update { it.copy(isReplaceDialogVisible = false) }
                replaceLocalData()
            }

            PreferencesUIAction.OnFailedTaskRetry -> retryFailedTask()

            PreferencesUIAction.OnFailedTaskDismissed ->
                accountProgress.update { it.copy(failedTask = null) }

            PreferencesUIAction.OnEditAvatarClick -> Unit

            is PreferencesUIAction.OnProfilePhotoPicked -> save {
                val path = profilePhotoStorage.save(action.uri)
                repository.setProfilePhotoPath(path)
            }

            // Navigation is handled by SettingsRoute, not here.
            PreferencesUIAction.OnPrivacyPolicyClick,
            PreferencesUIAction.OnAboutClick,
            PreferencesUIAction.OnContactClick,
            PreferencesUIAction.OnGoodreadsImportClick,
            -> Unit
        }
    }

    private fun save(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                logger.e(TAG, "Failed to save setting", e)
            }
        }
    }

    private fun signOut() = runAccountTask(AccountTask.SignOut) {
        val unsynced = syncController.syncBeforeSignOut()
        if (unsynced > 0) {
            accountProgress.update { it.copy(unsyncedChanges = unsynced) }
        } else {
            signOutAndClear()
        }
    }

    private fun deleteAccount() = runAccountTask(AccountTask.DeleteAccount) {
        authRepository.deleteAccount()
        clearLocalAccountData()
    }

    private fun replaceLocalData() = runAccountTask(AccountTask.ReplaceLocalData) {
        syncController.replaceLocalData()
    }

    private fun retryFailedTask() {
        val task = accountProgress.value.failedTask ?: return
        accountProgress.update { it.copy(failedTask = null) }
        when (task) {
            AccountTask.SignIn -> Unit
            AccountTask.SignOut -> signOut()
            AccountTask.SignOutDiscardingChanges -> runAccountTask(task) { signOutAndClear() }
            AccountTask.DeleteAccount -> deleteAccount()
            AccountTask.ReplaceLocalData -> replaceLocalData()
        }
    }

    private suspend fun signOutAndClear() {
        authRepository.signOut()
        clearLocalAccountData()
    }

    private suspend fun clearLocalAccountData() {
        syncController.clearLocalData()
        repository.setProfilePhotoPath(null)
        repository.setAiEnabled(false)
        profilePhotoStorage.deleteAll()
    }

    private fun runAccountTask(
        task: AccountTask,
        block: suspend () -> Unit,
    ) {
        accountProgress.update { it.copy(isBusy = true, errorMessage = null, failedTask = null) }
        navigation.setLocked(true)
        viewModelScope.launch {
            var failed: AccountTask? = null
            try {
                block()
            } catch (e: TimeoutCancellationException) {
                logger.e(TAG, "Account request timed out", e)
                failed = task
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.e(TAG, "Account request failed", e)
                failed = task
            } finally {
                navigation.setLocked(false)
                accountProgress.update { it.copy(isBusy = false, failedTask = failed) }
            }
        }
    }

    private fun AppSettings.toUiState() = PreferencesUiState(
        themeMode = themeMode,
        accentColor = accentColor,
        fontScale = fontScale,
        profilePhotoPath = profilePhotoPath,
        isAiEnabled = isAiEnabled,
    )

    private companion object {
        const val TAG = "SettingsViewModel"
        val SIGN_IN_TIMEOUT = 10.seconds
    }
}
