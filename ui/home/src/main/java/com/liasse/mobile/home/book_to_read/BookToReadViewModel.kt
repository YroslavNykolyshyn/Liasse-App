package com.liasse.mobile.home.book_to_read

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.core.navigation.ScanIsbn
import com.liasse.mobile.core.utils.BookValidationField
import com.liasse.mobile.core.utils.BookValidator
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
class BookToReadViewModel @Inject constructor(
    private val navigation: INavigation,
    private val bookRepository: IBookRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(BookToReadState())
    val uiState: StateFlow<BookToReadState> = _uiState.asStateFlow()

    val genres: StateFlow<List<BookGenre>> = bookRepository.genres

    fun onAction(action: BookToReadUIAction) {
        when (action) {
            BookToReadUIAction.OnBackClicked -> {
                navigation.goBack()
            }
            BookToReadUIAction.OnScanIsbnClicked -> {
                navigation.replace(ScanIsbn(ReadingStatus.TO_READ))
            }

            is BookToReadUIAction.OnCoverSelected -> {
                onCoverSelected(action.uri)
            }

            is BookToReadUIAction.OnPageChanged -> {
                updateTotalPagesField(action.value)
            }

            BookToReadUIAction.OnSaveClicked -> {
                saveBookInProgress()
            }

            is BookToReadUIAction.OnTitleChanged -> {
                updateTitleField(action.value)          }

            is BookToReadUIAction.OnAuthorChanged -> {
                updateAuthorField(action.value)
            }

            is BookToReadUIAction.OnAddCustomGenre -> {
                addCustomGenre(action.value)
            }

            is BookToReadUIAction.OnGenreSelected -> {
                updateBookItem {
                    copy(genre = action.value)
                }
            }

            is BookToReadUIAction.OnDeleteCustomGenre -> {
                deleteCustomGenre(action.value)
            }
            BookToReadUIAction.OnShowGenreSheet -> update {
                copy(isGenreSheetVisible = true)
            }
            BookToReadUIAction.OnHideGenreSheet -> update {
                copy(isGenreSheetVisible = false)
            }
        }
    }

    private fun saveBookInProgress() {
        val item = _uiState.value.bookToReadItem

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
                    status = ReadingStatus.TO_READ,
                    totalPages = item.totalPages.toLongOrNull(),
                    genre = item.genre,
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

    private fun onCoverSelected(uri: Uri) {
        updateBookItem {
            copy(selectedCoverUri = uri.toString())
        }
    }

    private inline fun update(
        transform: BookToReadState.() -> BookToReadState,
    ) {
        _uiState.update { current ->
            current.transform()
        }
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

    private inline fun updateBookItem(
        transform: BookToReadItem.() -> BookToReadItem,
    ) {
        update {
            copy(bookToReadItem = bookToReadItem.transform())
        }
    }
}