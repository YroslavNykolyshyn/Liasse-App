package com.liasse.mobile.core.widgets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.liasse.mobile.core.theme.AppTheme

@Composable
fun AppGenreInput(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingSmall),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = AppTheme.colors.primary,
            fontWeight = FontWeight.Medium,
        )

        OutlinedTextField(
            value = value,
            onValueChange = {},
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
            readOnly = true,
            enabled = false,
            singleLine = true,
            placeholder = {
                Text(
                    text = placeholder,
                    color = AppTheme.colors.textHint,
                )
            },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = AppTheme.colors.secondary,
                )
            },
            shape = RoundedCornerShape(AppTheme.dimensions.cornerRadiusInput),
            colors = OutlinedTextFieldDefaults.colors(
                disabledTextColor = AppTheme.colors.textPrimary,
                disabledContainerColor = AppTheme.colors.inputBackground,
                disabledBorderColor = AppTheme.colors.border,
                disabledPlaceholderColor = AppTheme.colors.textHint,
                disabledTrailingIconColor = AppTheme.colors.secondary,
            ),
            textStyle = MaterialTheme.typography.bodyLarge,
        )
    }
}
