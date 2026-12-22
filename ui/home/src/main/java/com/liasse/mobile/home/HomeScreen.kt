package com.liasse.mobile.home

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.core.theme.AppTheme.colors
import com.liasse.mobile.core.theme.DMSerifDisplay
import com.liasse.mobile.core.utils.localizedName
import com.liasse.mobile.core.utils.plusBottomBar
import com.liasse.mobile.core.widgets.AppActionButton
import com.liasse.mobile.core.widgets.AppAddBookCard
import com.liasse.mobile.core.widgets.AppBookCover
import com.liasse.mobile.core.widgets.AppCircularLoadingIndicator
import com.liasse.mobile.core.widgets.ButtonStyle
import com.liasse.mobile.core.widgets.SwipeItemType
import com.liasse.mobile.core.widgets.SwipeableBookItem
import com.liasse.mobile.model.BookData
import com.liasse.mobile.model.repository.session.ReadingSession
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import com.liasse.mobile.core.R as CoreR

@Composable
fun HomeScreen(
    uiState: HomeUIState,
    onAction: (HomeUIAction) -> Unit,
) {
    if (uiState.isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            AppCircularLoadingIndicator()
        }
    } else {
        if (uiState.isShelfPickerVisible) {
            ShelfPickerSheet(
                books = uiState.booksToRead,
                isStarting = uiState.isStartingBook,
                onAction = onAction,
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize(),
            contentPadding = PaddingValues(
                horizontal = AppTheme.dimensions.paddingBig,
                vertical = AppTheme.dimensions.paddingBig,
            ).plusBottomBar(),
            verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingBig),
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.home_current_title),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = DMSerifDisplay,
                        ),
                    )
                }
            }
            item {
                if (uiState.bookInProgress == null) {
                    AppAddBookCard(
                        onClick = {
                            onAction(HomeUIAction.OnAddBookInProgress)
                        },
                        icon = Icons.Default.AutoStories,
                        label = stringResource(R.string.home_current_empty_title),
                        description = stringResource(R.string.home_current_empty_message),
                        buttonText = stringResource(R.string.home_add_book),
                        secondButtonText = if (uiState.booksToRead.isEmpty()) {
                            null
                        } else {
                            stringResource(R.string.home_add_book_from_shelf)
                        },
                        secondOnClick = {
                            onAction(HomeUIAction.OnPickFromShelf)
                        },
                    )
                } else {
                    SwipeableBookItem(
                        bookId = uiState.bookInProgress.id,
                        startAction = SwipeItemType.Move,
                        onStartAction = {
                            onAction(HomeUIAction.OnMoveToShelf(uiState.bookInProgress))
                        },
                    ) { itemModifier ->
                        BookInProgressItem(
                            modifier = itemModifier,
                            book = uiState.bookInProgress,
                            activeSession = uiState.activeSession,
                            isStartingSession = uiState.isStartingSession,
                            isFinishEnable = uiState.isFinishEnable,
                            onUpdateProgress = { onAction(HomeUIAction.OnCurrentPageChanged(it)) },
                            onFinishBook = { onAction(HomeUIAction.OnFinishBookInProgress(uiState.bookInProgress.id)) },
                            onEditBook = { onAction(HomeUIAction.OnEditBookInProgress(uiState.bookInProgress.id)) },
                            onStartSession = { onAction(HomeUIAction.OnStartSession(uiState.bookInProgress.id)) },
                            onEndSession = { onAction(HomeUIAction.OnEndSession) },
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = stringResource(R.string.home_shelf_title),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = DMSerifDisplay,
                            ),
                        )

                        Spacer(modifier = Modifier.width(AppTheme.dimensions.paddingExtraSmall))

                        if (uiState.booksToRead.isNotEmpty()) {
                            Text(
                                text = uiState.booksToRead.size.toString(),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.secondary,
                            )
                        }
                    }

                    if (uiState.booksToRead.isNotEmpty()) {
                        Spacer(modifier = Modifier.weight(1f))

                        TextButton(
                            onClick = {
                                onAction(HomeUIAction.OnViewAllBooks)
                            },
                            contentPadding = PaddingValues(AppTheme.dimensions.emptyPadding),
                        ) {
                            Text(
                                text = stringResource(R.string.home_view_all),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.primary,
                            )

                            Spacer(modifier = Modifier.width(AppTheme.dimensions.paddingTiny))

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = stringResource(R.string.home_view_all_description),
                                tint = colors.primary,
                            )
                        }
                    }
                }
            }

            if (uiState.booksToRead.isEmpty()) {
                item {
                    AppAddBookCard(
                        onClick = {
                            onAction(HomeUIAction.OnAddBookToRead)
                        },
                        icon = Icons.AutoMirrored.Default.MenuBook,
                        label = stringResource(R.string.home_shelf_empty_title),
                        description = stringResource(R.string.home_shelf_empty_message),
                        buttonText = stringResource(R.string.home_add_book_to_read),
                    )
                }
            } else {
                items(
                    items = uiState.booksToRead.take(3),
                    key = { it.id },
                ) { book ->
                    SwipeableBookItem(
                        bookId = book.id,
                        startAction = SwipeItemType.Delete,
                        onStartAction = {
                            onAction(HomeUIAction.OnDeleteBookToRead(book))
                        },
                    ) { cardModifier ->
                        BookToReadUIItem(
                            modifier = cardModifier,
                            book = book,
                            onClick = {
                                onAction(HomeUIAction.OnEditBookToRead(book.id))
                            },
                        )
                    }
                }

                item {
                    AppActionButton(
                        modifier = Modifier.fillMaxWidth(),
                        text = stringResource(R.string.home_add_future_book),
                        icon = Icons.Default.Add,
                        onClick = {
                            onAction(HomeUIAction.OnAddBookToRead)
                        },
                        style = ButtonStyle.White,
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = stringResource(R.string.home_footer),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.secondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun BookInProgressItem(
    book: BookData,
    activeSession: ReadingSession?,
    isStartingSession: Boolean,
    isFinishEnable: Boolean,
    modifier: Modifier = Modifier,
    onUpdateProgress: (Long) -> Unit,
    onFinishBook: () -> Unit,
    onEditBook: () -> Unit,
    onStartSession: () -> Unit,
    onEndSession: () -> Unit,
) {
    val currentPage = book.currentPage ?: 0L
    val totalPages = book.totalPages ?: 0L
    val isSessionActive = activeSession != null && activeSession.book.id == book.id

    val sliderState = rememberSliderState(
        value = currentPage.toFloat(),
        trackRange = 0f..totalPages.toFloat().coerceAtLeast(1f),
    )

    LaunchedEffect(book.id, currentPage) {
        sliderState.value = currentPage.toFloat()
    }

    val progress = if (totalPages > 0) {
        (sliderState.value / totalPages).coerceIn(0f, 1f)
    } else {
        0f
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppTheme.dimensions.cornerRadiusExtraLarge))
            .background(colors.surfaceVariant)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
            .padding(AppTheme.dimensions.paddingExtraMedium),
        verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingBig),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingExtraMedium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppBookCover(
                coverPath = book.coverPath,
                title = book.title,
                author = book.author,
                modifier = Modifier.size(AppTheme.dimensions.coverSizeLarge),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingCompact),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.reading_now).uppercase(),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.primary,
                        fontWeight = FontWeight.SemiBold,
                    )

                    IconButton(
                        onClick = onEditBook,
                        modifier = Modifier.size(AppTheme.dimensions.iconSizeTiny),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(CoreR.string.edit_book),
                            tint = colors.primary,
                        )
                    }
                }

                Text(
                    text = book.title,
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Serif),
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = book.author,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = book.genre?.localizedName() ?: "",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (isSessionActive) {
            SessionStatusRow(session = activeSession)
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingExtraSmall),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        R.string.reading_progress_pages,
                        sliderState.value.roundToInt(),
                        totalPages,
                    ),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )

                Text(
                    text = stringResource(R.string.reading_progress_percent, (progress * 100).roundToInt()),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                )
            }

            Slider(
                state = sliderState,
                enabled = totalPages > 0,
                onValueChange = { value -> sliderState.value = value },
                onValueChangeFinished = {
                    onUpdateProgress(sliderState.value.roundToInt().toLong())
                },
                colors = SliderDefaults.colors(
                    thumbColor = colors.primary,
                    activeTrackColor = colors.primary,
                    inactiveTrackColor = colors.border,
                    activeTickColor = colors.surface,
                    inactiveTickColor = colors.border,
                ),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingExtraSmall),
        ) {
            if (isFinishEnable && !isSessionActive) {
                AppActionButton(
                    text = stringResource(R.string.finish_book),
                    icon = Icons.Default.Check,
                    onClick = onFinishBook,
                    modifier = Modifier.weight(1f),
                    style = ButtonStyle.Surface,
                )
            } else {
                if (isSessionActive) {
                    AppActionButton(
                        text = stringResource(R.string.end_session),
                        icon = Icons.Default.Stop,
                        onClick = onEndSession,
                        modifier = Modifier.weight(1f),
                        style = ButtonStyle.Primary,
                    )
                } else {
                    AppActionButton(
                        text = stringResource(R.string.start_session),
                        icon = Icons.Default.PlayArrow,
                        onClick = { if (!isStartingSession) onStartSession() },
                        modifier = Modifier.weight(1f),
                        style = ButtonStyle.Primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionStatusRow(session: ReadingSession) {
    // Ticks once a second while the row is on screen; stops automatically when it leaves.
    val elapsedMillis by produceState(
        initialValue = System.currentTimeMillis() - session.startedAt,
        key1 = session.startedAt,
    ) {
        while (true) {
            value = System.currentTimeMillis() - session.startedAt
            delay(1_000.milliseconds)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppTheme.dimensions.cornerRadiusSmall))
            .background(colors.surface)
            .padding(horizontal = AppTheme.dimensions.paddingMedium, vertical = AppTheme.dimensions.paddingExtraSmall),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingExtraSmall),
    ) {
        Icon(
            imageVector = Icons.Default.Timer,
            contentDescription = null,
            tint = colors.primary,
        )

        Text(
            text = formatElapsed(elapsedMillis),
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )

        Text(
            text = stringResource(R.string.session_pages_read, session.pagesRead),
            style = MaterialTheme.typography.titleMedium,
            color = colors.primary,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

private fun formatElapsed(millis: Long): String {
    val totalSeconds = (millis / 1000).coerceAtLeast(0)
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

@Composable
fun BookToReadUIItem(
    book: BookData,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable {
                onClick()
            }
            .padding(AppTheme.dimensions.paddingExtraSmall),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingRegular),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppBookCover(
            coverPath = book.coverPath,
            title = book.title,
            author = book.author,
            modifier = Modifier.size(AppTheme.dimensions.coverSizeSmall),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingMini),
        ) {
            Text(
                text = book.title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Clip,
            )

            Text(
                text = book.author,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Clip,
            )

            if (book.genre != null) {
                Text(
                    text = book.genre?.localizedName() ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                )
            }
        }

        book.totalPages?.toInt()?.let { pages ->
            Text(
                text = pluralStringResource(R.plurals.book_pages, pages, pages),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Clip,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShelfPickerSheet(
    books: List<BookData>,
    isStarting: Boolean,
    onAction: (HomeUIAction) -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )

    ModalBottomSheet(
        onDismissRequest = { onAction(HomeUIAction.OnDismissShelfPicker) },
        sheetState = sheetState,
        containerColor = colors.surface,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(
                start = AppTheme.dimensions.paddingMedium,
                end = AppTheme.dimensions.paddingMedium,
                bottom = AppTheme.dimensions.paddingBig,
            ),
            verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingSmall),
        ) {
            item {
                Text(
                    text = stringResource(R.string.shelf_picker_title),
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = DMSerifDisplay),
                )
            }
            if (isStarting) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }

            if (books.isEmpty()) {
                item { Text(stringResource(R.string.shelf_picker_empty)) }
            } else {
                items(books, key = { it.id }) { book ->
                    ShelfBookRow(
                        book = book,
                        enabled = !isStarting,
                        onClick = { onAction(HomeUIAction.OnStartBookFromShelf(book.id)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ShelfBookRow(
    book: BookData,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppTheme.dimensions.cornerRadiusExtraSmall))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(AppTheme.dimensions.paddingSmall),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingExtraSmall),
    ) {
        AppBookCover(
            coverPath = book.coverPath,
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
                color = colors.secondary,
            )
            book.totalPages?.toInt()?.takeIf { it > 0 }?.let { pages ->
                Text(
                    pluralStringResource(R.plurals.book_pages, pages, pages),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Preview
@Composable
fun ReadingActionButtonPreview() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingExtraSmall),
    ) {
        AppActionButton(
            text = stringResource(R.string.update_progress),
            icon = Icons.AutoMirrored.Outlined.MenuBook,
            onClick = { },
            modifier = Modifier.weight(1f),
            style = ButtonStyle.Primary,
        )

        AppActionButton(
            text = stringResource(R.string.finish_book),
            icon = Icons.Default.Check,
            onClick = { },
            modifier = Modifier.weight(1f),
            style = ButtonStyle.Primary,
        )
    }
}
