package com.liasse.mobile.core.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import com.liasse.mobile.core.theme.AppTheme

@Composable
fun AppNumberInput(
    label: String,
    value: String,
    onAction: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    height: Dp? = null,
    readOnly: Boolean = false,
    isError: Boolean = false,
    errorMessage: String? = null,
) {
    val fieldShape = RoundedCornerShape(AppTheme.dimensions.cornerRadiusInput)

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
            onValueChange = { input ->
                val filteredValue = input.filter { it.isDigit() }
                onAction(filteredValue)
            },
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (height != null) {
                        Modifier.height(height)
                    } else {
                        Modifier
                    },
                ),
            placeholder = {
                Text(
                    text = placeholder,
                    color = AppTheme.colors.textHint,
                )
            },
            singleLine = true,
            shape = fieldShape,
            isError = isError,
            supportingText = {
                errorMessage?.let { Text(it) }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = AppTheme.colors.textPrimary,
                unfocusedTextColor = AppTheme.colors.textPrimary,
                focusedContainerColor = AppTheme.colors.inputBackground,
                unfocusedContainerColor = AppTheme.colors.inputBackground,
                errorContainerColor = AppTheme.colors.errorContainerColor,
                focusedBorderColor = AppTheme.colors.focusedColor,
                unfocusedBorderColor = AppTheme.colors.border,
                errorBorderColor = AppTheme.colors.errorColor,
                focusedSupportingTextColor = AppTheme.colors.errorColor,
                cursorColor = AppTheme.colors.focusedColor,
            ),
            textStyle = MaterialTheme.typography.bodyLarge,
            readOnly = readOnly,
        )
    }
}
