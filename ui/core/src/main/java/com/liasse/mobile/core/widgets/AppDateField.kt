package com.liasse.mobile.core.widgets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.liasse.mobile.core.theme.AppTheme

@Composable
fun AppDateField(
    value: String,
    valueColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Column(modifier = modifier) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(AppTheme.dimensions.inputHeight)
                .clickable(enabled = enabled, onClick = onClick),
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(
                width = AppTheme.dimensions.dividerSize,
                color = AppTheme.colors.border,
            ),
            color = AppTheme.colors.inputBackground,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = AppTheme.dimensions.paddingExtraSmall),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = value,
                    modifier = Modifier.weight(1f),
                    color = valueColor,
                    style = MaterialTheme.typography.bodyLarge,
                )

                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = null,
                    tint = AppTheme.colors.primary,
                )
            }
        }
    }
}
