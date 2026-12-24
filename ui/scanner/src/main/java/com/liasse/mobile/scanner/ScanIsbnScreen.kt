package com.liasse.mobile.scanner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.NoPhotography
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.core.theme.AppTheme.colors
import com.liasse.mobile.core.widgets.AppActionButton
import com.liasse.mobile.core.widgets.AppCircularLoadingIndicator
import com.liasse.mobile.core.widgets.AppTopBar
import com.liasse.mobile.core.widgets.ButtonStyle
import com.liasse.mobile.scanner.camera.CameraPermissionRequester
import com.liasse.mobile.scanner.components.ConfirmAddBookSheet
import com.liasse.mobile.scanner.components.IsbnBookCard
import com.liasse.mobile.scanner.components.ManualIsbnDialog
import com.liasse.mobile.scanner.components.ScanMessageContent
import com.liasse.mobile.scanner.components.ScannerViewfinder
import com.liasse.mobile.scanner.components.shelfLabelRes

@Composable
fun ScanIsbnScreen(
    state: ScanIsbnUIState,
    permissionRequester: CameraPermissionRequester,
    onAction: (ScanIsbnUIAction) -> Unit,
) {
    Scaffold(
        containerColor = colors.background,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.scan_isbn_screen_title),
                onAction = { onAction(ScanIsbnUIAction.OnBackClicked) },
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            HorizontalDivider(color = colors.border)

            Box(modifier = Modifier.weight(1f)) {
                when (val phase = state.phase) {
                    ScanPhase.Scanning -> ScanningContent(state, permissionRequester, onAction)
                    is ScanPhase.Loading -> LoadingContent(phase.isbn)
                    is ScanPhase.Results -> ResultsContent(phase, onAction)
                    is ScanPhase.Empty -> EmptyContent(phase.isbn, onAction)
                    is ScanPhase.Error -> ErrorContent(phase.isbn, onAction)
                    is ScanPhase.Success -> SuccessContent(phase, onAction)
                }
            }
        }
    }

    state.manualEntry?.let { entry ->
        ManualIsbnDialog(
            entry = entry,
            onValueChange = { onAction(ScanIsbnUIAction.OnManualIsbnChanged(it)) },
            onSubmit = { onAction(ScanIsbnUIAction.OnManualIsbnSubmitted) },
            onDismiss = { onAction(ScanIsbnUIAction.OnManualEntryDismissed) },
        )
    }

    val results = state.phase as? ScanPhase.Results
    val selection = results?.selection
    val selectedBook = selection?.let { s -> results.books.firstOrNull { it.id == s.bookId } }
    if (selection != null && selectedBook != null) {
        ConfirmAddBookSheet(
            book = selectedBook,
            selection = selection,
            onStatusChanged = { onAction(ScanIsbnUIAction.OnTargetStatusChanged(it)) },
            onTotalPagesChanged = { onAction(ScanIsbnUIAction.OnTotalPagesChanged(it)) },
            onConfirm = { onAction(ScanIsbnUIAction.OnConfirmAddClicked) },
            onDismiss = { onAction(ScanIsbnUIAction.OnSelectionDismissed) },
        )
    }
}

@Composable
private fun ScanningContent(
    state: ScanIsbnUIState,
    permissionRequester: CameraPermissionRequester,
    onAction: (ScanIsbnUIAction) -> Unit,
) {
    when {
        state.isCameraUnavailable -> ScanMessageContent(
            icon = Icons.Outlined.NoPhotography,
            title = stringResource(R.string.scan_isbn_camera_unavailable_title),
            message = stringResource(R.string.scan_isbn_camera_unavailable_message),
        ) {
            ManualFallbackActions(onAction)
        }

        state.cameraPermission == CameraPermission.UNKNOWN -> AppCircularLoadingIndicator()

        state.cameraPermission == CameraPermission.GRANTED -> Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(AppTheme.dimensions.paddingBig),
            verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingExtraSmall),
        ) {
            if (state.isCameraActive) {
                ScannerViewfinder(
                    scanHint = state.scanHint,
                    onBarcodeDetected = { onAction(ScanIsbnUIAction.OnBarcodeDetected(it)) },
                    onCameraUnavailable = { onAction(ScanIsbnUIAction.OnCameraUnavailable) },
                    modifier = Modifier.weight(1f),
                )
            } else {
                Box(modifier = Modifier.weight(1f))
            }
            ManualFallbackActions(onAction)
        }

        else -> {
            val isPermanentlyDenied = state.cameraPermission == CameraPermission.PERMANENTLY_DENIED
            ScanMessageContent(
                icon = Icons.Outlined.PhotoCamera,
                title = stringResource(R.string.scan_isbn_camera_permission_title),
                message = stringResource(
                    if (isPermanentlyDenied) {
                        R.string.scan_isbn_camera_permission_settings_message
                    } else {
                        R.string.scan_isbn_camera_permission_message
                    },
                ),
            ) {
                AppActionButton(
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResource(
                        if (isPermanentlyDenied) R.string.scan_isbn_open_settings else R.string.scan_isbn_allow_camera,
                    ),
                    onClick = if (isPermanentlyDenied) {
                        permissionRequester.openSettings
                    } else {
                        permissionRequester.request
                    },
                )
                ManualFallbackActions(onAction)
            }
        }
    }
}

@Composable
private fun ManualFallbackActions(onAction: (ScanIsbnUIAction) -> Unit) {
    AppActionButton(
        modifier = Modifier.fillMaxWidth(),
        text = stringResource(R.string.scan_isbn_enter_manually),
        style = ButtonStyle.White,
        onClick = { onAction(ScanIsbnUIAction.OnEnterIsbnClicked) },
    )
    AddWithoutIsbnButton(onAction)
}

@Composable
private fun AddWithoutIsbnButton(onAction: (ScanIsbnUIAction) -> Unit) {
    TextButton(
        modifier = Modifier.fillMaxWidth(),
        onClick = { onAction(ScanIsbnUIAction.OnAddManuallyClicked) },
    ) {
        Text(
            text = stringResource(R.string.scan_isbn_add_book_manually),
            color = colors.primary,
        )
    }
}

@Composable
private fun LoadingContent(isbn: String) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(modifier = Modifier.weight(1f)) {
            AppCircularLoadingIndicator()
        }
        Text(
            text = stringResource(R.string.scan_isbn_loading, isbn),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.secondary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .padding(AppTheme.dimensions.paddingBig),
        )
    }
}

@Composable
private fun ResultsContent(
    phase: ScanPhase.Results,
    onAction: (ScanIsbnUIAction) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(AppTheme.dimensions.paddingBig),
        verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingExtraSmall),
    ) {
        item {
            Column(
                modifier = Modifier.padding(bottom = AppTheme.dimensions.paddingSmall),
                verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingTiny),
            ) {
                Text(
                    text = stringResource(R.string.scan_isbn_results_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                )
                Text(
                    text = stringResource(R.string.scan_isbn_results_subtitle, phase.isbn),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.secondary,
                )
            }
        }

        items(phase.books, key = { it.id }) { book ->
            IsbnBookCard(
                book = book,
                onClick = { onAction(ScanIsbnUIAction.OnBookSelected(book.id)) },
            )
        }

        item {
            AppActionButton(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = AppTheme.dimensions.paddingSmall),
                text = stringResource(R.string.scan_isbn_scan_again),
                style = ButtonStyle.White,
                onClick = { onAction(ScanIsbnUIAction.OnScanAgainClicked) },
            )
        }
    }
}

@Composable
private fun EmptyContent(
    isbn: String,
    onAction: (ScanIsbnUIAction) -> Unit,
) {
    ScanMessageContent(
        icon = Icons.Outlined.SearchOff,
        title = stringResource(R.string.scan_isbn_empty_title),
        message = stringResource(R.string.scan_isbn_empty_message, isbn),
    ) {
        AppActionButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(R.string.scan_isbn_scan_again),
            onClick = { onAction(ScanIsbnUIAction.OnScanAgainClicked) },
        )
        ManualFallbackActions(onAction)
    }
}

@Composable
private fun ErrorContent(
    isbn: String,
    onAction: (ScanIsbnUIAction) -> Unit,
) {
    ScanMessageContent(
        icon = Icons.Outlined.CloudOff,
        title = stringResource(R.string.scan_isbn_error_title),
        message = stringResource(R.string.scan_isbn_error_message, isbn),
    ) {
        AppActionButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(R.string.scan_isbn_retry),
            onClick = { onAction(ScanIsbnUIAction.OnRetryClicked) },
        )
        AppActionButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(R.string.scan_isbn_scan_again),
            style = ButtonStyle.White,
            onClick = { onAction(ScanIsbnUIAction.OnScanAgainClicked) },
        )
        AddWithoutIsbnButton(onAction)
    }
}

@Composable
private fun SuccessContent(
    phase: ScanPhase.Success,
    onAction: (ScanIsbnUIAction) -> Unit,
) {
    ScanMessageContent(
        icon = Icons.Outlined.CheckCircle,
        title = stringResource(R.string.scan_isbn_success_title),
        message = stringResource(
            R.string.scan_isbn_success_message,
            phase.title,
            stringResource(phase.status.shelfLabelRes()),
        ),
    ) {
        if (phase.canAddAnother) {
            AppActionButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(R.string.scan_isbn_scan_again),
                onClick = { onAction(ScanIsbnUIAction.OnScanAgainClicked) },
            )
        }
        AppActionButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(R.string.scan_isbn_done),
            style = if (phase.canAddAnother) ButtonStyle.White else ButtonStyle.Primary,
            onClick = { onAction(ScanIsbnUIAction.OnDoneClicked) },
        )
    }
}
