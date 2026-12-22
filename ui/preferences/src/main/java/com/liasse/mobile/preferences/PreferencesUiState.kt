package com.liasse.mobile.preferences

import androidx.annotation.StringRes
import com.liasse.mobile.model.repository.auth.AuthState
import com.liasse.mobile.model.repository.settings.AccentColor
import com.liasse.mobile.model.repository.settings.AppLanguage
import com.liasse.mobile.model.repository.settings.ThemeMode
import com.liasse.mobile.model.repository.sync.SyncStatus

data class PreferencesUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentColor: AccentColor = AccentColor.BROWN,
    val fontScale: Float = 1f,
    val profilePhotoPath: String? = null,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val account: AccountUiState = AccountUiState(),
)

data class AccountUiState(
    val auth: AuthState = AuthState.Unavailable,
    val isBusy: Boolean = false,
    val sync: SyncStatus = SyncStatus(),
    val unsyncedChanges: Int? = null,
    val isSignOutDialogVisible: Boolean = false,
    val isReplaceDialogVisible: Boolean = false,
    val isDeleteDialogVisible: Boolean = false,
    @StringRes val errorMessage: Int? = null,
    val failedTask: AccountTask? = null,
)

enum class AccountTask { SignIn, SignOut, SignOutDiscardingChanges, DeleteAccount, ReplaceLocalData }
