package com.liasse.mobile.home.book_in_progress

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.core.navigation.ScanIsbn
import com.liasse.mobile.core.utils.BookValidationField
import com.liasse.mobile.core.utils.BookValidator
import com.liasse.mobile.home.book_in_progress.add.BookInProgressItem
import com.liasse.mobile.home.book_in_progress.add.BookInProgressState
import com.liasse.mobile.model.BookData
import com.liasse.mobile.model.BookGenre
import com.liasse.mobile.model.ReadingStatus
import com.liasse.mobile.model.repository.IBookRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class BookInProgressViewModel @Inject constructor(
    private val navigation: INavigation,
    private val bookRepository: IBookRepository,
): ViewModel() {
    private val _uiState = MutableStateFlow(BookInProgressState())
    val uiState: StateFlow<BookInProgressState> = _uiState.asStateFlow()

    val genres: StateFlow<List<BookGenre>> = bookRepository.genres

    fun onAction(action: BookInProgressUIAction) {
        when(action) {
            BookInProgressUIAction.OnBackClicked -> {
                navigation.goBack()
            }
            BookInProgressUIAction.OnScanIsbnClicked -> {
                navigation.replace(ScanIsbn(ReadingStatus.READING))
            }
            is BookInProgressUIAction.OnCoverSelected -> {
                onCoverSelected(action.uri)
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

    private fun saveBookInProgress() {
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

        viewModelScope.launch {
            bookRepository.saveBook(
                book = BookData(
                    id = UUID.randomUUID().toString(),
                    title = item.name.trim(),
                    author = item.author.trim(),
                    status = ReadingStatus.READING,
                    totalPages = item.totalPages.toLongOrNull(),
                    currentPage = item.currentPage.toLong(),
                    genre = item.genre,
                    startedDate = System.currentTimeMillis()
                ),
                selectedCoverUri = item.selectedCoverUri?.let(Uri::parse),
            )
            navigation.goBack()
        }
    }

    fun addCustomGenre(name: String) {
        viewModelScope.launch {
            val newGenre = bookRepository.addCustomGenre(name)
            updateBookItem {
                copy(genre = newGenre)
            }
        }
    }

    fun deleteCustomGenre(genreId: String) {
        viewModelScope.launch {
            bookRepository.deleteGenreById(genreId)
            updateBookItem {
                if (genre?.id == genreId) copy(genre = null) else this
            }
        }
    }

    private fun onCoverSelected(uri: Uri) {
        updateBookItem {
            copy(selectedCoverUri = uri.toString())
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
        value: String
    ) {
        update {
            copy(
                validationErrors = validationErrors
                    .filterNot { it.field == field }
                    .toSet() + BookValidator.validateField(field, value)
            )
        }
    }

    private inline fun update(
        transform: BookInProgressState.() -> BookInProgressState,
    ) {
        _uiState.update { current ->
            current.transform()
        }
    }

    private inline fun updateBookItem(
        transform: BookInProgressItem.() -> BookInProgressItem,
    ) {
        update{
            copy(bookInProgressItem = bookInProgressItem.transform())
        }
    }
}