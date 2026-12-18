package com.liasse.mobile.scanner

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liasse.mobile.core.navigation.ScanIsbn
import com.liasse.mobile.scanner.camera.rememberCameraPermissionRequester

@Composable
fun ScanIsbnRouter(
    data: ScanIsbn,
) {
    val viewModel = hiltViewModel<ScanIsbnViewModel, ScanIsbnViewModel.Factory> { factory ->
        factory.create(data.status)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val permissionRequester = rememberCameraPermissionRequester { isGranted, canAskAgain ->
        viewModel.onAction(ScanIsbnUIAction.OnCameraPermissionResult(isGranted, canAskAgain))
    }

    ScanIsbnScreen(
        state = state,
        permissionRequester = permissionRequester,
        onAction = viewModel::onAction,
    )
}
