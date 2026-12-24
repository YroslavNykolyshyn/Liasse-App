package com.liasse.mobile.scanner.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.core.utils.BookValidationField
import com.liasse.mobile.core.utils.getErrorMessage
import com.liasse.mobile.core.widgets.AppActionButton
import com.liasse.mobile.core.widgets.AppNumberInput
import com.liasse.mobile.core.widgets.ButtonStyle
import com.liasse.mobile.model.ReadingStatus
import com.liasse.mobile.scanner.BookSelection
import com.liasse.mobile.scanner.IsbnBookUiModel
import com.liasse.mobile.scanner.R
import com.liasse.mobile.core.R as CoreR

private val SHELVES = listOf(ReadingStatus.READING, ReadingStatus.TO_READ, ReadingStatus.ALREADY_READ)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ConfirmAddBookSheet(
    book: IsbnBookUiModel,
    selection: BookSelection,
    onStatusChanged: (ReadingStatus) -> Unit,
    onTotalPagesChanged: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        confirmValueChange = { !selection.isSaving },
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AppTheme.colors.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = AppTheme.dimensions.paddingBig)
                .padding(bottom = AppTheme.dimensions.paddingBig),
            verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingMedium),
        ) {
            Text(
                text = stringResource(R.string.scan_isbn_confirm_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.colors.textPrimary,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingMedium)) {
                IsbnBookCover(book = book)
                BookDetails(book = book, modifier = Modifier.weight(1f))
            }

            Text(
                text = stringResource(R.string.scan_isbn_confirm_shelf),
                style = MaterialTheme.typography.titleSmall,
                color = AppTheme.colors.textPrimary,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingSmall)) {
                SHELVES.forEach { status ->
                    AppActionButton(
                        modifier = Modifier.weight(1f),
                        text = stringResource(status.shelfLabelRes()),
                        style = if (selection.status == status) ButtonStyle.Primary else ButtonStyle.White,
                        onClick = { if (!selection.isSaving) onStatusChanged(status) },
                    )
                }
            }

            if (selection.isPageCountMissing) {
                Text(
                    text = stringResource(R.string.scan_isbn_total_pages_missing),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.colors.secondary,
                )
            }

            val pagesError = selection.validationErrors.getErrorMessage(BookValidationField.TOTAL_PAGES)
            AppNumberInput(
                label = stringResource(R.string.scan_isbn_total_pages_label),
                value = selection.totalPages,
                placeholder = stringResource(R.string.scan_isbn_total_pages_placeholder),
                onAction = onTotalPagesChanged,
                readOnly = selection.isSaving,
                isError = pagesError != null,
                errorMessage = pagesError,
            )

            if (selection.hasSaveError) {
                Text(
                    text = stringResource(R.string.scan_isbn_save_error),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.colors.errorColor,
                )
            }

            if (selection.hasBookInProgressError) {
                Text(
                    text = stringResource(CoreR.string.error_book_in_progress_exists),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.colors.errorColor,
                )
            }

            if (selection.isSaving) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = AppTheme.dimensions.buttonHeightMedium),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = AppTheme.colors.primary)
                }
            } else {
                AppActionButton(
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResource(R.string.scan_isbn_confirm_add),
                    onClick = onConfirm,
                )
            }
        }
    }
}

internal fun ReadingStatus.shelfLabelRes(): Int = when (this) {
    ReadingStatus.READING -> R.string.scan_isbn_status_reading

    ReadingStatus.TO_READ -> R.string.scan_isbn_status_to_read

    ReadingStatus.ALREADY_READ,
    ReadingStatus.NONE,
    -> R.string.scan_isbn_status_library
}
