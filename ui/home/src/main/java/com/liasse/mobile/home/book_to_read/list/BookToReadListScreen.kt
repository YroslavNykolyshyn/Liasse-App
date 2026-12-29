package com.liasse.mobile.home.book_to_read.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.core.theme.DMSerifDisplay
import com.liasse.mobile.core.widgets.AppActionButton
import com.liasse.mobile.core.widgets.AppBookCover
import com.liasse.mobile.core.widgets.AppCircularLoadingIndicator
import com.liasse.mobile.core.widgets.AppLoadError
import com.liasse.mobile.core.widgets.AppOfflineDialog
import com.liasse.mobile.core.widgets.AppTopBar
import com.liasse.mobile.core.widgets.ButtonStyle
import com.liasse.mobile.core.widgets.CustomGenreField
import com.liasse.mobile.core.widgets.ErrorSnackbarEffect
import com.liasse.mobile.core.widgets.GenreTile
import com.liasse.mobile.core.widgets.SwipeItemType
import com.liasse.mobile.core.widgets.SwipeableBookItem
import com.liasse.mobile.home.BookToReadUIItem
import com.liasse.mobile.home.R
import com.liasse.mobile.model.BookGenres
import com.liasse.mobile.model.RecommendedBook
import com.liasse.mobile.core.R as CoreR

@Composable
fun BookToReadListScreen(
    uiState: BookToReadListUiState,
    onAction: (BookToReadListUIAction) -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    ErrorSnackbarEffect(
        error = uiState.error,
        snackbarHostState = snackbarHostState,
        onShown = { onAction(BookToReadListUIAction.OnErrorShown) },
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AppTopBar(
                title = stringResource(R.string.to_read_list_title),
                onAction = { onAction(BookToReadListUIAction.OnBackClicked) },
            )
        },
    ) { innerPadding ->
        if (uiState.isLoading) {
            AppCircularLoadingIndicator()
            return@Scaffold
        }
        if (uiState.isLoadFailed) {
            AppLoadError(
                message = stringResource(CoreR.string.error_load_books),
                onRetry = { onAction(BookToReadListUIAction.OnRetry) },
                modifier = Modifier.padding(innerPadding),
            )
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = AppTheme.dimensions.paddingBig),
        ) {
            items(
                items = uiState.books,
                key = { it.id },
            ) { book ->
                SwipeableBookItem(
                    bookId = book.id,
                    startAction = SwipeItemType.Delete,
                    onStartAction = { onAction(BookToReadListUIAction.OnDeleteBookToRead(book)) },
                ) { cardModifier ->
                    BookToReadUIItem(
                        modifier = cardModifier,
                        book = book,
                        onClick = {
                            onAction(BookToReadListUIAction.OnEditBookToRead(book.id))
                        },
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(AppTheme.dimensions.paddingTiny))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingSmall),
                ) {
                    AppActionButton(
                        modifier = Modifier.weight(1f),
                        text = stringResource(R.string.home_add_book),
                        icon = Icons.Default.Add,
                        onClick = {
                            onAction(BookToReadListUIAction.OnAddBookToRead)
                        },
                        style = ButtonStyle.White,
                    )

                    AppActionButton(
                        modifier = Modifier.weight(1f),
                        text = stringResource(R.string.to_read_list_find),
                        onClick = {
                            onAction(BookToReadListUIAction.OnAddRecommendationBook)
                        },
                        style = ButtonStyle.Primary,
                    )
                }
            }

            item {
                if (uiState.recommendation.isVisible) {
                    RecommendationSheet(state = uiState, onAction = onAction)
                }
            }
        }
        if (uiState.isOfflineDialogVisible) {
            AppOfflineDialog(
                message = stringResource(R.string.recommendations_offline_message),
                onDismiss = { onAction(BookToReadListUIAction.OnDismissOfflineDialog) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecommendationSheet(
    state: BookToReadListUiState,
    onAction: (BookToReadListUIAction) -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val bookToReadState = state.recommendation
    val canAddMore = bookToReadState.selectedGenres.size < MAX_GENRES
    val predefinedIds = remember { BookGenres.predefined.map { it.id }.toSet() }
    val customSelected = bookToReadState.selectedGenres.filter { it.id !in predefinedIds }
    val error = bookToReadState.error

    ModalBottomSheet(
        onDismissRequest = { onAction(BookToReadListUIAction.OnDismissRecommendations) },
        sheetState = sheetState,
        containerColor = AppTheme.colors.surface,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding(),
            contentPadding = PaddingValues(
                start = AppTheme.dimensions.paddingMedium,
                end = AppTheme.dimensions.paddingMedium,
                bottom = AppTheme.dimensions.paddingBig,
            ),
            verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingExtraSmall),
        ) {
            item {
                Text(
                    text = stringResource(R.string.recommendations_title),
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = DMSerifDisplay),
                )
            }
            item {
                Text(
                    text = stringResource(
                        R.string.recommendations_genre_limit,
                        MAX_GENRES,
                        bookToReadState.selectedGenres.size,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingSmall),
                    verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingSmall),
                ) {
                    (BookGenres.predefined + customSelected).forEach { genre ->
                        val selected = bookToReadState.selectedGenres.any { it.id == genre.id }
                        GenreTile(
                            label = genre.name,
                            selected = selected,
                            enabled = selected || canAddMore,
                            onClick = { onAction(BookToReadListUIAction.OnGenreToggled(genre)) },
                        )
                    }
                    if (!bookToReadState.isAddingCustomGenre) {
                        GenreTile(
                            label = stringResource(R.string.recommendations_add_genre),
                            selected = false,
                            enabled = canAddMore,
                            outlined = true,
                            leadingIcon = Icons.Default.Add,
                            onClick = { onAction(BookToReadListUIAction.OnAddCustomGenreClicked) },
                        )
                    }
                }
            }

            if (bookToReadState.isAddingCustomGenre) {
                item {
                    CustomGenreField(
                        value = bookToReadState.customGenreInput,
                        onValueChange = { onAction(BookToReadListUIAction.OnCustomGenreInputChanged(it)) },
                        onConfirm = { onAction(BookToReadListUIAction.OnConfirmCustomGenre) },
                        onCancel = { onAction(BookToReadListUIAction.OnCancelCustomGenre) },
                    )
                }
            }

            item {
                Button(
                    onClick = { onAction(BookToReadListUIAction.OnSearchRecommendations) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !bookToReadState.isLoading && !bookToReadState.isSaving &&
                        (
                            bookToReadState.selectedGenres.isNotEmpty() ||
                                bookToReadState.customGenreInput.isNotBlank()
                        ),
                ) { Text(stringResource(R.string.recommendations_search)) }
            }

            if (bookToReadState.isSaving) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }

            when {
                bookToReadState.isLoading -> item {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(AppTheme.dimensions.paddingBig),
                        Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                error != null -> item { Text(stringResource(error), color = MaterialTheme.colorScheme.error) }

                bookToReadState.hasSearched && state.books.isEmpty() -> item {
                    Text(stringResource(R.string.recommendations_empty))
                }

                else -> items(state.recommendation.books, key = { it.id }) { book ->
                    RecommendedBookRow(
                        book = book,
                        onClick = { onAction(BookToReadListUIAction.OnRecommendedBookPicked(book)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RecommendedBookRow(
    book: RecommendedBook,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppTheme.dimensions.cornerRadiusExtraSmall))
            .clickable(onClick = onClick)
            .padding(AppTheme.dimensions.paddingSmall),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingExtraSmall),
    ) {
        AppBookCover(
            coverPath = book.coverUrl,
            title = book.title,
            modifier = Modifier.size(AppTheme.dimensions.coverSizeTiny),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingTinyExtra),
        ) {
            Text(
                book.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                book.author,
                style = MaterialTheme.typography.bodyMedium,
                color = AppTheme.colors.secondary,
            )
            val pages = book.pageCount.toInt()
            Text(
                text = pluralStringResource(R.plurals.book_pages, pages, pages),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

private const val MAX_GENRES = 3
