package com.bc.preferences

import androidx.annotation.StringRes
import com.bc.model.repository.settings.AccentColor
import com.bc.model.repository.settings.ThemeMode

sealed interface PreferencesUIAction {
    data object OnPrivacyPolicyClick : PreferencesUIAction
    data object OnAboutClick : PreferencesUIAction
    data object OnContactClick : PreferencesUIAction
    data object OnEasterEggFound : PreferencesUIAction

    // Account
    data object OnGoogleSignInClick : PreferencesUIAction
    data class OnGoogleTokenReceived(val idToken: String, val rawNonce: String) : PreferencesUIAction
    data object OnGoogleSignInCancelled : PreferencesUIAction
    data class OnGoogleSignInFailed(@StringRes val message: Int) : PreferencesUIAction
    data object OnSignOutClick : PreferencesUIAction
    data object OnSyncNowClick : PreferencesUIAction
    data class OnThemeModeChanged(val mode: ThemeMode) : PreferencesUIAction
    data class OnAccentColorChanged(val accent: AccentColor) : PreferencesUIAction
    data class OnFontScaleChanged(val scale: Float) : PreferencesUIAction
}