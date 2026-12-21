package com.liasse.mobile.stats.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.core.theme.DMSerifDisplay
import com.liasse.mobile.model.stats.GoalPeriodType
import com.liasse.mobile.stats.GoalUi
import com.liasse.mobile.stats.R

@Composable
fun GoalCard(
    goal: GoalUi,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimensions = AppTheme.dimensions
    val colors = AppTheme.colors
    val locale = currentLocale()
    val periodLabel = remember(goal.periodType, goal.month, locale) {
        when (goal.periodType) {
            GoalPeriodType.MONTH -> goal.month.format(StatsFormats.monthYear(locale))
                .replaceFirstChar { it.titlecase(locale) }

            GoalPeriodType.YEAR -> goal.month.year.toString()
        }
    }
    val title = stringResource(
        if (goal.periodType == GoalPeriodType.MONTH) R.string.stats_monthly_goal else R.string.stats_yearly_goal,
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(dimensions.cornerRadiusExtraLarge))
            .background(colors.surfaceVariant)
            .padding(dimensions.paddingExtraMedium),
        verticalArrangement = Arrangement.spacedBy(dimensions.paddingSmall),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                )
                Text(
                    text = periodLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
            if (goal.isEditable) {
                TextButton(onClick = onEdit) {
                    Text(
                        text = stringResource(if (goal.hasGoal) R.string.stats_goal_edit else R.string.stats_goal_set),
                        color = colors.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        if (!goal.hasGoal) {
            Text(
                text = stringResource(R.string.stats_goal_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
            return@Column
        }

        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = stringResource(R.string.stats_goal_progress, goal.current, goal.target),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.headlineLarge.copy(fontFamily = DMSerifDisplay),
                color = colors.primary,
            )
            Text(
                text = stringResource(R.string.stats_goal_percent, goal.percent),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
            )
        }
        Text(
            text = stringResource(R.string.stats_goal_metric),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )
        GoalProgressBar(fraction = goal.fraction)
        Text(
            text = when {
                goal.overTarget > 0 -> stringResource(R.string.stats_goal_over, goal.overTarget)
                goal.isCompleted -> stringResource(R.string.stats_goal_reached)
                else -> pluralStringResource(R.plurals.stats_goal_remaining, goal.remaining, goal.remaining)
            },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (goal.isCompleted) FontWeight.SemiBold else FontWeight.Normal,
            color = if (goal.isCompleted) colors.primary else colors.textPrimary,
        )
        if (goal.isInherited) {
            Text(
                text = stringResource(R.string.stats_goal_inherited),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
fun GoalProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
) {
    val dimensions = AppTheme.dimensions
    val shape = RoundedCornerShape(dimensions.progressBarHeight)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(dimensions.progressBarHeight)
            .clip(shape)
            .background(AppTheme.colors.accent)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f) },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .fillMaxHeight()
                .clip(shape)
                .background(AppTheme.colors.primary),
        )
    }
}
