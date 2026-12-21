package com.liasse.mobile.game

sealed interface BookFlightAction {
    data object OnStartClicked : BookFlightAction

    data object OnTap : BookFlightAction

    data object OnScreenPaused : BookFlightAction

    data object OnBackClicked : BookFlightAction
}
