package com.liasse.mobile.core.widgets

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.liasse.mobile.core.R
import com.liasse.mobile.core.theme.AppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppModalBottomSheet(
    visible: Boolean,
    onGalleryClick: () -> Unit,
    onCameraClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (visible) {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            scrimColor = Color.Black.copy(alpha = 0.32f),
            tonalElevation = AppTheme.dimensions.elevationNone,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = AppTheme.dimensions.paddingBig),
            ) {
                Text(
                    text = stringResource(R.string.add_book_cover),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = AppTheme.dimensions.paddingMedium),
                )

                ListItem(
                    onClick = onGalleryClick,
                    leadingContent = {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
                    },
                    supportingContent = { Text(stringResource(R.string.cover_gallery_description)) },
                    content = { Text(stringResource(R.string.cover_gallery)) },
                )

                ListItem(
                    onClick = onCameraClick,
                    leadingContent = {
                        Icon(Icons.Outlined.CameraAlt, contentDescription = null)
                    },
                    supportingContent = { Text(stringResource(R.string.cover_camera_description)) },
                    content = { Text(stringResource(R.string.cover_camera)) },
                )
            }
        }
    }
}
