package com.liasse.mobile.preferences.goodreads

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.preferences.R

@Composable
fun GoodreadsImportDialog(
    uiState: GoodreadsImportUiState,
    onChooseFile: () -> Unit,
    onDismiss: () -> Unit,
) {
    when (uiState) {
        GoodreadsImportUiState.Hidden -> Unit

        GoodreadsImportUiState.Instructions -> ChooseFileDialog(
            title = stringResource(R.string.goodreads_import),
            message = stringResource(R.string.goodreads_import_steps),
            onChooseFile = onChooseFile,
            onDismiss = onDismiss,
        )

        GoodreadsImportUiState.Importing -> ImportingDialog()

        is GoodreadsImportUiState.Finished -> FinishedDialog(result = uiState, onDismiss = onDismiss)

        is GoodreadsImportUiState.Failed -> ChooseFileDialog(
            title = stringResource(R.string.goodreads_import_failed_title),
            message = stringResource(uiState.message),
            onChooseFile = onChooseFile,
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun ChooseFileDialog(
    title: String,
    message: String,
    onChooseFile: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onChooseFile) { Text(stringResource(R.string.goodreads_import_choose_file)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.goodreads_import_cancel)) }
        },
    )
}

@Composable
private fun ImportingDialog() {
    AlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.goodreads_import)) },
        text = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingMedium),
            ) {
                CircularProgressIndicator(color = AppTheme.colors.primary)
                Text(stringResource(R.string.goodreads_import_in_progress))
            }
        },
        confirmButton = {},
    )
}

@Composable
private fun FinishedDialog(
    result: GoodreadsImportUiState.Finished,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.goodreads_import_done_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingSmall)) {
                Text(pluralStringResource(R.plurals.goodreads_import_added, result.added, result.added))
                if (result.alreadyInLibrary > 0) {
                    Text(
                        pluralStringResource(
                            R.plurals.goodreads_import_already_in_library,
                            result.alreadyInLibrary,
                            result.alreadyInLibrary,
                        ),
                    )
                }
                if (result.unreadable > 0) {
                    Text(
                        pluralStringResource(
                            R.plurals.goodreads_import_unreadable,
                            result.unreadable,
                            result.unreadable,
                        ),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.goodreads_import_close)) }
        },
    )
}
