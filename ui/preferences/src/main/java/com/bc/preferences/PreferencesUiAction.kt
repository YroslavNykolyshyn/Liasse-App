package com.bc.preferences

import com.bc.model.repository.settings.AccentColor
import com.bc.model.repository.settings.ThemeMode

sealed interface PreferencesUIAction {
    data object OnPrivacyPolicyClick : PreferencesUIAction
    data object OnAboutClick : PreferencesUIAction
    data object OnContactClick : PreferencesUIAction
    data object OnEasterEggFound : PreferencesUIAction
    data class OnThemeModeChanged(val mode: ThemeMode) : PreferencesUIAction
    data class OnAccentColorChanged(val accent: AccentColor) : PreferencesUIAction
    data class OnFontScaleChanged(val scale: Float) : PreferencesUIAction
}