package com.liasse.mobile.core.widgets

import androidx.annotation.StringRes
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.res.stringResource

@Composable
fun ErrorSnackbarEffect(
    @StringRes error: Int?,
    snackbarHostState: SnackbarHostState,
    onShown: () -> Unit,
) {
    val message = error?.let { stringResource(it) }
    val currentOnShown by rememberUpdatedState(onShown)

    LaunchedEffect(error) {
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            currentOnShown()
        }
    }
}
