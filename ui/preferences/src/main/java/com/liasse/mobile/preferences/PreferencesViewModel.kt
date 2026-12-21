package com.liasse.mobile.preferences

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liasse.mobile.core.navigation.BookFlight
import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.model.image.ProfilePhotoStorage
import com.liasse.mobile.model.repository.auth.AccountProgress
import com.liasse.mobile.model.repository.auth.AccountTaskError
import com.liasse.mobile.model.repository.auth.IAccountActions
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
    private val accountActions: IAccountActions,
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
            accountActions.progress,
        ) { settings, auth, screen, sync, task ->
            settings.toUiState().copy(account = screen.withTask(task).copy(auth = auth, sync = sync))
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

            PreferencesUIAction.OnGoogleSignInClick -> {
                accountActions.clearError()
                accountProgress.update { it.copy(isBusy = true, errorMessage = null) }
            }
            is PreferencesUIAction.OnGoogleTokenReceived -> {
                accountProgress.update { it.copy(isBusy = false) }
                accountActions.signInWithGoogle(action.idToken, action.rawNonce)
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
                accountActions.deleteAccount()
            }
            PreferencesUIAction.OnSignOutClick ->
                accountProgress.update { it.copy(isSignOutDialogVisible = true) }
            PreferencesUIAction.OnSignOutConfirmed -> {
                accountProgress.update { it.copy(isSignOutDialogVisible = false) }
                accountActions.signOut()
            }
            PreferencesUIAction.OnSignOutDismissed ->
                accountProgress.update { it.copy(isSignOutDialogVisible = false) }
            PreferencesUIAction.OnUnsyncedSignOutConfirmed -> accountActions.signOutDiscardingUnsyncedChanges()
            PreferencesUIAction.OnUnsyncedSignOutDismissed -> accountActions.keepUnsyncedChanges()
            PreferencesUIAction.OnReplaceLocalDataClick ->
                accountProgress.update { it.copy(isReplaceDialogVisible = true) }
            PreferencesUIAction.OnReplaceLocalDataDismissed ->
                accountProgress.update { it.copy(isReplaceDialogVisible = false) }
            PreferencesUIAction.OnReplaceLocalDataConfirmed -> {
                accountProgress.update { it.copy(isReplaceDialogVisible = false) }
                accountActions.replaceLocalData()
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

    private fun AccountUiState.withTask(task: AccountProgress) = copy(
        isBusy = isBusy || task.isBusy,
        unsyncedChanges = task.unsyncedChanges,
        errorMessage = errorMessage ?: task.error?.message,
    )

    private val AccountTaskError.message: Int
        get() = when (this) {
            AccountTaskError.SignIn -> R.string.account_error_sign_in
            AccountTaskError.DeleteAccount -> R.string.account_error_delete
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