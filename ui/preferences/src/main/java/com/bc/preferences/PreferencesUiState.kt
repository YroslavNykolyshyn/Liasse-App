package com.bc.preferences

import androidx.annotation.StringRes
import com.bc.model.repository.auth.AuthState
import com.bc.model.repository.sync.SyncStatus
import com.bc.model.repository.settings.AccentColor
import com.bc.model.repository.settings.ThemeMode

data class PreferencesUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentColor: AccentColor = AccentColor.BROWN,
    val fontScale: Float = 1f,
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
)