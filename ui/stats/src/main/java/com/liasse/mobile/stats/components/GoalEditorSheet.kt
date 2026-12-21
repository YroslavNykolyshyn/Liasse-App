package com.liasse.mobile.stats.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.core.theme.DMSerifDisplay
import com.liasse.mobile.core.widgets.AppActionButton
import com.liasse.mobile.core.widgets.AppNumberInput
import com.liasse.mobile.model.stats.GoalPeriodType
import com.liasse.mobile.stats.GoalEditorUi
import com.liasse.mobile.stats.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalEditorSheet(
    editor: GoalEditorUi,
    onValueChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val dimensions = AppTheme.dimensions
    val locale = currentLocale()
    val periodLabel = remember(editor.periodType, editor.month, locale) {
        when (editor.periodType) {
            GoalPeriodType.MONTH -> editor.month.format(StatsFormats.monthYear(locale))
                .replaceFirstChar { it.titlecase(locale) }

            GoalPeriodType.YEAR -> editor.month.year.toString()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = AppTheme.colors.surfaceVariant,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(
                    start = dimensions.paddingBig,
                    end = dimensions.paddingBig,
                    bottom = dimensions.paddingBig,
                ),
            verticalArrangement = Arrangement.spacedBy(dimensions.paddingMedium),
        ) {
            Text(
                text = stringResource(
                    if (editor.periodType == GoalPeriodType.MONTH) {
                        R.string.stats_goal_editor_monthly_title
                    } else {
                        R.string.stats_goal_editor_yearly_title
                    },
                    periodLabel,
                ),
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = DMSerifDisplay),
                color = AppTheme.colors.textPrimary,
            )
            AppNumberInput(
                label = stringResource(R.string.stats_goal_editor_label),
                value = editor.value,
                onAction = onValueChange,
                placeholder = stringResource(R.string.stats_goal_editor_placeholder),
                isError = editor.isError,
                errorMessage = if (editor.isError) stringResource(R.string.stats_goal_editor_error) else null,
            )
            AppActionButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(R.string.stats_goal_save),
                onClick = { if (!editor.isSaving) onSave() },
            )
        }
    }
}
