package com.liasse.mobile.library.add

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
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
import com.liasse.mobile.core.widgets.AppModalBottomSheet
import com.liasse.mobile.core.widgets.AppOfflineDialog
import com.liasse.mobile.core.widgets.AppScanIsbnCard
import com.liasse.mobile.core.widgets.AppTopBar
import com.liasse.mobile.core.widgets.BookContentLayout
import com.liasse.mobile.core.widgets.ErrorSnackbarEffect
import com.liasse.mobile.library.R
import com.liasse.mobile.model.BookGenre
import com.liasse.mobile.core.R as CoreR

@Composable
fun AddBookScreen(
    modifier: Modifier = Modifier,
    state: AddBookUiState,
    genres: List<BookGenre> = emptyList(),
    onAction: (AddBookUIAction) -> Unit,
) {
    var showImageSourceSheet by remember {
        mutableStateOf(false)
    }

    val context = LocalContext.current

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        uri?.let {
            onAction(AddBookUIAction.OnCoverSelected(it))
        }
    }

    var cameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        if (success) {
            cameraUri?.let {
                onAction(AddBookUIAction.OnCoverSelected(it))
            }
        }
    }

    val isKeyBoardVisible = WindowInsets.isImeVisible

    val snackbarHostState = remember { SnackbarHostState() }
    ErrorSnackbarEffect(
        error = state.error,
        snackbarHostState = snackbarHostState,
        onShown = { onAction(AddBookUIAction.OnErrorShown) },
    )
    val coverTooLargeMessage = stringResource(CoreR.string.cover_too_large)
    LaunchedEffect(state.isCoverTooLarge) {
        if (state.isCoverTooLarge) {
            snackbarHostState.showSnackbar(coverTooLargeMessage)
            onAction(AddBookUIAction.OnCoverTooLargeShown)
        }
    }

    if (state.isOfflineDialogVisible) {
        AppOfflineDialog(
            message = stringResource(CoreR.string.scan_isbn_offline_message),
            onDismiss = { onAction(AddBookUIAction.OnDismissOfflineDialog) },
        )
    }

    Scaffold(
        modifier = modifier.imePadding(),
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AppTopBar(
                title = stringResource(R.string.add_book_title),
                onAction = {
                    onAction(AddBookUIAction.OnBackClicked)
                },
                enabled = !state.isSaving,
            )
        },
        bottomBar = {
            AppBottomBarButton(
                visible = isKeyBoardVisible,
                onSaveClicked = { onAction(AddBookUIAction.OnSaveClicked) },
                buttonEnabled = state.isSaving,
                readBookCount = state.readBookCount,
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
        },
    ) { paddingValues ->
        BookContentLayout(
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
            onTitleChanged = { onAction(AddBookUIAction.OnTitleChanged(it)) },
            onAuthorChanged = { onAction(AddBookUIAction.OnAuthorChanged(it)) },
            onRatingChanged = { onAction(AddBookUIAction.OnRatingChanged(it)) },
            onStartedDateChanged = { onAction(AddBookUIAction.OnStartedDateChanged(it)) },
            onFinishedDateChanged = { onAction(AddBookUIAction.OnFinishedDateChanged(it)) },
            onTotalPagesChanged = { onAction(AddBookUIAction.OnTotalPagesChanged(it)) },
            onSummaryChanged = { onAction(AddBookUIAction.OnSummaryChanged(it)) },
            onNoteChanged = { onAction(AddBookUIAction.OnNoteChanged(it)) },
            onCoverChange = {
                showImageSourceSheet = true
            },
            onGenreSelected = {
                onAction(AddBookUIAction.OnGenreChanged(it))
            },
            onAddCustomGenre = {
                onAction(AddBookUIAction.OnCustomGenreAdded(it))
            },
            onDeleteCustomGenre = {
                onAction(AddBookUIAction.OnDeleteCustomGenre(it))
            },
            onShowGenreSheet = {
                onAction(AddBookUIAction.OnShowGenreSheet)
            },
            onHideGenreSheet = {
                onAction(AddBookUIAction.OnHideGenreSheet)
            },
            selectedCoverUri = state.bookItem.selectedCoverUri,
            validationErrors = state.validationErrors,
            isGenreSheetVisible = state.isGenreSheetVisible,
            header = {
                AppScanIsbnCard(
                    onClick = { onAction(AddBookUIAction.OnScanIsbnClicked) },
                )
            },
        )

        if (state.isSaving) {
            AppCircularLoadingIndicator()
        }
    }
}
