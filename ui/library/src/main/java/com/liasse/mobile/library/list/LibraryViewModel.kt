package com.liasse.mobile.library.list

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liasse.mobile.core.navigation.AddLibraryBook
import com.liasse.mobile.core.navigation.EditLibraryBook
import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.core.utils.launchCatching
import com.liasse.mobile.model.ReadingStatus
import com.liasse.mobile.model.repository.IBookRepository
import com.liasse.mobile.sharedapp.logger.ILogger
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.collections.map
import com.liasse.mobile.core.R as CoreR

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val navigation: INavigation,
    private val bookRepository: IBookRepository,
    private val logger: ILogger,
) : ViewModel() {
    private val _uiState = MutableStateFlow(LibraryUiState())
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    private var booksJob: Job? = null

    init {
        observeBooks()
    }

    fun onAction(action: LibraryUIAction) {
        when (action) {
            LibraryUIAction.OnRetry -> observeBooks()

            LibraryUIAction.OnErrorShown -> _uiState.update { it.copy(error = null) }

            LibraryUIAction.OnAddBookClicked -> {
                navigation.goTo(AddLibraryBook)
            }

            LibraryUIAction.OnSearchStopped -> onSearchStopped()

            is LibraryUIAction.OnSearchChanged ->
                onSearchChanged(action.query)

            is LibraryUIAction.OnViewBookClicked -> {
                navigation.goTo(EditLibraryBook(action.id))
            }

            is LibraryUIAction.OnFavoriteBookClicked -> {
                updateFavorite(action.id)
            }

            is LibraryUIAction.OnDeleteBook -> {
                deleteBook(action.id)
            }
        }
    }

    @OptIn(FlowPreview::class)
    private fun observeBooks() {
        booksJob?.cancel()
        _uiState.update { it.copy(isLoading = true, isLoadFailed = false) }

        booksJob = viewModelScope.launch {
            combine(
                bookRepository.observeBooks(ReadingStatus.ALREADY_READ),
                uiState.map { it.searchQuery }
                    .distinctUntilChanged()
                    .debounce { query -> if (query.isBlank()) 0L else SEARCH_DEBOUNCE_MILLIS },
            ) { books, query ->
                val found = books.filterBooks(query).map { it.toUiModel() }.sortedByDescending { it.isFavorite }
                found to books.isEmpty()
            }.flowOn(Dispatchers.Default).catch { error ->
                logger.e(TAG, "Failed to load the library", error)
                _uiState.update { it.copy(isLoading = false, isLoadFailed = true) }
            }.collect { (books, isLibraryEmpty) ->
                _uiState.update { libraryUiState ->
                    libraryUiState.copy(
                        books = books,
                        isLibraryEmpty = isLibraryEmpty,
                        isLoading = false,
                    )
                }
            }
        }
    }

    private fun deleteBook(id: String) {
        launchOrShowError("Failed to delete book $id", CoreR.string.error_delete_book) {
            bookRepository.deleteBookById(bookId = id)
        }
    }

    private fun updateFavorite(bookId: String) {
        launchOrShowError("Failed to change the favorite of book $bookId", CoreR.string.error_save_changes) {
            bookRepository.toggleFavorite(bookId)
        }
    }

    private fun launchOrShowError(
        message: String,
        @StringRes error: Int,
        block: suspend () -> Unit,
    ) {
        viewModelScope.launchCatching(
            onError = { e ->
                logger.e(TAG, message, e)
                _uiState.update { it.copy(error = error) }
            },
        ) {
            block()
        }
    }

    private fun onSearchStopped() {
        _uiState.update {
            it.copy(
                searchQuery = "",
            )
        }
    }

    private fun onSearchChanged(query: String) {
        _uiState.update {
            it.copy(searchQuery = query)
        }
    }

    private companion object {
        const val TAG = "LibraryViewModel"
        const val SEARCH_DEBOUNCE_MILLIS = 200L
    }
}
