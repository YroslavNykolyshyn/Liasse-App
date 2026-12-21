package com.liasse.mobile.core.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.liasse.mobile.core.R
import com.liasse.mobile.core.theme.AppTheme

@Composable
fun AppTopBar(
    modifier: Modifier = Modifier,
    title: String,
    onAction: () -> Unit,
    enabled: Boolean = true,
    showEditAction: Boolean = false,
    onEditClick: () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(AppTheme.dimensions.topBarHeight)
            .background(AppTheme.colors.inputBackground)
            .padding(horizontal = AppTheme.dimensions.paddingExtraMedium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingRegular),
    ) {
        IconButton(
            onClick = onAction,
            modifier = Modifier
                .size(AppTheme.dimensions.topBarButtonSize)
                .border(
                    width = AppTheme.dimensions.dividerSize,
                    color = AppTheme.colors.border,
                    shape = CircleShape,
                ),
            enabled = enabled,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.navigate_back),
                tint = AppTheme.colors.primary,
            )
        }

        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleLarge,
            color = AppTheme.colors.primary,
            fontWeight = FontWeight.SemiBold,
        )

        if (showEditAction) {
            IconButton(
                modifier = Modifier
                    .border(
                        width = AppTheme.dimensions.dividerSize,
                        color = AppTheme.colors.border,
                        shape = CircleShape,
                    ),
                onClick = onEditClick,
                enabled = enabled,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = stringResource(R.string.edit_book),
                    tint = AppTheme.colors.primary,
                )
            }
        }
    }
}
