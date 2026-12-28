package com.liasse.mobile.library.edit

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.core.utils.BookValidationField
import com.liasse.mobile.core.utils.BookValidator
import com.liasse.mobile.core.utils.launchCatching
import com.liasse.mobile.model.BookData
import com.liasse.mobile.model.BookGenre
import com.liasse.mobile.model.image.CoverTooLargeException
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
import kotlinx.coroutines.launch
import com.liasse.mobile.core.R as CoreR

@HiltViewModel(assistedFactory = EditLibraryBookViewModel.Factory::class)
class EditLibraryBookViewModel @AssistedInject constructor(
    @Assisted val bookId: String,
    private val bookRepository: IBookRepository,
    private val navigation: INavigation,
    private val logger: ILogger,
) : ViewModel() {
    private val _uiState = MutableStateFlow(EditLibraryBookUIState())
    val uiState: StateFlow<EditLibraryBookUIState> = _uiState.asStateFlow()

    private var originalBook: BookData? = null
    val genres: StateFlow<List<BookGenre>> = bookRepository.genres

    @AssistedFactory
    interface Factory {
        fun create(bookId: String): EditLibraryBookViewModel
    }

    init {
        loadData()
    }

    fun loadData() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true)
            }

            try {
                val book = bookRepository.getBookById(bookId)
                originalBook = book

                _uiState.update { currentState ->
                    if (book == null) {
                        currentState.copy(
                            isLoading = false,
                        )
                    } else {
                        currentState.copy(
                            bookItem = EditLibraryBookItem(
                                title = book.title,
                                author = book.author,
                                genre = book.genre,
                                rating = book.rating ?: 0f,
                                startedDate = book.startedDate,
                                finishedDate = book.finishedDate,
                                totalPages = book.totalPages?.toString().orEmpty(),
                                summary = book.summary ?: "",
                                note = book.note ?: "",
                                bookCover = book.coverPath,
                                selectedCoverUri = null,
                                isFavorite = book.isFavorite,
                            ),
                            isLoading = false,
                        )
                    }
                }
            } catch (exception: Exception) {
                Log.d(TAG, "Load Data Error: ${exception.message}")
                _uiState.update {
                    it.copy(
                        isLoading = false,
                    )
                }
            }
        }
    }

    fun onAction(action: EditLibraryBookUIAction) {
        when (action) {
            EditLibraryBookUIAction.OnErrorShown -> update { copy(error = null) }

            EditLibraryBookUIAction.BackClicked -> {
                navigation.goBack()
            }

            is EditLibraryBookUIAction.OnEditClicked -> {
                _uiState.update {
                    it.copy(isEditing = true)
                }
            }

            is EditLibraryBookUIAction.OnCoverSelected -> {
                onCoverSelected(action.uri)
            }

            EditLibraryBookUIAction.OnCoverTooLargeShown -> {
                _uiState.update { it.copy(isCoverTooLarge = false) }
            }

            EditLibraryBookUIAction.OnSaveClicked -> {
                viewModelScope.launch {
                    saveBook(_uiState.value)
                }
            }

            is EditLibraryBookUIAction.OnTitleChanged -> {
                updateTitleField(action.value)
            }

            is EditLibraryBookUIAction.OnAuthorChanged -> {
                updateAuthorField(action.value)
            }

            is EditLibraryBookUIAction.OnRatingChanged -> updateBookItem {
                copy(rating = action.value)
            }

            is EditLibraryBookUIAction.OnStartedDateChanged -> updateBookItem {
                copy(startedDate = action.value)
            }

            is EditLibraryBookUIAction.OnFinishedDateChanged -> updateBookItem {
                copy(finishedDate = action.value)
            }

            is EditLibraryBookUIAction.OnSummaryChanged -> updateBookItem {
                copy(summary = action.value)
            }

            is EditLibraryBookUIAction.OnNoteChanged -> updateBookItem {
                copy(note = action.value)
            }

            is EditLibraryBookUIAction.OnCustomGenreAdded -> {
                addCustomGenre(action.name)
            }

            is EditLibraryBookUIAction.OnGenreChanged -> updateBookItem {
                copy(genre = action.genre)
            }

            is EditLibraryBookUIAction.OnTotalPagesChanged -> updateTotalPagesField(action.value)

            is EditLibraryBookUIAction.OnDeleteCustomGenre -> {
                deleteCustomGenre(action.value)
            }

            EditLibraryBookUIAction.OnShowGenreSheet -> update {
                copy(isGenreSheetVisible = true)
            }

            EditLibraryBookUIAction.OnHideGenreSheet -> update {
                copy(isGenreSheetVisible = false)
            }
        }
    }

    private fun onCoverSelected(uri: Uri) {
        viewModelScope.launch {
            if (bookRepository.isCoverTooLarge(uri)) {
                _uiState.update { it.copy(isCoverTooLarge = true) }
            } else {
                updateBookItem {
                    copy(selectedCoverUri = uri.toString())
                }
            }
        }
    }

    private suspend fun saveBook(editValue: EditLibraryBookUIState) {
        if (!hasChanges()) {
            navigation.goBack()
            return
        }

        if (_uiState.value.isLoading) return

        _uiState.update { it.copy(isLoading = true) }

        try {
            val item = editValue.bookItem

            val validation = BookValidator.validate(
                title = item.title,
                author = item.author,
                totalPages = item.totalPages,
            )

            if (!validation.isValid) {
                _uiState.update { state ->
                    state.copy(
                        validationErrors = validation.errors,
                    )
                }
                return
            }

            val bookItem = BookData(
                id = bookId,
                title = item.title,
                author = item.author,
                genre = item.genre,
                rating = item.rating,
                startedDate = item.startedDate,
                finishedDate = item.finishedDate,
                totalPages = item.totalPages.toLong(),
                summary = item.summary,
                note = item.note,
                coverPath = item.bookCover,
                isFavorite = item.isFavorite,
            )

            val selectedCoverUri = item.selectedCoverUri?.let(Uri::parse)

            bookRepository.saveBook(
                book = bookItem,
                selectedCoverUri = selectedCoverUri,
            )

            navigation.goBack()
        } catch (_: CoverTooLargeException) {
            _uiState.update {
                it.copy(isCoverTooLarge = true, bookItem = it.bookItem.copy(selectedCoverUri = null))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save book", e)
        } finally {
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    private fun hasChanges(): Boolean {
        val original = originalBook ?: return false
        val current = _uiState.value.bookItem

        return current.title != original.title ||
            current.author != original.author ||
            current.genre?.id != original.genre?.id ||
            current.rating != (original.rating ?: 0f) ||
            current.startedDate != original.startedDate ||
            current.finishedDate != original.finishedDate ||
            current.totalPages != (original.totalPages ?: "") ||
            current.summary != (original.summary ?: "") ||
            current.note != (original.note ?: "") ||
            current.bookCover != original.coverPath ||
            current.selectedCoverUri != null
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
            updateBookItem {
                copy(genre = newGenre)
            }
        }
    }

    fun deleteCustomGenre(genreId: String) {
        viewModelScope.launchCatching(onError = { showError("Failed to delete genre $genreId", it) }) {
            bookRepository.deleteGenreById(genreId)
            updateBookItem {
                if (genre?.id == genreId) copy(genre = null) else this
            }
        }
    }

    private fun updateAuthorField(value: String) {
        updateBookItem {
            copy(author = value)
        }
        updateFieldValidation(BookValidationField.AUTHOR, value)
    }

    private fun updateTitleField(value: String) {
        updateBookItem {
            copy(title = value)
        }
        updateFieldValidation(BookValidationField.TITLE, value)
    }

    private fun updateTotalPagesField(value: String) {
        updateBookItem {
            copy(totalPages = value)
        }
        updateFieldValidation(BookValidationField.TOTAL_PAGES, value)
    }

    private fun updateFieldValidation(
        field: BookValidationField,
        value: String,
    ) {
        update {
            copy(
                validationErrors = validationErrors
                    .filterNot { it.field == field }
                    .toSet() + BookValidator.validateField(field, value),
            )
        }
    }

    private inline fun update(transform: EditLibraryBookUIState.() -> EditLibraryBookUIState) {
        _uiState.update { current ->
            current.transform()
        }
    }

    private fun updateBookItem(update: EditLibraryBookItem.() -> EditLibraryBookItem) {
        _uiState.update { state ->
            state.copy(
                bookItem = state.bookItem.update(),
            )
        }
    }

    companion object {
        private const val TAG = "EditLibraryBookViewModel"
    }
}
