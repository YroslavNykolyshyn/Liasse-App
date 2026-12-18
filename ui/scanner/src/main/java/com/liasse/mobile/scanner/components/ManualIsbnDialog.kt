package com.liasse.mobile.scanner.components

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.scanner.IsbnInputError
import com.liasse.mobile.scanner.ManualIsbnEntry
import com.liasse.mobile.scanner.R

@Composable
internal fun ManualIsbnDialog(
    entry: ManualIsbnEntry,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(focusRequester) {
        focusRequester.requestFocus()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppTheme.colors.background,
        title = { Text(stringResource(R.string.scan_isbn_manual_title)) },
        text = {
            OutlinedTextField(
                value = entry.value,
                onValueChange = onValueChange,
                modifier = Modifier.focusRequester(focusRequester),
                label = { Text(stringResource(R.string.scan_isbn_manual_label)) },
                singleLine = true,
                isError = entry.error != null,
                supportingText = entry.error?.let { error ->
                    { Text(stringResource(error.messageRes())) }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Search,
                ),
                keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
            )
        },
        confirmButton = {
            TextButton(
                onClick = onSubmit,
                enabled = entry.value.isNotBlank(),
            ) {
                Text(stringResource(R.string.scan_isbn_manual_search))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.scan_isbn_manual_cancel))
            }
        },
    )
}

private fun IsbnInputError.messageRes(): Int = when (this) {
    IsbnInputError.INVALID_FORMAT -> R.string.scan_isbn_error_format
    IsbnInputError.INVALID_CHECKSUM -> R.string.scan_isbn_error_checksum
    IsbnInputError.NOT_AN_ISBN -> R.string.scan_isbn_error_not_isbn
}
