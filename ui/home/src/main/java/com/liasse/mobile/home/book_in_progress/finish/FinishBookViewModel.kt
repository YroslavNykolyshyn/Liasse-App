package com.liasse.mobile.home.book_in_progress.finish

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.core.navigation.withLock
import com.liasse.mobile.core.utils.BookValidator
import com.liasse.mobile.core.utils.launchCatching
import com.liasse.mobile.model.BookGenre
import com.liasse.mobile.model.ReadingStatus
import com.liasse.mobile.model.repository.IBookRepository
import com.liasse.mobile.sharedapp.logger.ILogger
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import com.liasse.mobile.core.R as CoreR

@HiltViewModel(assistedFactory = FinishBookViewModel.Factory::class)
class FinishBookViewModel @AssistedInject constructor(
    @Assisted val bookId: String,
    private val bookRepository: IBookRepository,
    private val navigation: INavigation,
    private val logger: ILogger,
) : ViewModel() {
    @AssistedFactory
    interface Factory {
        fun create(bookId: String): FinishBookViewModel
    }

    private val _uiState = MutableStateFlow(FinishBookUIState())
    val uiState = _uiState.asStateFlow()
    val genres: StateFlow<List<BookGenre>> = bookRepository.genres

    init {
        loadBook()
    }

    fun onAction(action: FinishBookUIAction) {
        when (action) {
            FinishBookUIAction.OnRetry -> loadBook()

            FinishBookUIAction.OnErrorShown -> update { copy(error = null) }

            is FinishBookUIAction.OnRatingChanged ->
                update { copy(rating = action.rating) }

            is FinishBookUIAction.OnSummaryChanged ->
                update { copy(summary = action.summary) }

            is FinishBookUIAction.OnNoteChanged ->
                update { copy(note = action.note) }

            FinishBookUIAction.OnConfirm -> finishBook()

            FinishBookUIAction.OnBackPressed -> navigation.goBack()

            is FinishBookUIAction.OnCustomGenreAdded -> {
                addCustomGenre(action.name)
            }

            is FinishBookUIAction.OnGenreChanged -> {
                update {
                    copy(genre = action.genre)
                }
            }

            is FinishBookUIAction.OnTotalPagesChanged -> {
                update {
                    copy(totalPages = action.value)
                }
            }

            is FinishBookUIAction.OnDeleteCustomGenre -> {
                deleteCustomGenre(action.value)
            }

            FinishBookUIAction.OnShowGenreSheet -> update {
                copy(isGenreSheetVisible = true)
            }

            FinishBookUIAction.OnHideGenreSheet -> update {
                copy(isGenreSheetVisible = false)
            }
        }
    }

    private fun update(transform: FinishBookUIState.() -> FinishBookUIState) {
        _uiState.update { it.transform() }
    }

    private fun loadBook() {
        update { copy(isLoading = true, isLoadFailed = false) }
        viewModelScope.launchCatching(
            onError = { e ->
                logger.e(TAG, "Failed to load book $bookId", e)
                update { copy(isLoading = false, isLoadFailed = true) }
            },
        ) {
            val book = bookRepository.getBookById(bookId)
            update {
                if (book == null) {
                    copy(isLoading = false, isLoadFailed = true)
                } else {
                    copy(
                        book = book,
                        genre = book.genre,
                        rating = book.rating ?: 0f,
                        summary = book.summary.orEmpty(),
                        note = book.note.orEmpty(),
                        totalPages = book.totalPages?.toString().orEmpty(),
                        isLoading = false,
                    )
                }
            }
        }
    }

    private fun finishBook() {
        val state = _uiState.value
        val book = state.book ?: return
        if (state.isSaving) return

        val validation = BookValidator.validate(
            title = book.title,
            author = book.author,
            totalPages = book.totalPages.toString(),
        )

        if (!validation.isValid) {
            update {
                copy(validationErrors = validation.errors)
            }
            return
        }

        update { copy(isSaving = true) }
        viewModelScope.launchCatching(
            onError = { e ->
                update { copy(isSaving = false) }
                showError("Failed to finish book ${book.id}", e)
            },
        ) {
            navigation.withLock {
                bookRepository.finishBook(
                    book.copy(
                        status = ReadingStatus.ALREADY_READ,
                        currentPage = book.totalPages ?: book.currentPage,
                        genre = genres.value.find { it.id == state.genre?.id },
                        rating = state.rating,
                        summary = state.summary.trim(),
                        note = state.note.trim(),
                        finishedDate = System.currentTimeMillis(),
                    ),
                )
            }
            navigation.goBack()
        }
    }

    private fun showError(
        message: String,
        cause: Exception,
    ) {
        logger.e(TAG, message, cause)
        update { copy(error = CoreR.string.error_save_changes) }
    }

    fun addCustomGenre(name: String) {
        viewModelScope.launchCatching(onError = { showError("Failed to add a genre", it) }) {
            val newGenre = bookRepository.addCustomGenre(name)
            update {
                copy(genre = newGenre)
            }
        }
    }

    fun deleteCustomGenre(genreId: String) {
        viewModelScope.launchCatching(onError = { showError("Failed to delete genre $genreId", it) }) {
            bookRepository.deleteGenreById(genreId)
            update {
                if (genre?.id == genreId) copy(genre = null) else this
            }
        }
    }

    private companion object {
        const val TAG = "FinishBookViewModel"
    }
}
