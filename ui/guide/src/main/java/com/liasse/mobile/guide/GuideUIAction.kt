package com.liasse.mobile.guide

import androidx.navigation3.runtime.NavKey

sealed interface GuideUIAction {
    data class OnOpenDestination(
        val destination: NavKey,
    ) : GuideUIAction

    data object OnClose : GuideUIAction
}
