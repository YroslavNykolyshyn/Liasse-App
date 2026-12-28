package com.liasse.mobile.library.add

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun AddBookRouter(
    title: String? = null,
    author: String? = null,
    viewModel: AddBookViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val genres by viewModel.genres.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.prefill(title, author)
    }

    AddBookScreen(
        state = state,
        genres = genres,
        onAction = viewModel::onAction,
    )
}
