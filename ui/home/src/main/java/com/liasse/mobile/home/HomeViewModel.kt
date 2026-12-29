package com.liasse.mobile.home

import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liasse.mobile.core.navigation.AddBookInProgress
import com.liasse.mobile.core.navigation.AddBookToRead
import com.liasse.mobile.core.navigation.EditBookInProgress
import com.liasse.mobile.core.navigation.EditBookToRead
import com.liasse.mobile.core.navigation.FinishBook
import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.core.navigation.ViewAllToReadBooks
import com.liasse.mobile.core.utils.launchCatching
import com.liasse.mobile.model.BookData
import com.liasse.mobile.model.ReadingStatus
import com.liasse.mobile.model.repository.IBookRepository
import com.liasse.mobile.model.repository.session.IReadingSessionRepository
import com.liasse.mobile.sharedapp.logger.ILogger
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import com.liasse.mobile.core.R as CoreR

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val bookRepository: IBookRepository,
    private val sessionRepository: IReadingSessionRepository,
    private val navigation: INavigation,
    private val logger: ILogger,
) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUIState())
    val uiState: StateFlow<HomeUIState> = _uiState.asStateFlow()

    private var booksJob: Job? = null

    init {
        observeBooks()
        observeActiveSession()
    }

    fun onAction(action: HomeUIAction) {
        when (action) {
            HomeUIAction.OnRetry -> observeBooks()

            HomeUIAction.OnErrorShown -> _uiState.update { it.copy(error = null) }

            HomeUIAction.OnAddBookInProgress -> {
                navigation.goTo(AddBookInProgress)
            }

            is HomeUIAction.OnCurrentPageChanged -> {
                updateReadingProgress(action.value)
            }

            is HomeUIAction.OnFinishBookInProgress -> {
                navigation.goTo(FinishBook(action.id))
            }

            HomeUIAction.OnAddBookToRead -> {
                navigation.goTo(AddBookToRead)
            }

            HomeUIAction.OnViewAllBooks -> {
                navigation.goTo(ViewAllToReadBooks)
            }

            is HomeUIAction.OnEditBookInProgress -> {
                navigation.goTo(EditBookInProgress(action.id))
            }

            is HomeUIAction.OnEditBookToRead -> {
                navigation.goTo(EditBookToRead(action.id))
            }

            is HomeUIAction.OnDeleteBookToRead -> {
                deleteBook(action.book)
            }

            HomeUIAction.OnPickFromShelf -> _uiState.update { it.copy(isShelfPickerVisible = true) }

            HomeUIAction.OnDismissShelfPicker -> _uiState.update { it.copy(isShelfPickerVisible = false) }

            is HomeUIAction.OnStartBookFromShelf -> startBookFromShelf(action.bookId)

            is HomeUIAction.OnMoveToShelf -> {
                moveToShelfFromInProgress(action.book)
            }

            HomeUIAction.OnEndSession -> endSession()

            is HomeUIAction.OnStartSession -> startReadingSession(action.id)
        }
    }

    private fun observeBooks() {
        booksJob?.cancel()
        _uiState.update { it.copy(isLoading = true, isLoadFailed = false) }

        booksJob = viewModelScope.launch {
            combine(
                bookRepository.observeBooks(ReadingStatus.READING),
                bookRepository.observeBooks(ReadingStatus.TO_READ),
            ) { reading, toRead -> reading.firstOrNull() to toRead }
                .catch { error ->
                    logger.e(TAG, "Failed to load books", error)
                    _uiState.update { it.copy(isLoading = false, isLoadFailed = true) }
                }
                .collect { (bookInProgress, booksToRead) ->
                    _uiState.update {
                        it.copy(isLoading = false, bookInProgress = bookInProgress, booksToRead = booksToRead)
                    }
                }
        }
    }

    private fun updateReadingProgress(currentPage: Long) {
        val book = _uiState.value.bookInProgress ?: return

        launchOrShowError("Failed to save the progress of book ${book.id}", CoreR.string.error_save_changes) {
            bookRepository.updateCurrentPage(book.id, currentPage)
        }
    }

    private fun deleteBook(book: BookData) {
        launchOrShowError("Failed to delete book ${book.id}", CoreR.string.error_delete_book) {
            bookRepository.deleteBook(book = book)
        }
    }

    private fun moveToShelfFromInProgress(book: BookData) {
        launchOrShowError("Failed to move book ${book.id} to the shelf", CoreR.string.error_save_changes) {
            bookRepository.moveToShelf(book.id)
        }
    }

    private fun endSession() {
        launchOrShowError("Failed to end the reading session", CoreR.string.error_save_changes) {
            sessionRepository.finish()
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

    private fun startBookFromShelf(bookId: String) {
        val state = _uiState.value
        // Only one book can be in progress, and ignore double taps while saving.
        if (state.bookInProgress != null || state.isStartingBook) return

        viewModelScope.launch {
            _uiState.update { it.copy(isStartingBook = true) }
            try {
                bookRepository.startReading(bookId)
                _uiState.update { it.copy(isShelfPickerVisible = false, isStartingBook = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("HomeViewModel", "Failed to start book $bookId", e)
                _uiState.update {
                    it.copy(isStartingBook = false, error = R.string.home_error_start_book)
                }
            }
        }
    }

    private fun startReadingSession(bookId: String) {
        val state = _uiState.value
        if (state.activeSession != null || state.isStartingSession) return

        viewModelScope.launch {
            _uiState.update { it.copy(isStartingSession = true) }
            try {
                sessionRepository.start(bookId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("TAG", "Failed to start reading session for $bookId", e)
                _uiState.update { it.copy(error = R.string.home_error_start_session) }
            } finally {
                _uiState.update { it.copy(isStartingSession = false) }
            }
        }
    }

    private fun observeActiveSession() {
        viewModelScope.launch {
            sessionRepository.activeSession.collect { session ->
                _uiState.update { it.copy(activeSession = session) }
            }
        }
    }

    private companion object {
        const val TAG = "HomeViewModel"
    }
}
