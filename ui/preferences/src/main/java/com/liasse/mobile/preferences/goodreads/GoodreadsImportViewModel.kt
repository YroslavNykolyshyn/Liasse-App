package com.liasse.mobile.preferences.goodreads

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liasse.mobile.core.utils.launchCatching
import com.liasse.mobile.model.repository.goodreads.GoodreadsImportResult
import com.liasse.mobile.model.repository.goodreads.IGoodreadsImportRepository
import com.liasse.mobile.preferences.R
import com.liasse.mobile.sharedapp.logger.ILogger
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@HiltViewModel
class GoodreadsImportViewModel @Inject constructor(
    private val repository: IGoodreadsImportRepository,
    private val logger: ILogger,
) : ViewModel() {
    private val _uiState = MutableStateFlow<GoodreadsImportUiState>(GoodreadsImportUiState.Hidden)
    val uiState: StateFlow<GoodreadsImportUiState> = _uiState.asStateFlow()

    fun onAction(action: GoodreadsImportUIAction) {
        if (_uiState.value == GoodreadsImportUiState.Importing) return
        when (action) {
            GoodreadsImportUIAction.OnOpen -> _uiState.value = GoodreadsImportUiState.Instructions
            is GoodreadsImportUIAction.OnFilePicked -> importBooks(action.uri)
            GoodreadsImportUIAction.OnDismiss -> _uiState.value = GoodreadsImportUiState.Hidden
        }
    }

    private fun importBooks(uri: Uri) {
        _uiState.value = GoodreadsImportUiState.Importing
        viewModelScope.launchCatching(onError = ::showReadError) {
            _uiState.value = repository.importBooks(uri).toUiState()
        }
    }

    private fun showReadError(cause: Exception) {
        logger.e(TAG, "Goodreads import failed", cause)
        _uiState.value = GoodreadsImportUiState.Failed(R.string.goodreads_import_error_read)
    }

    private fun GoodreadsImportResult.toUiState(): GoodreadsImportUiState = when (this) {
        is GoodreadsImportResult.Imported -> GoodreadsImportUiState.Finished(
            added = added,
            alreadyInLibrary = alreadyInLibrary,
            unreadable = unreadable,
        )

        GoodreadsImportResult.NotGoodreadsExport ->
            GoodreadsImportUiState.Failed(R.string.goodreads_import_error_format)
    }

    private companion object {
        const val TAG = "GoodreadsImportViewModel"
    }
}
