package com.liasse.mobile.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liasse.mobile.core.navigation.AddBookInProgress
import com.liasse.mobile.core.navigation.AddBookToRead
import com.liasse.mobile.core.navigation.AddLibraryBook
import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.core.utils.BookValidationField
import com.liasse.mobile.core.utils.BookValidator
import com.liasse.mobile.model.ReadingStatus
import com.liasse.mobile.model.isbn.Isbn
import com.liasse.mobile.model.isbn.IsbnBook
import com.liasse.mobile.model.isbn.IsbnValidation
import com.liasse.mobile.model.isbn.IsbnValidator
import com.liasse.mobile.model.isbn.toBookData
import com.liasse.mobile.model.repository.IBookRepository
import com.liasse.mobile.model.repository.hasBookInProgress
import com.liasse.mobile.model.repository.isbn.IIsbnBookRepository
import com.liasse.mobile.model.time.ITimeSource
import com.liasse.mobile.sharedapp.logger.ILogger
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException

@HiltViewModel(assistedFactory = ScanIsbnViewModel.Factory::class)
class ScanIsbnViewModel @AssistedInject constructor(
    @Assisted private val entryStatus: ReadingStatus,
    private val isbnBookRepository: IIsbnBookRepository,
    private val bookRepository: IBookRepository,
    private val navigation: INavigation,
    private val time: ITimeSource,
    private val logger: ILogger,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ScanIsbnUIState(targetStatus = entryStatus))
    val uiState: StateFlow<ScanIsbnUIState> = _uiState.asStateFlow()

    private var currentIsbn: Isbn? = null
    private var foundBooks: List<IsbnBook> = emptyList()
    private var lastRejectedBarcode: String? = null
    private var lookupJob: Job? = null

    @AssistedFactory
    interface Factory {
        fun create(entryStatus: ReadingStatus): ScanIsbnViewModel
    }

    fun onAction(action: ScanIsbnUIAction) {
        when (action) {
            ScanIsbnUIAction.OnBackClicked,
            ScanIsbnUIAction.OnDoneClicked,
            -> navigation.goBack()

            ScanIsbnUIAction.OnAddManuallyClicked -> navigation.replace(manualFormFor(entryStatus))

            is ScanIsbnUIAction.OnCameraPermissionResult -> update {
                copy(cameraPermission = action.toPermission())
            }

            ScanIsbnUIAction.OnCameraUnavailable -> {
                logger.w(TAG, "Camera could not be started")
                update { copy(isCameraUnavailable = true) }
            }

            is ScanIsbnUIAction.OnBarcodeDetected -> onBarcodeDetected(action.rawValue)

            ScanIsbnUIAction.OnEnterIsbnClicked -> update {
                copy(manualEntry = ManualIsbnEntry())
            }

            is ScanIsbnUIAction.OnManualIsbnChanged -> update {
                copy(
                    manualEntry = manualEntry?.copy(
                        value = action.value.filter(::isIsbnInputChar).take(MAX_INPUT),
                        error = null,
                    ),
                )
            }

            ScanIsbnUIAction.OnManualIsbnSubmitted -> submitManualIsbn()

            ScanIsbnUIAction.OnManualEntryDismissed -> update { copy(manualEntry = null) }

            is ScanIsbnUIAction.OnBookSelected -> selectBook(action.bookId)

            is ScanIsbnUIAction.OnTargetStatusChanged -> {
                update { copy(targetStatus = action.status) }
                updateSelection { copy(status = action.status, hasSaveError = false) }
            }

            is ScanIsbnUIAction.OnTotalPagesChanged -> {
                val value = action.value.filter(Char::isDigit).take(MAX_PAGE_DIGITS)
                updateSelection {
                    copy(
                        totalPages = value,
                        validationErrors = BookValidator.validateField(BookValidationField.TOTAL_PAGES, value),
                        hasSaveError = false,
                    )
                }
            }

            ScanIsbnUIAction.OnConfirmAddClicked -> addSelectedBook()

            ScanIsbnUIAction.OnSelectionDismissed -> updateResults {
                if (selection?.isSaving == true) this else copy(selection = null)
            }

            ScanIsbnUIAction.OnRetryClicked -> currentIsbn?.let(::lookUp)

            ScanIsbnUIAction.OnScanAgainClicked -> scanAgain()
        }
    }

    private fun onBarcodeDetected(rawValue: String) {
        val state = _uiState.value
        if (!state.isCameraActive) return
        if (rawValue == lastRejectedBarcode) return

        when (val validation = IsbnValidator.validate(rawValue)) {
            is IsbnValidation.Valid -> lookUp(validation.isbn)

            else -> {
                lastRejectedBarcode = rawValue
                update { copy(scanHint = IsbnBookUiMapper.toScanHint(validation)) }
            }
        }
    }

    private fun submitManualIsbn() {
        val entry = _uiState.value.manualEntry ?: return
        when (val validation = IsbnValidator.validate(entry.value)) {
            is IsbnValidation.Valid -> {
                update { copy(manualEntry = null) }
                lookUp(validation.isbn)
            }

            else -> update {
                copy(manualEntry = entry.copy(error = IsbnBookUiMapper.toInputError(validation)))
            }
        }
    }

    private fun lookUp(isbn: Isbn) {
        lookupJob?.cancel()
        currentIsbn = isbn
        foundBooks = emptyList()
        update { copy(phase = ScanPhase.Loading(isbn.isbn13), scanHint = null) }

        lookupJob = viewModelScope.launch {
            isbnBookRepository.findByIsbn(isbn)
                .onSuccess { books ->
                    foundBooks = books
                    update {
                        copy(
                            phase = if (books.isEmpty()) {
                                ScanPhase.Empty(isbn.isbn13)
                            } else {
                                ScanPhase.Results(
                                    isbn = isbn.isbn13,
                                    books = books.map { IsbnBookUiMapper.toUiModel(it, isbn) },
                                )
                            },
                        )
                    }
                }
                .onFailure {
                    update { copy(phase = ScanPhase.Error(isbn.isbn13)) }
                }
        }
    }

    private fun selectBook(bookId: String) {
        val book = foundBooks.firstOrNull { it.id == bookId } ?: return
        updateResults {
            copy(
                selection = BookSelection(
                    bookId = bookId,
                    status = _uiState.value.targetStatus,
                    totalPages = book.pageCount?.toString().orEmpty(),
                    isPageCountMissing = book.pageCount == null,
                ),
            )
        }
    }

    private fun addSelectedBook() {
        val results = _uiState.value.phase as? ScanPhase.Results ?: return
        val selection = results.selection ?: return
        if (selection.isSaving) return
        val book = foundBooks.firstOrNull { it.id == selection.bookId } ?: return

        val pageErrors = BookValidator.validateField(BookValidationField.TOTAL_PAGES, selection.totalPages)
        val totalPages = selection.totalPages.toLongOrNull()
        if (pageErrors.isNotEmpty() || totalPages == null) {
            updateSelection { copy(validationErrors = pageErrors) }
            return
        }

        updateSelection { copy(isSaving = true, hasSaveError = false, hasBookInProgressError = false) }

        viewModelScope.launch {
            try {
                if (selection.status == ReadingStatus.READING && bookRepository.hasBookInProgress()) {
                    updateSelection { copy(isSaving = false, hasBookInProgressError = true) }
                    return@launch
                }
                logger.i(TAG, "START saving scanned book")
                bookRepository.addRecommendedBook(
                    book = book.toBookData(
                        id = UUID.randomUUID().toString(),
                        status = selection.status,
                        totalPages = totalPages,
                        now = time.nowMillis(),
                    ),
                    remoteCoverUrl = book.coverUrl,
                )
                logger.i(TAG, "END saving scanned book")
                update { copy(phase = ScanPhase.Success(title = book.title, status = selection.status)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.e(TAG, "Failed to save scanned book", e)
                updateSelection { copy(isSaving = false, hasSaveError = true) }
            }
        }
    }

    private fun scanAgain() {
        val success = _uiState.value.phase as? ScanPhase.Success
        if (success?.canAddAnother == false) return
        lookupJob?.cancel()
        currentIsbn = null
        foundBooks = emptyList()
        lastRejectedBarcode = null
        update { copy(phase = ScanPhase.Scanning, scanHint = null, manualEntry = null) }
    }

    private fun ScanIsbnUIAction.OnCameraPermissionResult.toPermission(): CameraPermission = when {
        isGranted -> CameraPermission.GRANTED
        canAskAgain -> CameraPermission.DENIED
        else -> CameraPermission.PERMANENTLY_DENIED
    }

    private fun manualFormFor(status: ReadingStatus) = when (status) {
        ReadingStatus.READING -> AddBookInProgress

        ReadingStatus.TO_READ -> AddBookToRead

        ReadingStatus.ALREADY_READ,
        ReadingStatus.NONE,
        -> AddLibraryBook
    }

    private fun isIsbnInputChar(c: Char): Boolean = c.isDigit() || c == '-' || c == ' ' || c == 'x' || c == 'X'

    private inline fun update(transform: ScanIsbnUIState.() -> ScanIsbnUIState) {
        _uiState.update { it.transform() }
    }

    private inline fun updateResults(transform: ScanPhase.Results.() -> ScanPhase.Results) {
        update {
            val results = phase as? ScanPhase.Results ?: return@update this
            copy(phase = results.transform())
        }
    }

    private inline fun updateSelection(crossinline transform: BookSelection.() -> BookSelection) {
        updateResults {
            copy(selection = selection?.transform())
        }
    }

    companion object {
        private const val TAG = "ScanIsbnViewModel"
        private const val MAX_INPUT = 17
        private const val MAX_PAGE_DIGITS = 6
    }
}
