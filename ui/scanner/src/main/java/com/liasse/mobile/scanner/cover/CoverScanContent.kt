package com.liasse.mobile.scanner.cover

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.NoPhotography
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.core.widgets.AppActionButton
import com.liasse.mobile.core.widgets.AppCircularLoadingIndicator
import com.liasse.mobile.core.widgets.ButtonStyle
import com.liasse.mobile.scanner.CameraPermission
import com.liasse.mobile.scanner.R
import com.liasse.mobile.scanner.camera.CameraPermissionRequester
import com.liasse.mobile.scanner.components.CameraPermissionContent
import com.liasse.mobile.scanner.components.CoverViewfinder
import com.liasse.mobile.scanner.components.ScanMessageContent

@Composable
internal fun CoverScanContent(
    state: CoverScanUIState,
    cameraPermission: CameraPermission,
    permissionRequester: CameraPermissionRequester,
    onAction: (CoverScanUIAction) -> Unit,
) {
    when (state.access) {
        CoverAccess.LOADING,
        CoverAccess.UNAVAILABLE,
        -> AppCircularLoadingIndicator()

        CoverAccess.SIGNED_OUT -> SignedOutContent(onAction)

        CoverAccess.CONSENT_NEEDED -> ConsentContent(onAction)

        CoverAccess.READY -> when (val phase = state.phase) {
            CoverPhase.Camera -> CameraContent(state, cameraPermission, permissionRequester, onAction)
            CoverPhase.Searching -> SearchingContent()
            CoverPhase.Unreadable -> UnreadableContent(onAction)
            CoverPhase.LimitReached -> LimitReachedContent(onAction)
            is CoverPhase.Failed -> FailedContent(phase.isOffline, onAction)
        }
    }
}

@Composable
private fun CameraContent(
    state: CoverScanUIState,
    cameraPermission: CameraPermission,
    permissionRequester: CameraPermissionRequester,
    onAction: (CoverScanUIAction) -> Unit,
) {
    when {
        state.isCameraUnavailable -> ScanMessageContent(
            icon = Icons.Outlined.NoPhotography,
            title = stringResource(R.string.scan_isbn_camera_unavailable_title),
            message = stringResource(R.string.cover_scan_camera_unavailable_message),
        ) {
            AddManuallyButton(onAction)
        }

        cameraPermission == CameraPermission.UNKNOWN -> AppCircularLoadingIndicator()

        cameraPermission == CameraPermission.GRANTED -> Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(AppTheme.dimensions.paddingBig),
        ) {
            CoverViewfinder(
                quota = state.quota,
                isCapturing = state.isCapturing,
                onAction = onAction,
                modifier = Modifier.weight(1f),
            )
            AddManuallyButton(onAction)
        }

        else -> CameraPermissionContent(
            isPermanentlyDenied = cameraPermission == CameraPermission.PERMANENTLY_DENIED,
            message = stringResource(R.string.cover_scan_camera_permission_message),
            permissionRequester = permissionRequester,
        ) {
            AddManuallyButton(onAction)
        }
    }
}

@Composable
private fun SignedOutContent(onAction: (CoverScanUIAction) -> Unit) {
    ScanMessageContent(
        icon = Icons.Outlined.AccountCircle,
        title = stringResource(R.string.cover_scan_sign_in_title),
        message = stringResource(R.string.cover_scan_sign_in_message),
    ) {
        PrimaryButton(R.string.cover_scan_sign_in) { onAction(CoverScanUIAction.OnSignInClicked) }
        AddManuallyButton(onAction)
    }
}

@Composable
private fun ConsentContent(onAction: (CoverScanUIAction) -> Unit) {
    ScanMessageContent(
        icon = Icons.Outlined.PhotoCamera,
        title = stringResource(R.string.cover_scan_consent_title),
        message = stringResource(R.string.cover_scan_consent_message),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingExtraSmall)) {
            AppActionButton(
                modifier = Modifier.weight(1f),
                text = stringResource(R.string.cover_scan_consent_not_now),
                style = ButtonStyle.White,
                onClick = { onAction(CoverScanUIAction.OnNotNowClicked) },
            )
            AppActionButton(
                modifier = Modifier.weight(1f),
                text = stringResource(R.string.cover_scan_consent_turn_on),
                style = ButtonStyle.White,
                onClick = { onAction(CoverScanUIAction.OnTurnOnAiClicked) },
            )
        }
    }
}

@Composable
private fun UnreadableContent(onAction: (CoverScanUIAction) -> Unit) {
    ScanMessageContent(
        icon = Icons.Outlined.SearchOff,
        title = stringResource(R.string.cover_scan_unreadable_title),
        message = stringResource(R.string.cover_scan_unreadable_message),
    ) {
        PrimaryButton(R.string.cover_scan_take_another) { onAction(CoverScanUIAction.OnTakeAnotherPhotoClicked) }
        AddManuallyButton(onAction)
    }
}

@Composable
private fun LimitReachedContent(onAction: (CoverScanUIAction) -> Unit) {
    ScanMessageContent(
        icon = Icons.Outlined.EventBusy,
        title = stringResource(R.string.cover_scan_limit_title),
        message = stringResource(R.string.cover_scan_limit_message),
    ) {
        PrimaryButton(R.string.cover_scan_use_barcode) { onAction(CoverScanUIAction.OnBarcodeSelected) }
        AddManuallyButton(onAction)
    }
}

@Composable
private fun FailedContent(
    isOffline: Boolean,
    onAction: (CoverScanUIAction) -> Unit,
) {
    ScanMessageContent(
        icon = if (isOffline) Icons.Outlined.CloudOff else Icons.Outlined.ErrorOutline,
        title = stringResource(if (isOffline) R.string.cover_scan_offline_title else R.string.scan_isbn_error_title),
        message = stringResource(
            if (isOffline) R.string.cover_scan_offline_message else R.string.cover_scan_error_message,
        ),
    ) {
        PrimaryButton(R.string.scan_isbn_retry) { onAction(CoverScanUIAction.OnRetryClicked) }
        AppActionButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(R.string.cover_scan_take_another),
            style = ButtonStyle.White,
            onClick = { onAction(CoverScanUIAction.OnTakeAnotherPhotoClicked) },
        )
        AddManuallyButton(onAction)
    }
}

@Composable
private fun SearchingContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(AppTheme.dimensions.paddingBig),
        verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingExtraSmall),
    ) {
        Text(
            text = stringResource(R.string.cover_scan_searching),
            style = MaterialTheme.typography.bodyLarge,
            color = AppTheme.colors.secondary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = AppTheme.dimensions.paddingSmall),
        )
        repeat(PLACEHOLDER_COUNT) { BookPlaceholder() }
    }
}

@Composable
private fun BookPlaceholder() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppTheme.dimensions.cornerRadiusMedium))
            .background(AppTheme.colors.inputBackground)
            .padding(AppTheme.dimensions.paddingExtraSmall),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingMedium),
    ) {
        PlaceholderBlock(Modifier.size(AppTheme.dimensions.coverSizeIsbnResult))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingSmall),
        ) {
            PlaceholderBlock(Modifier.fillMaxWidth().height(AppTheme.dimensions.paddingExtraMedium))
            PlaceholderBlock(Modifier.fillMaxWidth(0.6f).height(AppTheme.dimensions.paddingMedium))
        }
    }
}

@Composable
private fun PlaceholderBlock(modifier: Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(AppTheme.dimensions.cornerRadiusTiny))
            .background(AppTheme.colors.surfaceVariant),
    )
}

@Composable
private fun PrimaryButton(
    textRes: Int,
    onClick: () -> Unit,
) {
    AppActionButton(
        modifier = Modifier.fillMaxWidth(),
        text = stringResource(textRes),
        onClick = onClick,
    )
}

@Composable
private fun AddManuallyButton(onAction: (CoverScanUIAction) -> Unit) {
    TextButton(
        modifier = Modifier.fillMaxWidth(),
        onClick = { onAction(CoverScanUIAction.OnAddManuallyClicked) },
    ) {
        Text(
            text = stringResource(R.string.cover_scan_add_manually),
            color = AppTheme.colors.primary,
        )
    }
}

private const val PLACEHOLDER_COUNT = 3
