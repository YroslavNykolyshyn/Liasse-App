package com.liasse.mobile.library.list

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.core.theme.AppTheme.colors
import com.liasse.mobile.core.theme.DMSerifDisplay
import com.liasse.mobile.core.theme.MaterialAppTheme
import com.liasse.mobile.core.utils.plusBottomBar
import com.liasse.mobile.core.widgets.AppAddBookCard
import com.liasse.mobile.core.widgets.AppBookCover
import com.liasse.mobile.core.widgets.AppCircularLoadingIndicator
import com.liasse.mobile.core.widgets.AppLoadError
import com.liasse.mobile.core.widgets.ErrorSnackbarEffect
import com.liasse.mobile.core.widgets.SwipeItemType
import com.liasse.mobile.core.widgets.SwipeableBookItem
import com.liasse.mobile.library.R
import com.liasse.mobile.model.BookGenre
import com.liasse.mobile.core.R as CoreR

@Composable
fun LibraryScreen(
    state: LibraryUiState,
    onAction: (LibraryUIAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    ErrorSnackbarEffect(
        error = state.error,
        snackbarHostState = snackbarHostState,
        onShown = { onAction(LibraryUIAction.OnErrorShown) },
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState, Modifier.padding(PaddingValues().plusBottomBar())) },
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            LibraryToolbar(
                query = state.searchQuery,
                onQueryChange = {
                    onAction(LibraryUIAction.OnSearchChanged(it))
                },
                onSearchStopped = {
                    onAction(LibraryUIAction.OnSearchStopped)
                },
                onAddBookClick = {
                    onAction(LibraryUIAction.OnAddBookClicked)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = AppTheme.dimensions.paddingSmall,
                        vertical = AppTheme.dimensions.paddingExtraSmall,
                    ),
            )
        },
    ) { innerPadding ->
        when {
            state.isLoading -> {
                AppCircularLoadingIndicator()
            }

            state.isLoadFailed -> {
                AppLoadError(
                    message = stringResource(CoreR.string.error_load_books),
                    onRetry = { onAction(LibraryUIAction.OnRetry) },
                    modifier = Modifier.padding(innerPadding),
                )
            }

            state.isLibraryEmpty && state.searchQuery.isBlank() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(AppTheme.dimensions.paddingBig),
                    contentAlignment = Alignment.Center,
                ) {
                    AppAddBookCard(
                        label = stringResource(R.string.library_empty_title),
                        description = stringResource(R.string.library_empty_message),
                        buttonText = stringResource(R.string.library_add_first_book),
                        icon = ImageVector.vectorResource(CoreR.drawable.ic_library),
                        onClick = {
                            onAction(LibraryUIAction.OnAddBookClicked)
                        },
                    )
                }
            }

            state.books.isEmpty() -> {
                EmptyBooksContent(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(
                        start = AppTheme.dimensions.paddingBig,
                        end = AppTheme.dimensions.paddingBig,
                        top = AppTheme.dimensions.paddingMedium,
                        bottom = AppTheme.dimensions.paddingExtraLarge,
                    ).plusBottomBar(),
                    verticalArrangement = Arrangement.spacedBy(
                        AppTheme.dimensions.paddingBig,
                    ),
                ) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingSmall),
                        ) {
                            Text(
                                text = stringResource(R.string.library_eyebrow),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.primary,
                                fontWeight = FontWeight.SemiBold,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Text(
                                    text = stringResource(R.string.library_title),
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontFamily = DMSerifDisplay,
                                    ),
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                )

                                Spacer(modifier = Modifier.width(AppTheme.dimensions.paddingExtraSmall))

                                Text(
                                    text = state.books.size.toString(),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = colors.secondary,
                                )
                            }

                            Text(
                                text = stringResource(R.string.library_description),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                        }
                    }

                    items(
                        items = state.books,
                        key = { it.id },
                    ) { book ->
                        SwipeableBookItem(
                            isFavorite = book.isFavorite,
                            bookId = book.id,
                            startAction = SwipeItemType.Delete,
                            endAction = SwipeItemType.Favorite,
                            onStartAction = { onAction(LibraryUIAction.OnDeleteBook(book.id)) },
                            onEndAction = { onAction(LibraryUIAction.OnFavoriteBookClicked(book.id)) },
                        ) { cardModifier ->
                            LibraryBookItem(
                                onClick = { onAction(LibraryUIAction.OnViewBookClicked(book.id)) },
                                book = book,
                                modifier = cardModifier,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryBookItem(
    book: LibraryBookUiModel,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surfaceVariant)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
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
            modifier = Modifier.size(AppTheme.dimensions.coverSizeLibrary),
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
                maxLines = 1,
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
                    text = book.genre.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                )
            }

            if (book.rating != null && book.rating > 0f) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingCompact),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Star,
                        contentDescription = stringResource(R.string.library_rating_description),
                        tint = colors.primary,
                    )

                    Text(
                        text = book.rating.toString().removeSuffix(".0"),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        if (book.isFavorite) {
            Icon(
                modifier = Modifier.padding(horizontal = AppTheme.dimensions.paddingSmall),
                imageVector = Icons.Default.Favorite,
                contentDescription = null,
                tint = colors.favoriteBackground,
            )
        }
    }
}

@Composable
fun LibraryToolbar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearchStopped: () -> Unit,
    onAddBookClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(AppTheme.dimensions.cornerRadiusLarge)
    val textFieldState = rememberTextFieldState(query)
    val currentQuery by rememberUpdatedState(query)
    val currentOnQueryChange by rememberUpdatedState(onQueryChange)

    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }.collect { text ->
            if (text != currentQuery) currentOnQueryChange(text)
        }
    }

    LaunchedEffect(query) {
        if (textFieldState.text.toString() != query) {
            textFieldState.setTextAndPlaceCursorAtEnd(query)
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = AppTheme.dimensions.inputHeight)
            .background(
                color = colors.bottomBarBackground,
                shape = shape,
            )
            .border(
                width = AppTheme.dimensions.dividerSize,
                color = colors.border,
                shape = shape,
            )
            .padding(horizontal = AppTheme.dimensions.paddingExtraSmall, vertical = AppTheme.dimensions.paddingSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = null,
            tint = colors.secondary,
        )

        BasicTextField(
            state = textFieldState,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = AppTheme.dimensions.paddingExtraSmall),
            lineLimits = TextFieldLineLimits.SingleLine,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = colors.textPrimary,
            ),
            decorator = TextFieldDecorator { innerTextField ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (textFieldState.text.isEmpty()) {
                        Text(
                            text = stringResource(R.string.library_search_hint),
                            color = colors.textHint,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                        )
                    }
                    innerTextField()
                }
            },
        )

        AnimatedContent(
            targetState = query.isNotBlank(),
            transitionSpec = {
                fadeIn() + expandHorizontally() togetherWith
                    fadeOut() + shrinkHorizontally()
            },
            label = "SearchActions",
        ) { isSearching ->
            if (isSearching) {
                ToolbarActionButton(
                    icon = Icons.Default.Close,
                    description = stringResource(R.string.library_clear_search),
                    onClick = {
                        onQueryChange("")
                        onSearchStopped()
                    },
                )
            } else {
                ToolbarActionButton(
                    icon = Icons.Outlined.Add,
                    description = stringResource(R.string.add_book_title),
                    onClick = onAddBookClick,
                )
            }
        }
    }
}

@Composable
private fun ToolbarActionButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(
            contentColor = colors.primary,
            containerColor = colors.surfaceVariant,
        ),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
        )
    }
}

@Composable
private fun EmptyBooksContent(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(AppTheme.dimensions.paddingBig),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Default.SearchOff,
            contentDescription = null,
            modifier = Modifier.size(AppTheme.dimensions.iconSizeHuge),
            tint = MaterialTheme.colorScheme.primary,
        )

        Spacer(Modifier.height(AppTheme.dimensions.paddingMedium))

        Text(
            text = stringResource(R.string.library_empty_title),
            style = MaterialTheme.typography.titleLarge,
        )

        Spacer(Modifier.height(AppTheme.dimensions.paddingSmall))

        Text(
            text = stringResource(R.string.library_search_empty_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LibraryScreenPreview() {
    val items = listOf("item", "item", "item")
    MaterialAppTheme {
        Scaffold(
            bottomBar = {
                NavigationBar(
                    containerColor = colors.bottomBarBackground,
                    contentColor = colors.secondary,
                    windowInsets = NavigationBarDefaults.windowInsets,
                ) {
                    items.forEach { _ ->
                        NavigationBarItem(
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.Image,
                                    contentDescription = "item",
                                )
                            },
                            selected = false,
                            onClick = {},
                            enabled = false,
                            label = { Text(text = "") },
                            alwaysShowLabel = false,
                        )
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier.padding(innerPadding),
            ) {
                LibraryScreen(
                    state = LibraryUiState(
                        isLoading = false,
                        searchQuery = "",
                        books = listOf(
                            LibraryBookUiModel(
                                id = "1",
                                title = "The Midnight Library",
                                author = "Matt Haig",
                                genre = BookGenre("", ""),
                                rating = 4.5f,
                                coverPath = null,
                                bookSummary = "",
                                bookOptionalSummary = "",
                            ),
                            LibraryBookUiModel(
                                id = "2",
                                title = "Atomic Habits",
                                author = "James Clear",
                                genre = BookGenre("", ""),
                                rating = 5f,
                                coverPath = null,
                                bookSummary = "",
                                bookOptionalSummary = "",
                            ),
                            LibraryBookUiModel(
                                id = "3",
                                title = "1984",
                                author = "George Orwell",
                                genre = BookGenre("", ""),
                                rating = 4f,
                                coverPath = null,
                                bookSummary = "",
                                bookOptionalSummary = "",
                            ),
                        ),
                    ),
                    onAction = {},
                )
            }
        }
    }
}
