package com.liasse.mobile.library.edit

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.liasse.mobile.core.theme.AppTheme.colors
import com.liasse.mobile.core.utils.CameraImageProvider.createImageUri
import com.liasse.mobile.core.widgets.AppBottomBarButton
import com.liasse.mobile.core.widgets.AppCircularLoadingIndicator
import com.liasse.mobile.core.widgets.AppLoadError
import com.liasse.mobile.core.widgets.AppModalBottomSheet
import com.liasse.mobile.core.widgets.AppTopBar
import com.liasse.mobile.core.widgets.BookContentLayout
import com.liasse.mobile.core.widgets.ErrorSnackbarEffect
import com.liasse.mobile.library.R
import com.liasse.mobile.model.BookGenre
import com.liasse.mobile.core.R as CoreR

@Composable
fun EditLibraryBookScreen(
    modifier: Modifier = Modifier,
    state: EditLibraryBookUIState,
    genres: List<BookGenre> = emptyList(),
    onAction: (EditLibraryBookUIAction) -> Unit,
) {
    var showImageSourceSheet by remember {
        mutableStateOf(false)
    }

    val context = LocalContext.current

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        uri?.let {
            onAction(EditLibraryBookUIAction.OnCoverSelected(it))
        }
    }

    var cameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        if (success) {
            cameraUri?.let {
                onAction(EditLibraryBookUIAction.OnCoverSelected(it))
            }
        }
    }

    val isKeyBoardVisible = WindowInsets.isImeVisible

    val snackbarHostState = remember { SnackbarHostState() }
    ErrorSnackbarEffect(
        error = state.error,
        snackbarHostState = snackbarHostState,
        onShown = { onAction(EditLibraryBookUIAction.OnErrorShown) },
    )
    val coverTooLargeMessage = stringResource(CoreR.string.cover_too_large)
    LaunchedEffect(state.isCoverTooLarge) {
        if (state.isCoverTooLarge) {
            snackbarHostState.showSnackbar(coverTooLargeMessage)
            onAction(EditLibraryBookUIAction.OnCoverTooLargeShown)
        }
    }

    Scaffold(
        modifier = modifier.imePadding(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = colors.background,
        topBar = {
            AppTopBar(
                title = if (state.isEditing) {
                    stringResource(R.string.edit_book_title)
                } else {
                    stringResource(
                        R.string.view_book_title,
                    )
                },
                onAction = {
                    onAction(EditLibraryBookUIAction.BackClicked)
                },
                enabled = !state.isLoading && !state.isSaving,
                showEditAction = !state.isEditing && !state.isLoadFailed,
                onEditClick = {
                    onAction(EditLibraryBookUIAction.OnEditClicked)
                },
            )
        },
        bottomBar = {
            if (state.isEditing) {
                AppBottomBarButton(
                    visible = isKeyBoardVisible,
                    onSaveClicked = { onAction(EditLibraryBookUIAction.OnSaveClicked) },
                    buttonEnabled = state.isLoading || state.isSaving,
                )

                AppModalBottomSheet(
                    visible = showImageSourceSheet,
                    onGalleryClick = {
                        showImageSourceSheet = false

                        galleryLauncher.launch(
                            PickVisualMediaRequest(
                                ActivityResultContracts.PickVisualMedia.ImageOnly,
                            ),
                        )
                    },
                    onCameraClick = {
                        showImageSourceSheet = false

                        val uri = createImageUri(context)
                        cameraUri = uri
                        cameraLauncher.launch(uri)
                    },
                    onDismiss = {
                        showImageSourceSheet = false
                    },
                )
            }
        },
    ) { paddingValues ->
        if (state.isLoading) {
            AppCircularLoadingIndicator()
        } else if (state.isLoadFailed) {
            AppLoadError(
                message = stringResource(CoreR.string.error_load_book),
                onRetry = { onAction(EditLibraryBookUIAction.OnRetry) },
                modifier = Modifier.padding(paddingValues),
            )
        } else {
            BookContentLayout(
                isEditable = state.isEditing,
                isExistingBook = true,
                paddingValues = paddingValues,
                title = state.bookItem.title,
                author = state.bookItem.author,
                genre = state.bookItem.genre?.name ?: "",
                genres = genres,
                selectedGenreId = state.bookItem.genre?.id,
                rating = state.bookItem.rating,
                startedDate = state.bookItem.startedDate,
                finishedDate = state.bookItem.finishedDate,
                totalPages = state.bookItem.totalPages,
                summary = state.bookItem.summary,
                note = state.bookItem.note,
                isFavorite = state.bookItem.isFavorite,
                onTitleChanged = { onAction(EditLibraryBookUIAction.OnTitleChanged(it)) },
                onAuthorChanged = { onAction(EditLibraryBookUIAction.OnAuthorChanged(it)) },
                onRatingChanged = { onAction(EditLibraryBookUIAction.OnRatingChanged(it)) },
                onStartedDateChanged = { onAction(EditLibraryBookUIAction.OnStartedDateChanged(it)) },
                onFinishedDateChanged = { onAction(EditLibraryBookUIAction.OnFinishedDateChanged(it)) },
                onTotalPagesChanged = { onAction(EditLibraryBookUIAction.OnTotalPagesChanged(it)) },
                onSummaryChanged = { onAction(EditLibraryBookUIAction.OnSummaryChanged(it)) },
                onNoteChanged = { onAction(EditLibraryBookUIAction.OnNoteChanged(it)) },
                onCoverChange = {
                    showImageSourceSheet = true
                },
                onGenreSelected = { onAction(EditLibraryBookUIAction.OnGenreChanged(it)) },
                onAddCustomGenre = { onAction(EditLibraryBookUIAction.OnCustomGenreAdded(it)) },
                onDeleteCustomGenre = { onAction(EditLibraryBookUIAction.OnDeleteCustomGenre(it)) },
                onShowGenreSheet = {
                    onAction(EditLibraryBookUIAction.OnShowGenreSheet)
                },
                onHideGenreSheet = {
                    onAction(EditLibraryBookUIAction.OnHideGenreSheet)
                },
                selectedCoverUri = state.bookItem.selectedCoverUri
                    ?: state.bookItem.bookCover,
                validationErrors = state.validationErrors,
                isGenreSheetVisible = state.isGenreSheetVisible,
            )
        }
    }
}
