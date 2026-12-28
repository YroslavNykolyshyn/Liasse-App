package com.liasse.mobile.scanner

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liasse.mobile.core.navigation.ScanIsbn
import com.liasse.mobile.scanner.camera.rememberCameraPermissionRequester
import com.liasse.mobile.scanner.cover.CoverScanUIAction
import com.liasse.mobile.scanner.cover.CoverScanViewModel

@Composable
fun ScanIsbnRouter(data: ScanIsbn) {
    val viewModel = hiltViewModel<ScanIsbnViewModel, ScanIsbnViewModel.Factory> { factory ->
        factory.create(data.status)
    }
    val coverViewModel = hiltViewModel<CoverScanViewModel, CoverScanViewModel.Factory> { factory ->
        factory.create(data.status)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val coverState by coverViewModel.uiState.collectAsStateWithLifecycle()
    val permissionRequester = rememberCameraPermissionRequester { isGranted, canAskAgain ->
        viewModel.onAction(ScanIsbnUIAction.OnCameraPermissionResult(isGranted, canAskAgain))
    }

    LaunchedEffect(coverState.foundBooks) {
        if (coverState.foundBooks.isNotEmpty()) {
            viewModel.onAction(ScanIsbnUIAction.OnCoverBooksFound(coverState.foundBooks))
            coverViewModel.onAction(CoverScanUIAction.OnBooksShown)
        }
    }

    ScanIsbnScreen(
        state = state,
        coverState = coverState,
        permissionRequester = permissionRequester,
        onAction = viewModel::onAction,
        onCoverAction = coverViewModel::onAction,
    )
}
