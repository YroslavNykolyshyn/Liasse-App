package com.liasse.mobile.game

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun BookFlightRouter(
    viewModel: BookFlightViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Not delegated with `by`: the value is only read while drawing.
    val world = viewModel.world.collectAsStateWithLifecycle()

    BookFlightScreen(
        uiState = uiState,
        world = { world.value },
        onFrame = viewModel::onFrame,
        onAction = viewModel::onAction,
    )
}
