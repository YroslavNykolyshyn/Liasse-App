package com.liasse.mobile.home.book_to_read

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import coil3.compose.AsyncImage
import com.liasse.mobile.core.R
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.core.theme.AppTheme.colors
import com.liasse.mobile.core.utils.BookValidationField
import com.liasse.mobile.core.utils.CameraImageProvider.createImageUri
import com.liasse.mobile.core.utils.getErrorMessage
import com.liasse.mobile.core.widgets.AppBottomBarButton
import com.liasse.mobile.core.widgets.AppCircularLoadingIndicator
import com.liasse.mobile.core.widgets.AppGenreInput
import com.liasse.mobile.core.widgets.AppLoadError
import com.liasse.mobile.core.widgets.AppModalBottomSheet
import com.liasse.mobile.core.widgets.AppNumberInput
import com.liasse.mobile.core.widgets.AppOfflineDialog
import com.liasse.mobile.core.widgets.AppScanIsbnCard
import com.liasse.mobile.core.widgets.AppTextInput
import com.liasse.mobile.core.widgets.AppTopBar
import com.liasse.mobile.core.widgets.BookGenreBottomSheet
import com.liasse.mobile.core.widgets.ErrorSnackbarEffect
import com.liasse.mobile.model.BookGenre

@Composable
fun BookToReadScreen(
    state: BookToReadState,
    genres: List<BookGenre> = emptyList(),
    onAction: (BookToReadUIAction) -> Unit,
) {
    var showImageSourceSheet by remember {
        mutableStateOf(false)
    }

    val context = LocalContext.current

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        uri?.let {
            onAction(BookToReadUIAction.OnCoverSelected(it))
        }
    }

    var cameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        if (success) {
            cameraUri?.let {
                onAction(BookToReadUIAction.OnCoverSelected(it))
            }
        }
    }

    val isKeyBoardVisible = WindowInsets.isImeVisible

    val item = state.bookToReadItem

    val titleError = state.validationErrors.getErrorMessage(BookValidationField.TITLE)
    val authorError = state.validationErrors.getErrorMessage(BookValidationField.AUTHOR)
    val totalPagesError = state.validationErrors.getErrorMessage(BookValidationField.TOTAL_PAGES)

    val snackbarHostState = remember { SnackbarHostState() }
    ErrorSnackbarEffect(
        error = state.error,
        snackbarHostState = snackbarHostState,
        onShown = { onAction(BookToReadUIAction.OnErrorShown) },
    )
    val coverTooLargeMessage = stringResource(R.string.cover_too_large)
    LaunchedEffect(state.isCoverTooLarge) {
        if (state.isCoverTooLarge) {
            snackbarHostState.showSnackbar(coverTooLargeMessage)
            onAction(BookToReadUIAction.OnCoverTooLargeShown)
        }
    }

    if (state.isOfflineDialogVisible) {
        AppOfflineDialog(
            message = stringResource(R.string.scan_isbn_offline_message),
            onDismiss = { onAction(BookToReadUIAction.OnDismissOfflineDialog) },
        )
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AppTopBar(
                title = stringResource(if (state.isEditing) R.string.edit_book else R.string.add_book_to_read),
                onAction = {
                    onAction(BookToReadUIAction.OnBackClicked)
                },
            )
        },
        bottomBar = {
            AppBottomBarButton(
                visible = isKeyBoardVisible,
                onSaveClicked = { onAction(BookToReadUIAction.OnSaveClicked) },
                buttonEnabled = state.isSaving || state.isLoading || state.isLoadFailed,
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
        if (state.isLoading) {
            AppCircularLoadingIndicator()
            return@Scaffold
        }
        if (state.isLoadFailed) {
            AppLoadError(
                message = stringResource(R.string.error_load_book),
                onRetry = { onAction(BookToReadUIAction.OnRetry) },
                modifier = Modifier.padding(paddingValues),
            )
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            HorizontalDivider(color = colors.border)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        horizontal = AppTheme.dimensions.paddingBig,
                        vertical = AppTheme.dimensions.paddingExtraMedium,
                    ),
                verticalArrangement = Arrangement.spacedBy(
                    AppTheme.dimensions.paddingBig,
                ),
            ) {
                if (!state.isEditing) {
                    AppScanIsbnCard(
                        onClick = { onAction(BookToReadUIAction.OnScanIsbnClicked) },
                    )
                }

                // Cover
                Row(
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingWide),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(AppTheme.dimensions.coverSizeEditor)
                            .clip(RoundedCornerShape(AppTheme.dimensions.cornerRadiusTiny))
                            .background(colors.accent)
                            .clickable(onClick = { showImageSourceSheet = true }),
                        contentAlignment = Alignment.Center,
                    ) {
                        val coverModel = item.selectedCoverUri ?: item.coverPath
                        if (!coverModel.isNullOrBlank()) {
                            AsyncImage(
                                model = coverModel,
                                contentDescription = stringResource(R.string.book_cover_description),
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.AddPhotoAlternate,
                                contentDescription = stringResource(R.string.add_book_cover),
                                tint = colors.primary,
                                modifier = Modifier.size(AppTheme.dimensions.iconSizeTiny),
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingNarrow),
                    ) {
                        Text(
                            text = stringResource(R.string.book_cover_headline),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )

                        Text(
                            text = stringResource(R.string.book_cover_description_upload),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.secondary,
                        )
                    }
                }

                // Title
                AppTextInput(
                    label = stringResource(R.string.book_title_label),
                    value = item.name,
                    placeholder = stringResource(R.string.book_title_placeholder),
                    onAction = {
                        onAction(BookToReadUIAction.OnTitleChanged(it))
                    },
                    isError = titleError != null,
                    errorMessage = titleError,
                )

                // Author
                AppTextInput(
                    label = stringResource(R.string.book_author_label),
                    value = item.author,
                    placeholder = stringResource(R.string.book_author_placeholder),
                    onAction = {
                        onAction(BookToReadUIAction.OnAuthorChanged(it))
                    },
                    isError = authorError != null,
                    errorMessage = authorError,
                )

                // Genre
                AppGenreInput(
                    label = stringResource(R.string.book_genre_label),
                    value = state.bookToReadItem.genre?.name ?: "",
                    placeholder = stringResource(R.string.book_genre_placeholder),
                    onClick = { onAction(BookToReadUIAction.OnShowGenreSheet) },
                )

                // Page Count
                AppNumberInput(
                    label = stringResource(R.string.book_page_count_label),
                    value = item.totalPages,
                    placeholder = stringResource(R.string.book_page_count_placeholder),
                    onAction = {
                        onAction(BookToReadUIAction.OnPageChanged(it))
                    },
                    isError = totalPagesError != null,
                    errorMessage = totalPagesError,
                )

                if (state.isGenreSheetVisible) {
                    BookGenreBottomSheet(
                        genres = genres,
                        selectedGenreId = state.bookToReadItem.genre?.id,
                        onGenreSelected = { genreId ->
                            onAction(BookToReadUIAction.OnGenreSelected(genres.firstOrNull { it.id == genreId }))
                        },
                        onAddCustomGenre = { onAction(BookToReadUIAction.OnAddCustomGenre(it)) },
                        onDeleteCustomGenre = { onAction(BookToReadUIAction.OnDeleteCustomGenre(it)) },
                        onDismiss = { onAction(BookToReadUIAction.OnHideGenreSheet) },
                        isSaving = false,
                        isDeleting = false,
                    )
                }
            }
        }
    }
}
