package com.liasse.mobile.core.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.liasse.mobile.core.R
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.core.theme.AppTheme.colors
import com.liasse.mobile.core.theme.DMSerifDisplay
import com.liasse.mobile.core.utils.BookValidationError
import com.liasse.mobile.core.utils.BookValidationField
import com.liasse.mobile.core.utils.getErrorMessage
import com.liasse.mobile.model.BookGenre
import com.liasse.mobile.core.R as CoreR

@Composable
fun BookContentLayout(
    isEditable: Boolean = true,
    title: String,
    author: String,
    genre: String,
    rating: Float,
    startedDate: Long?,
    finishedDate: Long?,
    totalPages: String,
    summary: String,
    note: String,
    genres: List<BookGenre>,
    selectedGenreId: String?,
    onTitleChanged: (String) -> Unit,
    onAuthorChanged: (String) -> Unit,
    onRatingChanged: (Float) -> Unit,
    onStartedDateChanged: (Long?) -> Unit,
    onFinishedDateChanged: (Long?) -> Unit,
    onTotalPagesChanged: (String) -> Unit,
    onSummaryChanged: (String) -> Unit,
    onNoteChanged: (String) -> Unit,
    onCoverChange: () -> Unit,
    onShowGenreSheet: () -> Unit,
    onHideGenreSheet: () -> Unit,
    onGenreSelected: (BookGenre?) -> Unit,
    onAddCustomGenre: (String) -> Unit,
    onDeleteCustomGenre: (String) -> Unit,
    paddingValues: PaddingValues,
    selectedCoverUri: String?,
    validationErrors: Set<BookValidationError> = emptySet(),
    isExistingBook: Boolean = false,
    isFavorite: Boolean = false,
    isGenreSheetVisible: Boolean = false,
    header: (@Composable () -> Unit)? = null,
) {
    val titleError = validationErrors.getErrorMessage(BookValidationField.TITLE)
    val authorError = validationErrors.getErrorMessage(BookValidationField.AUTHOR)
    val totalPagesError = validationErrors.getErrorMessage(BookValidationField.TOTAL_PAGES)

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
            header?.invoke()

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
                        .then(
                            if (isEditable) {
                                Modifier.clickable(onClick = onCoverChange)
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isExistingBook || !selectedCoverUri.isNullOrBlank()) {
                        AppBookCover(
                            coverPath = selectedCoverUri,
                            title = title,
                            author = author,
                            contentDescription = stringResource(CoreR.string.book_cover_description),
                            modifier = Modifier.fillMaxSize(),
                            shape = RoundedCornerShape(AppTheme.dimensions.cornerRadiusTiny),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.AddPhotoAlternate,
                            contentDescription = stringResource(CoreR.string.add_book_cover),
                            tint = colors.primary,
                            modifier = Modifier.size(AppTheme.dimensions.iconSizeTiny),
                        )
                    }
                }

                if (isEditable) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingNarrow),
                    ) {
                        Text(
                            text = stringResource(CoreR.string.book_cover_headline),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )

                        Text(
                            text = stringResource(CoreR.string.book_cover_description_upload),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.secondary,
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingExtraSmall),
                    ) {
                        if (rating > 0f) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingCompact),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Star,
                                    contentDescription = null,
                                    tint = colors.primary,
                                )

                                Text(
                                    text = rating.toString(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }

                        if (isFavorite) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingCompact),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = colors.favoriteBackground,
                                )

                                Text(
                                    text = stringResource(CoreR.string.book_pinned_label),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.secondary,
                                )
                            }
                        }

                        if (rating <= 0f || !isFavorite) {
                            Text(
                                text = stringResource(CoreR.string.book_quote),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = DMSerifDisplay,
                                    fontStyle = FontStyle.Italic,
                                ),
                                color = colors.secondary,
                            )

                            Text(
                                text = stringResource(CoreR.string.book_quote_source),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondary,
                            )
                        }
                    }
                }
            }

            // Title
            AppTextInput(
                label = stringResource(CoreR.string.book_title_label),
                value = title,
                placeholder = stringResource(CoreR.string.book_title_placeholder),
                onAction = {
                    onTitleChanged(it)
                },
                readOnly = !isEditable,
                isError = titleError != null,
                errorMessage = titleError,
            )

            // Author
            AppTextInput(
                label = stringResource(CoreR.string.book_author_label),
                value = author,
                placeholder = stringResource(CoreR.string.book_author_placeholder),
                onAction = {
                    onAuthorChanged(it)
                },
                readOnly = !isEditable,
                isError = authorError != null,
                errorMessage = authorError,
            )

            // Genre
            if (isEditable) {
                AppGenreInput(
                    label = stringResource(R.string.book_genre_label),
                    value = genre,
                    placeholder = stringResource(R.string.book_genre_placeholder),
                    onClick = onShowGenreSheet,
                )
            } else if (genre.isNotEmpty()) {
                AppTextInput(
                    label = stringResource(R.string.book_genre_label),
                    value = genre,
                    onAction = {},
                    readOnly = true,
                )
            }

            // Personal Rating
            if (isEditable) {
                AppStarRatingBar(
                    label = stringResource(CoreR.string.book_rating_label),
                    rating = rating,
                    onRatingChanged = { onRatingChanged(it) },
                )
            }

            // Reading dates
            if (isEditable || (finishedDate != null && startedDate != null)) {
                AppDataPickerField(
                    startDate = startedDate,
                    endDate = finishedDate,
                    onStartDateChange = { onStartedDateChanged(it) },
                    onEndDateChange = { onFinishedDateChanged(it) },
                    enabled = isEditable,
                )
            }

            // Page Count
            AppNumberInput(
                label = stringResource(R.string.book_page_count_label),
                value = totalPages,
                placeholder = stringResource(R.string.book_page_count_placeholder),
                onAction = {
                    onTotalPagesChanged(it)
                },
                isError = totalPagesError != null,
                errorMessage = totalPagesError,
            )

            // Summary
            if (isEditable || summary.isNotBlank()) {
                AppTextInput(
                    label = stringResource(CoreR.string.book_summary_label),
                    value = summary,
                    placeholder = stringResource(CoreR.string.book_summary_placeholder),
                    singleLine = false,
                    minLines = 3,
                    height = AppTheme.dimensions.summaryInputHeight,
                    onAction = {
                        onSummaryChanged(it)
                    },
                    readOnly = !isEditable,
                )
            }

            // Private note
            if (isEditable || note.isNotBlank()) {
                AppTextInput(
                    label = stringResource(CoreR.string.book_note_label),
                    value = note,
                    placeholder = stringResource(CoreR.string.book_note_placeholder),
                    singleLine = false,
                    minLines = 2,
                    height = AppTheme.dimensions.noteInputHeight,
                    onAction = {
                        onNoteChanged(it)
                    },
                    readOnly = !isEditable,
                )
            }

            if (isGenreSheetVisible) {
                BookGenreBottomSheet(
                    genres = genres,
                    selectedGenreId = selectedGenreId,
                    onGenreSelected = { genreId ->
                        onGenreSelected(genres.firstOrNull { it.id == genreId })
                    },
                    onAddCustomGenre = { onAddCustomGenre(it) },
                    onDeleteCustomGenre = { onDeleteCustomGenre(it) },
                    onDismiss = onHideGenreSheet,
                    isSaving = false,
                    isDeleting = false,
                )
            }
        }
    }
}
