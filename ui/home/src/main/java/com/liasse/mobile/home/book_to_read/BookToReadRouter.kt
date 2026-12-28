package com.liasse.mobile.home.book_to_read

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun BookToReadRouter(
    bookId: String? = null,
    title: String? = null,
    author: String? = null,
) {
    val viewModel = hiltViewModel<BookToReadViewModel, BookToReadViewModel.Factory> { factory ->
        factory.create(bookId).apply {
            title?.let { onAction(BookToReadUIAction.OnTitleChanged(it)) }
            author?.let { onAction(BookToReadUIAction.OnAuthorChanged(it)) }
        }
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val genres by viewModel.genres.collectAsStateWithLifecycle()
    BookToReadScreen(state = uiState, genres = genres, onAction = viewModel::onAction)
}
