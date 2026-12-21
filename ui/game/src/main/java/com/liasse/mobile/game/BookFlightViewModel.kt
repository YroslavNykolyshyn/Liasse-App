package com.liasse.mobile.game

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.game.engine.BookFlightEngine
import com.liasse.mobile.game.engine.BookFlightWorld
import com.liasse.mobile.model.di.ApplicationScope
import com.liasse.mobile.model.repository.game.IGameRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

@HiltViewModel
class BookFlightViewModel @Inject constructor(
    private val navigation: INavigation,
    private val repository: IGameRepository,
    // Saving must outlive the screen: the player may leave right after a record.
    @ApplicationScope private val applicationScope: CoroutineScope,
) : ViewModel() {
    private val engine = BookFlightEngine()

    private val _uiState = MutableStateFlow(BookFlightState())
    val uiState: StateFlow<BookFlightState> = _uiState.asStateFlow()

    private val _world = MutableStateFlow(BookFlightWorld())
    val world: StateFlow<BookFlightWorld> = _world.asStateFlow()

    /** The record to beat, captured when a run starts. */
    private var bestBeforeRun = 0

    init {
        repository.bookFlightBestScore
            .onEach { stored ->
                _uiState.update { it.copy(bestScore = maxOf(stored, it.bestScore)) }
            }
            .launchIn(viewModelScope)
    }

    fun onAction(action: BookFlightAction) {
        when (action) {
            BookFlightAction.OnStartClicked -> startRun()
            BookFlightAction.OnTap -> tap()
            BookFlightAction.OnScreenPaused -> pause()
            BookFlightAction.OnBackClicked -> navigation.goBack()
        }
    }

    /** Called once per display frame while the screen is resumed. */
    fun onFrame(
        deltaSeconds: Float,
        worldWidth: Float,
    ) {
        val state = _uiState.value
        when {
            state.phase == FlightPhase.READY ->
                _world.value = engine.idle(_world.value, deltaSeconds)

            state.phase == FlightPhase.PLAYING && !state.isPaused -> {
                val next = engine.step(_world.value, deltaSeconds, worldWidth)
                _world.value = next
                if (next.score != state.score) onScored(next.score)
                if (next.isCrashed) finishRun()
            }
        }
    }

    private fun startRun() {
        bestBeforeRun = _uiState.value.bestScore
        _world.value = engine.flap(BookFlightWorld())
        _uiState.update {
            it.copy(phase = FlightPhase.PLAYING, score = 0, isPaused = false, isNewRecord = false)
        }
    }

    private fun tap() {
        if (_uiState.value.phase != FlightPhase.PLAYING) return
        _uiState.update { it.copy(isPaused = false) }
        _world.value = engine.flap(_world.value)
    }

    private fun pause() {
        if (_uiState.value.phase != FlightPhase.PLAYING) return
        _uiState.update { it.copy(isPaused = true) }
        saveScore()
    }

    private fun onScored(score: Int) {
        _uiState.update { it.copy(score = score, bestScore = maxOf(score, it.bestScore)) }
    }

    private fun finishRun() {
        _uiState.update {
            it.copy(phase = FlightPhase.GAME_OVER, isNewRecord = it.score > bestBeforeRun)
        }
        saveScore()
    }

    private fun saveScore() {
        val score = _uiState.value.score
        if (score == 0) return
        applicationScope.launch {
            try {
                repository.submitBookFlightScore(score)
            } catch (e: IOException) {
                Log.e(TAG, "Failed to save best score", e)
            }
        }
    }

    override fun onCleared() {
        saveScore()
    }

    private companion object {
        const val TAG = "BookFlightViewModel"
    }
}
