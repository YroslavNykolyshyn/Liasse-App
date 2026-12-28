package com.liasse.mobile.model.repository.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Singleton
class SettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : ISettingsRepository {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val PROFILE_PHOTO = stringPreferencesKey("profile_photo_path")
        val GUIDE_SEEN = booleanPreferencesKey("guide_seen")
        val AI_ENABLED = booleanPreferencesKey("ai_enabled")
    }

    override val settings: Flow<AppSettings> = dataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs ->
            AppSettings(
                themeMode = prefs[Keys.THEME_MODE].toEnumOrDefault(ThemeMode.SYSTEM),
                accentColor = prefs[Keys.ACCENT_COLOR].toEnumOrDefault(AccentColor.BROWN),
                fontScale = (prefs[Keys.FONT_SCALE] ?: 1f).coerceIn(FontScaleRange),
                profilePhotoPath = prefs[Keys.PROFILE_PHOTO],
                isGuideSeen = prefs[Keys.GUIDE_SEEN] ?: false,
                isAiEnabled = prefs[Keys.AI_ENABLED] ?: false,
            )
        }
        .distinctUntilChanged()

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    override suspend fun setAccentColor(accent: AccentColor) {
        dataStore.edit { it[Keys.ACCENT_COLOR] = accent.name }
    }

    override suspend fun setFontScale(scale: Float) {
        dataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(FontScaleRange) }
    }

    override suspend fun setProfilePhotoPath(path: String?) {
        dataStore.edit {
            if (path == null) it.remove(Keys.PROFILE_PHOTO) else it[Keys.PROFILE_PHOTO] = path
        }
    }

    override suspend fun setGuideSeen() {
        dataStore.edit { it[Keys.GUIDE_SEEN] = true }
    }

    override suspend fun setAiEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.AI_ENABLED] = enabled }
    }
}

private inline fun <reified E : Enum<E>> String?.toEnumOrDefault(default: E): E =
    enumValues<E>().firstOrNull { it.name == this } ?: default
