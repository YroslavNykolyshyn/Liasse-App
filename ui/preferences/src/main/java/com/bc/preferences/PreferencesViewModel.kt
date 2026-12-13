package com.bc.preferences

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bc.core.navigation.BookFlight
import com.bc.core.navigation.INavigation
import com.bc.model.repository.settings.AppSettings
import com.bc.model.repository.settings.ISettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: ISettingsRepository,
    private val navigation: INavigation,
) : ViewModel() {

    val uiState: StateFlow<PreferencesUiState> = repository.settings
        .map { it.toUiState() }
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

    private fun AppSettings.toUiState() = PreferencesUiState(
        themeMode = themeMode,
        accentColor = accentColor,
        fontScale = fontScale,
    )

    private companion object {
        const val TAG = "SettingsViewModel"
    }
}