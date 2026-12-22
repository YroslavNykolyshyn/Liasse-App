package com.liasse.mobile.guide

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavKey
import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.model.repository.settings.ISettingsRepository
import com.liasse.mobile.sharedapp.logger.ILogger
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.launch
import java.io.IOException

@HiltViewModel
class GuideViewModel @Inject constructor(
    private val navigation: INavigation,
    private val settingsRepository: ISettingsRepository,
    private val logger: ILogger,
) : ViewModel() {
    init {
        markSeen()
    }

    fun onAction(action: GuideUIAction) {
        when (action) {
            is GuideUIAction.OnOpenDestination -> open(action.destination)
            GuideUIAction.OnClose -> navigation.goBack()
        }
    }

    private fun open(destination: NavKey) {
        val openedFromDestination = destination in navigation.mainBackStack
        if (openedFromDestination) navigation.goBack() else navigation.goTo(destination)
    }

    private fun markSeen() {
        viewModelScope.launch {
            try {
                settingsRepository.setGuideSeen()
            } catch (e: IOException) {
                logger.w(TAG, "Failed to mark the guide as seen", e)
            }
        }
    }

    private companion object {
        const val TAG = "GuideViewModel"
    }
}
