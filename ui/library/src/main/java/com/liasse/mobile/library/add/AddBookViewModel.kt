package com.liasse.mobile.library.add

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.core.navigation.ScanIsbn
import com.liasse.mobile.core.utils.BookValidationField
import com.liasse.mobile.core.utils.BookValidator
import com.liasse.mobile.core.utils.launchCatching
import com.liasse.mobile.model.BookData
import com.liasse.mobile.model.BookGenre
import com.liasse.mobile.model.ReadingStatus
import com.liasse.mobile.model.image.CoverTooLargeException
import com.liasse.mobile.model.repository.IBookRepository
import com.liasse.mobile.sharedapp.logger.ILogger
import com.liasse.mobile.sharedapp.network.INetworkMonitor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import com.liasse.mobile.core.R as CoreR

@HiltViewModel
class AddBookViewModel @Inject constructor(
    private val bookRepository: IBookRepository,
    private val navigation: INavigation,
    private val networkMonitor: INetworkMonitor,
    private val logger: ILogger,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AddBookUiState())
    val uiState: StateFlow<AddBookUiState> = _uiState.asStateFlow()
    val genres: StateFlow<List<BookGenre>> = bookRepository.genres

    private var isPrefilled = false

    init {
        observeReadBookCount()
    }

    fun prefill(
        title: String?,
        author: String?,
    ) {
        if (isPrefilled) return
        isPrefilled = true
        title?.let(::updateTitleField)
        author?.let(::updateAuthorField)
    }

    fun onAction(action: AddBookUIAction) {
        when (action) {
            AddBookUIAction.OnErrorShown -> update { copy(error = null) }

            AddBookUIAction.OnBackClicked -> {
                navigation.goBack()
            }

            AddBookUIAction.OnScanIsbnClicked -> {
                openScannerIfOnline()
            }

            AddBookUIAction.OnDismissOfflineDialog -> {
                _uiState.update { it.copy(isOfflineDialogVisible = false) }
            }

            is AddBookUIAction.OnCoverSelected -> {
                onCoverSelected(action.uri)
            }

            AddBookUIAction.OnCoverTooLargeShown -> {
                _uiState.update { it.copy(isCoverTooLarge = false) }
            }

            AddBookUIAction.OnSaveClicked -> {
                viewModelScope.launch {
                    saveBook()
                }
            }

            is AddBookUIAction.OnTitleChanged -> {
                updateTitleField(action.value)
            }

            is AddBookUIAction.OnAuthorChanged -> {
                updateAuthorField(action.value)
            }

            is AddBookUIAction.OnStatusChanged -> updateBookItem {
                copy(status = action.value)
            }

            is AddBookUIAction.OnRatingChanged -> updateBookItem {
                copy(rating = action.value)
            }

            is AddBookUIAction.OnStartedDateChanged -> updateBookItem {
                copy(startedDate = action.value)
            }

            is AddBookUIAction.OnFinishedDateChanged -> updateBookItem {
                copy(finishedDate = action.value)
            }

            is AddBookUIAction.OnSummaryChanged -> updateBookItem {
                copy(summary = action.value)
            }

            is AddBookUIAction.OnNoteChanged -> updateBookItem {
                copy(note = action.value)
            }

            is AddBookUIAction.OnGenreChanged -> updateBookItem {
                copy(genre = action.genre)
            }

            is AddBookUIAction.OnCustomGenreAdded -> {
                addCustomGenre(action.name)
            }

            is AddBookUIAction.OnTotalPagesChanged -> updateTotalPagesField(action.value)

            is AddBookUIAction.OnDeleteCustomGenre -> {
                deleteCustomGenre(action.value)
            }

            AddBookUIAction.OnShowGenreSheet -> update {
                copy(isGenreSheetVisible = true)
            }

            AddBookUIAction.OnHideGenreSheet -> update {
                copy(isGenreSheetVisible = false)
            }
        }
    }

    private suspend fun saveBook() {
        val state = _uiState.value

        if (state.isSaving) return

        val item = state.bookItem
        val title = item.title.trim()

        val validation = BookValidator.validate(
            title = item.title,
            author = item.author,
            totalPages = item.totalPages,
        )

        if (!validation.isValid) {
            update {
                copy(validationErrors = validation.errors)
            }
            return
        }

        // Set the guard before the first suspension.
        _uiState.update { it.copy(isSaving = true) }

        try {
            val book = BookData(
                id = UUID.randomUUID().toString(),
                title = title,
                author = item.author.trim(),
                genre = item.genre,
                status = item.status,
                rating = item.rating,
                startedDate = item.startedDate,
                finishedDate = item.finishedDate,
                totalPages = item.totalPages.toLongOrNull(),
                summary = item.summary.trim(),
                note = item.note.trim(),
                coverPath = null,
            )

            val selectedCoverUri = item.selectedCoverUri
                ?.let(Uri::parse)

            withContext(Dispatchers.IO) {
                bookRepository.saveBook(
                    book = book,
                    selectedCoverUri = selectedCoverUri,
                )
            }
            navigation.goBack()
        } catch (_: CoverTooLargeException) {
            _uiState.update {
                it.copy(isCoverTooLarge = true, bookItem = it.bookItem.copy(selectedCoverUri = null))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save book", e)
        } finally {
            _uiState.update { it.copy(isSaving = false) }
        }
    }

    private fun openScannerIfOnline() {
        viewModelScope.launch {
            if (networkMonitor.isOnline()) {
                navigation.replace(ScanIsbn(ReadingStatus.ALREADY_READ))
            } else {
                _uiState.update { it.copy(isOfflineDialogVisible = true) }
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

    private fun observeReadBookCount() {
        viewModelScope.launch {
            bookRepository.observeBooksCount(status = ReadingStatus.ALREADY_READ).collect { count ->
                _uiState.update { state ->
                    state.copy(
                        readBookCount = count,
                    )
                }
            }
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

    private inline fun update(transform: AddBookUiState.() -> AddBookUiState) {
        _uiState.update { current ->
            current.transform()
        }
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

    private inline fun updateBookItem(transform: AddBookItem.() -> AddBookItem) {
        update {
            copy(bookItem = bookItem.transform())
        }
    }

    companion object {
        private const val TAG = "AddBookViewModel"
    }
}
