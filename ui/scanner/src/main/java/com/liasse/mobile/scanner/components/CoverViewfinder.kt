package com.liasse.mobile.scanner.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.model.cover.AiQuota
import com.liasse.mobile.scanner.R
import com.liasse.mobile.scanner.camera.CoverCameraPreview
import com.liasse.mobile.scanner.camera.rememberCoverCamera
import com.liasse.mobile.scanner.cover.CoverScanUIAction

@Composable
internal fun CoverViewfinder(
    quota: AiQuota?,
    isCapturing: Boolean,
    onAction: (CoverScanUIAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val camera = rememberCoverCamera()

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingExtraSmall),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(AppTheme.dimensions.cornerRadiusLarge))
                .background(Color.Black),
        ) {
            CoverCameraPreview(
                camera = camera,
                onCameraUnavailable = { onAction(CoverScanUIAction.OnCameraUnavailable) },
                modifier = Modifier.fillMaxSize(),
            )
            CoverFrame()
        }

        ShutterButton(
            isCapturing = isCapturing,
            onClick = {
                onAction(CoverScanUIAction.OnCaptureStarted)
                camera.takePhoto(
                    onPhotoTaken = { onAction(CoverScanUIAction.OnPhotoTaken(it)) },
                    onFailed = { onAction(CoverScanUIAction.OnCaptureFailed) },
                )
            },
        )

        quota?.let {
            Text(
                text = pluralStringResource(R.plurals.cover_scan_quota, it.limit, it.remaining, it.limit),
                style = MaterialTheme.typography.bodyMedium,
                color = AppTheme.colors.textSecondary,
            )
        }
    }
}

@Composable
private fun CoverFrame() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(AppTheme.dimensions.paddingMedium),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(COVER_RATIO, matchHeightConstraintsFirst = true)
                    .border(
                        width = AppTheme.dimensions.borderWidthThick,
                        color = Color.White,
                        shape = RoundedCornerShape(AppTheme.dimensions.cornerRadiusSmall),
                    ),
            )
        }
        Text(
            text = stringResource(R.string.cover_scan_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(AppTheme.dimensions.paddingMedium),
        )
    }
}

@Composable
private fun ShutterButton(
    isCapturing: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(AppTheme.dimensions.buttonHeightLarge)
            .clip(CircleShape)
            .background(AppTheme.colors.primary)
            .clickable(enabled = !isCapturing, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (isCapturing) {
            CircularProgressIndicator(
                color = AppTheme.colors.onPrimary,
                modifier = Modifier.size(AppTheme.dimensions.iconSizeTiny),
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.PhotoCamera,
                contentDescription = stringResource(R.string.cover_scan_take_photo),
                tint = AppTheme.colors.onPrimary,
                modifier = Modifier.size(AppTheme.dimensions.iconSizeTiny),
            )
        }
    }
}

private const val COVER_RATIO = 2f / 3f
