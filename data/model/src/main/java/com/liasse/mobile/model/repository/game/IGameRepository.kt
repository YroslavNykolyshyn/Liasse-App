package com.liasse.mobile.model.repository.game

import kotlinx.coroutines.flow.Flow

interface IGameRepository {
    val bookFlightBestScore: Flow<Int>

    /** Stores [score] if it beats the current best. */
    suspend fun submitBookFlightScore(score: Int)
}
