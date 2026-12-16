package com.liasse.mobile.game

enum class FlightPhase { READY, PLAYING, GAME_OVER }

/**
 * Screen state that changes rarely. The per-frame world is exposed separately so that
 * animation redraws the canvas without recomposing the screen.
 */
data class BookFlightState(
    val phase: FlightPhase = FlightPhase.READY,
    val score: Int = 0,
    val bestScore: Int = 0,
    val isPaused: Boolean = false,
    val isNewRecord: Boolean = false,
)
