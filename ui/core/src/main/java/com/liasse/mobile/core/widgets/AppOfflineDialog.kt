package com.liasse.mobile.core.widgets

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.liasse.mobile.core.R
import com.liasse.mobile.core.theme.AppTheme

@Composable
fun AppOfflineDialog(
    message: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current

    AlertDialog(
        containerColor = AppTheme.colors.surface,
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.WifiOff, contentDescription = null) },
        title = { Text(stringResource(R.string.offline_title)) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = {
                context.openInternetSettings()
                onDismiss()
            }) { Text(stringResource(R.string.offline_open_settings)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.offline_not_now)) }
        },
    )
}

private fun Context.openInternetSettings() {
    try {
        startActivity(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY))
    } catch (_: ActivityNotFoundException) {
        startActivity(Intent(Settings.ACTION_SETTINGS))
    }
}
