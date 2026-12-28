package com.liasse.mobile.scanner.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.liasse.mobile.core.widgets.AppActionButton
import com.liasse.mobile.scanner.R
import com.liasse.mobile.scanner.camera.CameraPermissionRequester

@Composable
internal fun CameraPermissionContent(
    isPermanentlyDenied: Boolean,
    message: String,
    permissionRequester: CameraPermissionRequester,
    fallbackActions: @Composable () -> Unit,
) {
    ScanMessageContent(
        icon = Icons.Outlined.PhotoCamera,
        title = stringResource(R.string.scan_isbn_camera_permission_title),
        message = if (isPermanentlyDenied) {
            stringResource(R.string.scan_isbn_camera_permission_settings_message)
        } else {
            message
        },
    ) {
        AppActionButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(
                if (isPermanentlyDenied) R.string.scan_isbn_open_settings else R.string.scan_isbn_allow_camera,
            ),
            onClick = if (isPermanentlyDenied) permissionRequester.openSettings else permissionRequester.request,
        )
        fallbackActions()
    }
}
