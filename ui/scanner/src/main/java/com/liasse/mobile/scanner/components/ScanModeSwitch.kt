package com.liasse.mobile.scanner.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.scanner.R

@Composable
internal fun ScanModeSwitch(
    isCoverSelected: Boolean,
    onBarcodeClick: () -> Unit,
    onCoverClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppTheme.dimensions.cornerRadiusLarge))
            .background(AppTheme.colors.surfaceVariant)
            .selectableGroup(),
    ) {
        ScanModeOption(
            text = stringResource(R.string.scan_mode_barcode),
            isSelected = !isCoverSelected,
            onClick = onBarcodeClick,
            modifier = Modifier.weight(1f),
        )
        ScanModeOption(
            text = stringResource(R.string.scan_mode_cover),
            isSelected = isCoverSelected,
            onClick = onCoverClick,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ScanModeOption(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(AppTheme.dimensions.cornerRadiusLarge)
    Box(
        modifier = modifier
            .heightIn(min = AppTheme.dimensions.minTouchTarget)
            .clip(shape)
            .background(if (isSelected) AppTheme.colors.accent else Color.Transparent)
            .border(
                width = AppTheme.dimensions.borderWidthMedium,
                color = if (isSelected) AppTheme.colors.primary else Color.Transparent,
                shape = shape,
            )
            .selectable(selected = isSelected, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isSelected) AppTheme.colors.textPrimary else AppTheme.colors.textSecondary,
        )
    }
}
