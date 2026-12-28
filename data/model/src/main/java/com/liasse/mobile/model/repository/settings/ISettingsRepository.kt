package com.liasse.mobile.model.repository.settings

import kotlinx.coroutines.flow.Flow

interface ISettingsRepository {
    val settings: Flow<AppSettings>

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setAccentColor(accent: AccentColor)

    suspend fun setFontScale(scale: Float)

    suspend fun setProfilePhotoPath(path: String?)

    suspend fun setGuideSeen()

    suspend fun setAiEnabled(enabled: Boolean)
}
