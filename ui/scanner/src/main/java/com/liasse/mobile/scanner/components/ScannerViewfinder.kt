package com.liasse.mobile.scanner.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.scanner.R
import com.liasse.mobile.scanner.ScanHint
import com.liasse.mobile.scanner.camera.BarcodeCameraPreview

@Composable
internal fun ScannerViewfinder(
    scanHint: ScanHint?,
    onBarcodeDetected: (String) -> Unit,
    onCameraUnavailable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(AppTheme.dimensions.cornerRadiusLarge)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.Black),
    ) {
        BarcodeCameraPreview(
            onBarcodeDetected = onBarcodeDetected,
            onCameraUnavailable = onCameraUnavailable,
            modifier = Modifier.fillMaxSize(),
        )

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.8f)
                .aspectRatio(2f)
                .border(
                    width = AppTheme.dimensions.borderWidthThick,
                    color = Color.White,
                    shape = RoundedCornerShape(AppTheme.dimensions.cornerRadiusSmall),
                ),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(AppTheme.dimensions.paddingMedium),
        ) {
            Text(
                text = stringResource(scanHint.messageRes()),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun ScanHint?.messageRes(): Int = when (this) {
    null -> R.string.scan_isbn_hint
    ScanHint.NOT_AN_ISBN -> R.string.scan_isbn_not_an_isbn
    ScanHint.INVALID_CHECKSUM -> R.string.scan_isbn_invalid_checksum
}
