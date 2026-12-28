package com.liasse.mobile.preferences

import android.net.Uri
import androidx.annotation.StringRes
import com.liasse.mobile.model.repository.settings.AccentColor
import com.liasse.mobile.model.repository.settings.ThemeMode

sealed interface PreferencesUIAction {
    data object OnPrivacyPolicyClick : PreferencesUIAction

    data object OnAboutClick : PreferencesUIAction

    data object OnContactClick : PreferencesUIAction

    data object OnEasterEggFound : PreferencesUIAction

    data object OnGuideClick : PreferencesUIAction

    data object OnGoodreadsImportClick : PreferencesUIAction

    // Account
    data object OnGoogleSignInClick : PreferencesUIAction

    data class OnGoogleTokenReceived(
        val idToken: String,
        val rawNonce: String,
    ) : PreferencesUIAction

    data object OnGoogleSignInCancelled : PreferencesUIAction

    data class OnGoogleSignInFailed(
        @StringRes val message: Int,
    ) : PreferencesUIAction

    data object OnEditAvatarClick : PreferencesUIAction

    data class OnProfilePhotoPicked(
        val uri: Uri,
    ) : PreferencesUIAction

    data object OnSignOutClick : PreferencesUIAction

    data object OnDeleteAccountClick : PreferencesUIAction

    data object OnDeleteAccountConfirmed : PreferencesUIAction

    data object OnDeleteAccountDismissed : PreferencesUIAction

    data object OnSignOutConfirmed : PreferencesUIAction

    data object OnSignOutDismissed : PreferencesUIAction

    data object OnUnsyncedSignOutConfirmed : PreferencesUIAction

    data object OnUnsyncedSignOutDismissed : PreferencesUIAction

    data object OnReplaceLocalDataClick : PreferencesUIAction

    data object OnReplaceLocalDataConfirmed : PreferencesUIAction

    data object OnReplaceLocalDataDismissed : PreferencesUIAction

    data object OnFailedTaskRetry : PreferencesUIAction

    data object OnFailedTaskDismissed : PreferencesUIAction

    data class OnAiEnabledChanged(
        val enabled: Boolean,
    ) : PreferencesUIAction

    data class OnThemeModeChanged(
        val mode: ThemeMode,
    ) : PreferencesUIAction

    data class OnAccentColorChanged(
        val accent: AccentColor,
    ) : PreferencesUIAction

    data class OnFontScaleChanged(
        val scale: Float,
    ) : PreferencesUIAction
}
