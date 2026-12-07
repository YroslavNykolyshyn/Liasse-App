package com.bc.preferences

import com.bc.model.repository.settings.AccentColor
import com.bc.model.repository.settings.ThemeMode

data class PreferencesUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentColor: AccentColor = AccentColor.BROWN,
    val fontScale: Float = 1f,
)