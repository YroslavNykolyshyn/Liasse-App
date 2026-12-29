package com.liasse.mobile.home.book_in_progress

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.core.navigation.ScanIsbn
import com.liasse.mobile.core.navigation.withLock
import com.liasse.mobile.core.utils.BookValidationField
import com.liasse.mobile.core.utils.BookValidator
import com.liasse.mobile.core.utils.launchCatching
import com.liasse.mobile.home.book_in_progress.add.BookInProgressItem
import com.liasse.mobile.home.book_in_progress.add.BookInProgressState
import com.liasse.mobile.model.BookData
import com.liasse.mobile.model.BookGenre
import com.liasse.mobile.model.ReadingStatus
import com.liasse.mobile.model.image.CoverTooLargeException
import com.liasse.mobile.model.repository.IBookRepository
import com.liasse.mobile.model.repository.hasBookInProgress
import com.liasse.mobile.sharedapp.logger.ILogger
import com.liasse.mobile.sharedapp.network.INetworkMonitor
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import com.liasse.mobile.core.R as CoreR

@HiltViewModel(assistedFactory = BookInProgressViewModel.Factory::class)
class BookInProgressViewModel @AssistedInject constructor(
    @Assisted private val bookId: String?,
    private val navigation: INavigation,
    private val bookRepository: IBookRepository,
    private val networkMonitor: INetworkMonitor,
    private val logger: ILogger,
) : ViewModel() {
    private val _uiState = MutableStateFlow(BookInProgressState(isEditing = bookId != null))
    val uiState: StateFlow<BookInProgressState> = _uiState.asStateFlow()

    val genres: StateFlow<List<BookGenre>> = bookRepository.genres

    private var originalBook: BookData? = null

    @AssistedFactory
    interface Factory {
        fun create(bookId: String?): BookInProgressViewModel
    }

    init {
        bookId?.let(::loadBook)
    }

    private fun loadBook(id: String) {
        update { copy(isLoading = true, isLoadFailed = false) }
        viewModelScope.launchCatching(
            onError = { e ->
                logger.e(TAG, "Failed to load book $id", e)
                update { copy(isLoading = false, isLoadFailed = true) }
            },
        ) {
            val book = bookRepository.getBookById(id)
            originalBook = book
            update {
                if (book == null) {
                    copy(isLoading = false, isLoadFailed = true)
                } else {
                    copy(
                        isLoading = false,
                        bookInProgressItem = BookInProgressItem(
                            coverPath = book.coverPath,
                            name = book.title,
                            author = book.author,
                            currentPage = book.currentPage ?: 0,
                            totalPages = book.totalPages?.toString().orEmpty(),
                            genre = book.genre,
                        ),
                    )
                }
            }
        }
    }

    fun onAction(action: BookInProgressUIAction) {
        when (action) {
            BookInProgressUIAction.OnRetry -> bookId?.let(::loadBook)

            BookInProgressUIAction.OnErrorShown -> update { copy(error = null) }

            BookInProgressUIAction.OnBackClicked -> {
                navigation.goBack()
            }

            BookInProgressUIAction.OnScanIsbnClicked -> {
                openScannerIfOnline()
            }

            BookInProgressUIAction.OnDismissOfflineDialog -> {
                update { copy(isOfflineDialogVisible = false) }
            }

            is BookInProgressUIAction.OnCoverSelected -> {
                onCoverSelected(action.uri)
            }

            BookInProgressUIAction.OnCoverTooLargeShown -> {
                update { copy(isCoverTooLarge = false) }
            }

            is BookInProgressUIAction.OnPageChanged -> {
                updateTotalPagesField(action.value)
            }

            BookInProgressUIAction.OnSaveClicked -> {
                saveBookInProgress()
            }

            is BookInProgressUIAction.OnTitleChanged -> {
                updateTitleField(action.value)
            }

            is BookInProgressUIAction.OnAuthorChanged -> {
                updateAuthorField(action.value)
            }

            is BookInProgressUIAction.OnAddCustomGenre -> {
                addCustomGenre(action.value)
            }

            is BookInProgressUIAction.OnGenreSelected -> {
                updateBookItem {
                    copy(genre = action.value)
                }
            }

            is BookInProgressUIAction.OnDeleteCustomGenre -> {
                deleteCustomGenre(action.value)
            }

            BookInProgressUIAction.OnShowGenreSheet -> update {
                copy(isGenreSheetVisible = true)
            }

            BookInProgressUIAction.OnHideGenreSheet -> update {
                copy(isGenreSheetVisible = false)
            }
        }
    }

    private fun openScannerIfOnline() {
        viewModelScope.launch {
            if (networkMonitor.isOnline()) {
                navigation.replace(ScanIsbn(ReadingStatus.READING))
            } else {
                update { copy(isOfflineDialogVisible = true) }
            }
        }
    }

    private fun saveBookInProgress() {
        val state = _uiState.value
        if (state.isSaving || state.isLoading) return
        if (bookId != null && originalBook == null) return
        val item = _uiState.value.bookInProgressItem

        val validation = BookValidator.validate(
            title = item.name,
            author = item.author,
            totalPages = item.totalPages,
        )

        if (!validation.isValid) {
            update {
                copy(validationErrors = validation.errors)
            }
            return
        }

        val totalPages = item.totalPages.toLongOrNull()
        val book = originalBook?.copy(
            title = item.name.trim(),
            author = item.author.trim(),
            totalPages = totalPages,
            currentPage = totalPages?.let { item.currentPage.coerceAtMost(it) } ?: item.currentPage,
            genre = item.genre,
        ) ?: BookData(
            id = UUID.randomUUID().toString(),
            title = item.name.trim(),
            author = item.author.trim(),
            status = ReadingStatus.READING,
            totalPages = totalPages,
            currentPage = item.currentPage,
            genre = item.genre,
            startedDate = System.currentTimeMillis(),
        )

        update { copy(isSaving = true) }
        viewModelScope.launchCatching(onError = { onSaveFailed(book.id, it) }) {
            if (originalBook == null && bookRepository.hasBookInProgress()) {
                update { copy(isSaving = false, error = CoreR.string.error_book_in_progress_exists) }
                return@launchCatching
            }
            navigation.withLock {
                bookRepository.saveBook(
                    book = book,
                    selectedCoverUri = item.selectedCoverUri?.let(Uri::parse),
                )
            }
            navigation.goBack()
        }
    }

    private fun onSaveFailed(
        id: String,
        cause: Exception,
    ) {
        update { copy(isSaving = false) }
        if (cause is CoverTooLargeException) {
            update {
                copy(isCoverTooLarge = true, bookInProgressItem = bookInProgressItem.copy(selectedCoverUri = null))
            }
        } else {
            showError("Failed to save book $id", cause)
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

    private fun onCoverSelected(uri: Uri) {
        viewModelScope.launch {
            if (bookRepository.isCoverTooLarge(uri)) {
                update { copy(isCoverTooLarge = true) }
            } else {
                updateBookItem {
                    copy(selectedCoverUri = uri.toString())
                }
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
            copy(name = value)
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

    private inline fun update(transform: BookInProgressState.() -> BookInProgressState) {
        _uiState.update { current ->
            current.transform()
        }
    }

    private inline fun updateBookItem(transform: BookInProgressItem.() -> BookInProgressItem) {
        update {
            copy(bookInProgressItem = bookInProgressItem.transform())
        }
    }

    companion object {
        private const val TAG = "BookInProgressViewModel"
    }
}
