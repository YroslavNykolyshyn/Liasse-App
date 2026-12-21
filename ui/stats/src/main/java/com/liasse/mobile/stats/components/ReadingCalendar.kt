package com.liasse.mobile.stats.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.core.theme.DMSerifDisplay
import com.liasse.mobile.stats.CalendarCellUi
import com.liasse.mobile.stats.CalendarMonthUi
import com.liasse.mobile.stats.DayDetailsUi
import com.liasse.mobile.stats.R
import java.time.LocalDate
import java.time.format.TextStyle

private const val DAYS_IN_WEEK = 7

@Composable
fun ReadingCalendar(
    calendar: CalendarMonthUi,
    selectedDay: DayDetailsUi?,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDayClick: (LocalDate) -> Unit,
    onDayDetailsCollapse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimensions = AppTheme.dimensions
    val colors = AppTheme.colors
    val locale = currentLocale()
    val monthTitle = remember(calendar.month, locale) {
        calendar.month.format(StatsFormats.monthYear(locale)).replaceFirstChar { it.titlecase(locale) }
    }
    val todayLabel = remember(calendar.today, locale) { calendar.today.format(StatsFormats.fullDay(locale)) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(dimensions.cornerRadiusExtraLarge))
            .background(colors.surfaceVariant)
            .border(dimensions.dividerSize, colors.border, RoundedCornerShape(dimensions.cornerRadiusExtraLarge))
            .padding(dimensions.paddingExtraMedium),
        verticalArrangement = Arrangement.spacedBy(dimensions.paddingMedium),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = monthTitle,
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = DMSerifDisplay),
                    color = colors.textPrimary,
                )
                Text(
                    text = stringResource(R.string.stats_today_is, todayLabel),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            IconButton(onClick = onPreviousMonth) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.stats_previous_month),
                    tint = colors.textPrimary,
                )
            }
            IconButton(onClick = onNextMonth, enabled = calendar.canGoNext) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.stats_next_month),
                    tint = if (calendar.canGoNext) colors.textPrimary else colors.textHint,
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            calendar.weekDays.forEach { day ->
                Text(
                    text = day.getDisplayName(TextStyle.SHORT, locale).take(1).uppercase(locale),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textSecondary,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(dimensions.paddingTiny)) {
            calendar.cells.chunked(DAYS_IN_WEEK).forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEach { cell ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (cell is CalendarCellUi.Day) {
                                CalendarDayCell(day = cell, onClick = { onDayClick(cell.date) })
                            }
                        }
                    }
                    repeat(DAYS_IN_WEEK - week.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        HorizontalDivider(color = colors.border, thickness = dimensions.dividerSize)

        Column {
            CalendarLegend()
            SelectedDayDetails(day = selectedDay, onCollapse = onDayDetailsCollapse)
        }
    }
}

@Composable
private fun SelectedDayDetails(
    day: DayDetailsUi?,
    onCollapse: () -> Unit,
) {
    val dimensions = AppTheme.dimensions
    var shownDay by remember { mutableStateOf(day) }
    if (day != null) shownDay = day

    AnimatedVisibility(visible = day != null) {
        shownDay?.let { details ->
            Column(
                modifier = Modifier.padding(top = dimensions.paddingMedium),
                verticalArrangement = Arrangement.spacedBy(dimensions.paddingMedium),
            ) {
                HorizontalDivider(color = AppTheme.colors.border, thickness = dimensions.dividerSize)
                DayDetails(day = details, onCollapse = onCollapse)
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    day: CalendarCellUi.Day,
    onClick: () -> Unit,
) {
    val colors = AppTheme.colors
    val dimensions = AppTheme.dimensions
    val fill = when {
        day.hasReading -> colors.primary
        day.isSelected -> colors.accent
        else -> Color.Transparent
    }
    val ring = when {
        day.isToday -> colors.textPrimary
        day.isSelected && day.hasReading -> colors.accent
        else -> null
    }
    val textColor = when {
        day.hasReading -> colors.onPrimary
        day.isFuture -> colors.textHint
        else -> colors.textPrimary
    }
    val locale = currentLocale()
    val dateLabel = remember(day.date, locale) { day.date.format(StatsFormats.fullDay(locale)) }
    val description = stringResource(
        if (day.hasReading) R.string.stats_day_read_description else R.string.stats_day_no_reading_description,
        dateLabel,
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(dimensions.paddingTinyExtra)
            .clip(CircleShape)
            .background(fill)
            .then(
                if (ring != null) Modifier.border(dimensions.borderWidthThick, ring, CircleShape) else Modifier,
            )
            .clickable(enabled = !day.isFuture, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = description
                selected = day.isSelected
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = day.date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (day.isToday || day.isSelected) FontWeight.Bold else FontWeight.Normal,
            color = textColor,
        )
    }
}

@Composable
private fun CalendarLegend() {
    val colors = AppTheme.colors
    val dimensions = AppTheme.dimensions
    Row(
        horizontalArrangement = Arrangement.spacedBy(dimensions.paddingMedium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LegendItem(label = stringResource(R.string.stats_legend_read)) {
            Modifier.background(colors.primary, CircleShape)
        }
        LegendItem(label = stringResource(R.string.stats_legend_no_entry)) {
            Modifier.border(dimensions.dividerSize, colors.outline, CircleShape)
        }
        LegendItem(label = stringResource(R.string.stats_legend_today)) {
            Modifier.border(dimensions.borderWidthThick, colors.textPrimary, CircleShape)
        }
    }
}

@Composable
private fun LegendItem(
    label: String,
    marker: @Composable () -> Modifier,
) {
    val dimensions = AppTheme.dimensions
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(dimensions.paddingExtraSmall).then(marker()))
        Spacer(modifier = Modifier.width(dimensions.paddingSmall))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = AppTheme.colors.textSecondary,
        )
    }
}
