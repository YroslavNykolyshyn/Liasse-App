package com.liasse.mobile.preferences

import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liasse.mobile.core.navigation.BookFlight
import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.model.image.ProfilePhotoStorage
import com.liasse.mobile.model.repository.auth.AuthState
import com.liasse.mobile.model.repository.auth.IAuthRepository
import com.liasse.mobile.model.repository.settings.AppSettings
import com.liasse.mobile.model.repository.settings.ISettingsRepository
import com.liasse.mobile.model.repository.sync.ISyncController
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: ISettingsRepository,
    private val navigation: INavigation,
    private val authRepository: IAuthRepository,
    private val syncController: ISyncController,
    private val profilePhotoStorage: ProfilePhotoStorage,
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

            PreferencesUIAction.OnEasterEggFound -> navigation.goTo(BookFlight)

            PreferencesUIAction.OnGoogleSignInClick ->
                accountProgress.update { it.copy(isBusy = true, errorMessage = null) }
            is PreferencesUIAction.OnGoogleTokenReceived -> runAccountTask {
                authRepository.signInWithGoogle(action.idToken, action.rawNonce)
                accountProgress.update {
                    if (it.isDeletePendingSignIn) {
                        it.copy(isDeletePendingSignIn = false, isDeleteDialogVisible = true)
                    } else {
                        it
                    }
                }
            }
            PreferencesUIAction.OnGoogleSignInCancelled ->
                accountProgress.update { it.copy(isBusy = false, isDeletePendingSignIn = false) }
            is PreferencesUIAction.OnGoogleSignInFailed ->
                accountProgress.update {
                    it.copy(isBusy = false, isDeletePendingSignIn = false, errorMessage = action.message)
                }
            PreferencesUIAction.OnDeleteAccountClick ->
                if (uiState.value.account.auth is AuthState.SignedIn) {
                    accountProgress.update { it.copy(isDeleteDialogVisible = true) }
                } else {
                    accountProgress.update { it.copy(isDeletePendingSignIn = true) }
                }
            PreferencesUIAction.OnDeleteAccountDismissed ->
                accountProgress.update { it.copy(isDeleteDialogVisible = false) }
            PreferencesUIAction.OnDeleteAccountConfirmed -> {
                accountProgress.update { it.copy(isDeleteDialogVisible = false) }
                runAccountTask(R.string.account_error_delete) {
                    authRepository.deleteAccount()
                    clearLocalAccountData()
                }
            }
            PreferencesUIAction.OnSignOutClick ->
                accountProgress.update { it.copy(isSignOutDialogVisible = true) }
            PreferencesUIAction.OnSignOutConfirmed -> {
                accountProgress.update { it.copy(isSignOutDialogVisible = false) }
                runAccountTask {
                    val unsynced = syncController.syncBeforeSignOut()
                    if (unsynced > 0) {
                        accountProgress.update { it.copy(unsyncedChanges = unsynced) }
                    } else {
                        signOutAndClear()
                    }
                }
            }
            PreferencesUIAction.OnSignOutDismissed ->
                accountProgress.update { it.copy(isSignOutDialogVisible = false) }
            PreferencesUIAction.OnUnsyncedSignOutConfirmed -> {
                accountProgress.update { it.copy(unsyncedChanges = null) }
                runAccountTask { signOutAndClear() }
            }
            PreferencesUIAction.OnUnsyncedSignOutDismissed ->
                accountProgress.update { it.copy(unsyncedChanges = null) }
            PreferencesUIAction.OnReplaceLocalDataClick ->
                accountProgress.update { it.copy(isReplaceDialogVisible = true) }
            PreferencesUIAction.OnReplaceLocalDataDismissed ->
                accountProgress.update { it.copy(isReplaceDialogVisible = false) }
            PreferencesUIAction.OnReplaceLocalDataConfirmed -> {
                accountProgress.update { it.copy(isReplaceDialogVisible = false) }
                runAccountTask { syncController.replaceLocalData() }
            }
            PreferencesUIAction.OnEditAvatarClick -> Unit
            is PreferencesUIAction.OnProfilePhotoPicked -> save {
                val path = profilePhotoStorage.save(action.uri)
                repository.setProfilePhotoPath(path)
            }

            // Navigation is handled by SettingsRoute, not here.
            PreferencesUIAction.OnPrivacyPolicyClick,
            PreferencesUIAction.OnAboutClick,
            PreferencesUIAction.OnContactClick -> Unit
        }
    }

    private fun save(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                Log.e(TAG, "Failed to save setting", e)
            }
        }
    }

    private suspend fun signOutAndClear() {
        authRepository.signOut()
        clearLocalAccountData()
    }

    private suspend fun clearLocalAccountData() {
        syncController.clearLocalData()
        repository.setProfilePhotoPath(null)
        profilePhotoStorage.deleteAll()
    }

    private fun runAccountTask(@StringRes errorMessage: Int = R.string.account_error_sign_in, block: suspend () -> Unit) {
        accountProgress.update { it.copy(isBusy = true, errorMessage = null) }
        viewModelScope.launch {
            var error: Int? = null
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Account request failed", e)
                error = errorMessage
            }
            accountProgress.update { it.copy(isBusy = false, errorMessage = error) }
        }
    }

    private fun AppSettings.toUiState() = PreferencesUiState(
        themeMode = themeMode,
        accentColor = accentColor,
        fontScale = fontScale,
        profilePhotoPath = profilePhotoPath,
    )

    private companion object {
        const val TAG = "SettingsViewModel"
    }
}