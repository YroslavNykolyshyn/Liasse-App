package com.liasse.mobile.home.book_in_progress.add

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liasse.mobile.home.book_in_progress.BookInProgressUIAction
import com.liasse.mobile.home.book_in_progress.BookInProgressViewModel

@Composable
fun BookInProgressRouter(
    bookId: String? = null,
    title: String? = null,
    author: String? = null,
) {
    val viewModel = hiltViewModel<BookInProgressViewModel, BookInProgressViewModel.Factory> { factory ->
        factory.create(bookId).apply {
            title?.let { onAction(BookInProgressUIAction.OnTitleChanged(it)) }
            author?.let { onAction(BookInProgressUIAction.OnAuthorChanged(it)) }
        }
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val genres by viewModel.genres.collectAsStateWithLifecycle()

    BookInProgressScreen(state = uiState, genres = genres, onAction = viewModel::onAction)
}
