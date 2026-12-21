package com.liasse.mobile.core.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.liasse.mobile.core.R
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.core.utils.ProvideAppLocale
import com.liasse.mobile.core.utils.appLocale

@Composable
fun AppDataPickerField(
    startDate: Long?,
    endDate: Long?,
    onStartDateChange: (Long?) -> Unit,
    onEndDateChange: (Long?) -> Unit,
    enabled: Boolean = true,
) {
    var showStartedDatePicker by remember { mutableStateOf(false) }
    var showFinishedDatePicker by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingSmall),
    ) {
        Text(
            text = stringResource(R.string.select_reading_period),
            style = MaterialTheme.typography.labelLarge,
            color = AppTheme.colors.primary,
            fontWeight = FontWeight.Medium,
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingExtraSmall),
        ) {
            AppDateField(
                value = startDate?.let(::formatDate) ?: stringResource(R.string.start_date),
                valueColor = if (startDate == null) AppTheme.colors.textHint else AppTheme.colors.textPrimary,
                onClick = { showStartedDatePicker = true },
                modifier = Modifier.weight(1f),
                enabled = enabled,
            )

            AppDateField(
                value = endDate?.let(::formatDate) ?: stringResource(R.string.end_date),
                valueColor = if (endDate == null) AppTheme.colors.textHint else AppTheme.colors.textPrimary,
                onClick = { showFinishedDatePicker = true },
                modifier = Modifier.weight(1f),
                enabled = enabled,
            )
        }
    }

    if (showStartedDatePicker) {
        AppDatePicker(
            onDateSelected = { date ->
                onStartDateChange(date)
                showStartedDatePicker = false
            },
            onDismiss = { showStartedDatePicker = false },
        )
    }

    if (showFinishedDatePicker) {
        AppDatePicker(
            onDateSelected = { date ->
                onEndDateChange(date)
                showFinishedDatePicker = false
            },
            onDismiss = { showFinishedDatePicker = false },
        )
    }
}

@Composable
fun AppDatePicker(
    onDateSelected: (Long?) -> Unit,
    onDismiss: () -> Unit,
) {
    ProvideAppLocale {
        val datePickerState = rememberDatePickerState()

        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(onClick = {
                    onDateSelected(datePickerState.selectedDateMillis)
                    onDismiss()
                }) {
                    Text(stringResource(R.string.action_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        ) {
            ProvideAppLocale {
                DatePicker(state = datePickerState)
            }
        }
    }
}

private fun formatDate(millis: Long): String = java.text.SimpleDateFormat(
    "dd MMM yyyy",
    appLocale(),
).format(java.util.Date(millis))
