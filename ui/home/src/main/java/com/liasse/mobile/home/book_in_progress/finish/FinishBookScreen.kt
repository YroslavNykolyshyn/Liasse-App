package com.liasse.mobile.home.book_in_progress.finish

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.liasse.mobile.core.R
import com.liasse.mobile.core.widgets.AppBottomBarButton
import com.liasse.mobile.core.widgets.AppCircularLoadingIndicator
import com.liasse.mobile.core.widgets.AppLoadError
import com.liasse.mobile.core.widgets.AppTopBar
import com.liasse.mobile.core.widgets.BookContentLayout
import com.liasse.mobile.core.widgets.ErrorSnackbarEffect
import com.liasse.mobile.model.BookGenre

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FinishBookScreen(
    state: FinishBookUIState,
    genres: List<BookGenre> = emptyList(),
    onAction: (FinishBookUIAction) -> Unit,
) {
    val isKeyBoardVisible = WindowInsets.isImeVisible
    val snackbarHostState = remember { SnackbarHostState() }
    ErrorSnackbarEffect(
        error = state.error,
        snackbarHostState = snackbarHostState,
        onShown = { onAction(FinishBookUIAction.OnErrorShown) },
    )

    Scaffold(
        modifier = Modifier.imePadding(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AppTopBar(
                title = stringResource(R.string.finish_book_in_progress),
                onAction = {
                    onAction(FinishBookUIAction.OnBackPressed)
                },
            )
        },
        bottomBar = {
            AppBottomBarButton(
                visible = isKeyBoardVisible,
                onSaveClicked = { onAction(FinishBookUIAction.OnConfirm) },
                buttonEnabled = state.isSaving || state.isLoading || state.isLoadFailed,
            )
        },
    ) { paddingValues ->
        if (state.isLoading) {
            AppCircularLoadingIndicator()
            return@Scaffold
        }
        if (state.isLoadFailed) {
            AppLoadError(
                message = stringResource(R.string.error_load_book),
                onRetry = { onAction(FinishBookUIAction.OnRetry) },
                modifier = Modifier.padding(paddingValues),
            )
            return@Scaffold
        }

        BookContentLayout(
            isExistingBook = true,
            paddingValues = paddingValues,
            title = state.book?.title ?: "",
            author = state.book?.author ?: "",
            genre = state.book?.genre?.name ?: "",
            rating = state.rating,
            startedDate = state.book?.startedDate,
            finishedDate = System.currentTimeMillis(),
            totalPages = state.totalPages,
            summary = state.summary,
            note = state.note,
            onTitleChanged = {
                // No action needed
            },
            onAuthorChanged = {
                // No action needed
            },
            onRatingChanged = { onAction(FinishBookUIAction.OnRatingChanged(it)) },
            onStartedDateChanged = {
                // No action needed
            },
            onFinishedDateChanged = {
                // No action needed
            },
            onTotalPagesChanged = {
                onAction(FinishBookUIAction.OnTotalPagesChanged(it))
            },
            onSummaryChanged = { onAction(FinishBookUIAction.OnSummaryChanged(it)) },
            onNoteChanged = { onAction(FinishBookUIAction.OnNoteChanged(it)) },
            onCoverChange = {
                // No action needed
            },
            selectedCoverUri = state.book?.coverPath,
            genres = genres,
            selectedGenreId = state.genre?.id,
            onGenreSelected = {
                onAction(FinishBookUIAction.OnGenreChanged(it))
            },
            onAddCustomGenre = {
                onAction(FinishBookUIAction.OnCustomGenreAdded(it))
            },
            onDeleteCustomGenre = {
                onAction(FinishBookUIAction.OnDeleteCustomGenre(it))
            },
            validationErrors = state.validationErrors,
            onShowGenreSheet = {
                onAction(FinishBookUIAction.OnShowGenreSheet)
            },
            onHideGenreSheet = {
                onAction(FinishBookUIAction.OnHideGenreSheet)
            },
            isGenreSheetVisible = state.isGenreSheetVisible,
        )
    }
}
