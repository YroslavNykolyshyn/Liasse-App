package com.liasse.mobile.nav3

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.liasse.mobile.core.widgets.AppCircularLoadingIndicator

@Composable
fun NavigationLockOverlay(locked: Boolean) {
    BackHandler(enabled = locked) {}
    if (!locked) return
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = SCRIM_ALPHA))
            .clickable(interactionSource = null, indication = null, onClick = {}),
    ) {
        AppCircularLoadingIndicator()
    }
}

private const val SCRIM_ALPHA = 0.32f
