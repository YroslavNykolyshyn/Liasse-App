package com.liasse.mobile.stats.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.core.theme.DMSerifDisplay
import com.liasse.mobile.stats.CalendarCellUi
import com.liasse.mobile.stats.CalendarMonthUi
import com.liasse.mobile.stats.R
import java.time.LocalDate
import java.time.format.TextStyle

private const val DAYS_IN_WEEK = 7
private const val CHEVRON_EXPANDED_ROTATION = 90f
private const val CHEVRON_COLLAPSED_ROTATION = 0f

@Composable
fun ReadingCalendar(
    calendar: CalendarMonthUi,
    expanded: Boolean,
    onToggle: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimensions = AppTheme.dimensions
    val colors = AppTheme.colors
    val locale = currentLocale()
    val monthTitle = remember(calendar.month, locale) {
        calendar.month.format(StatsFormats.monthYear(locale)).replaceFirstChar { it.titlecase(locale) }
    }
    val shape = RoundedCornerShape(dimensions.cornerRadiusExtraLarge)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(dimensions.dividerSize, colors.border, shape),
    ) {
        CalendarHeader(
            monthTitle = monthTitle,
            readingDays = calendar.cells.count { it is CalendarCellUi.Day && it.hasReading },
            expanded = expanded,
            onToggle = onToggle,
        )

        AnimatedVisibility(visible = expanded) {
            CalendarBody(
                calendar = calendar,
                monthTitle = monthTitle,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth,
                onDayClick = onDayClick,
            )
        }
    }
}

@Composable
private fun CalendarHeader(
    monthTitle: String,
    readingDays: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val dimensions = AppTheme.dimensions
    val colors = AppTheme.colors
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) CHEVRON_EXPANDED_ROTATION else CHEVRON_COLLAPSED_ROTATION,
        label = "calendarChevron",
    )
    val stateLabel = stringResource(if (expanded) R.string.stats_expanded else R.string.stats_collapsed)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .semantics { stateDescription = stateLabel }
            .padding(horizontal = dimensions.paddingMedium, vertical = dimensions.paddingExtraSmall),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimensions.paddingMedium),
    ) {
        Box(
            modifier = Modifier
                .size(dimensions.iconContainerSize)
                .clip(RoundedCornerShape(dimensions.cornerRadiusSmall))
                .background(colors.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarMonth,
                contentDescription = null,
                tint = colors.onPrimary,
                modifier = Modifier.size(dimensions.iconSizeLarge),
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(dimensions.paddingTinyExtra),
        ) {
            Text(
                text = stringResource(R.string.stats_calendar_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(
                    R.string.stats_calendar_summary,
                    monthTitle,
                    pluralStringResource(R.plurals.stats_calendar_reading_days, readingDays, readingDays),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.rotate(chevronRotation),
        )
    }
}

@Composable
private fun CalendarBody(
    calendar: CalendarMonthUi,
    monthTitle: String,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDayClick: (LocalDate) -> Unit,
) {
    val dimensions = AppTheme.dimensions
    val colors = AppTheme.colors
    val locale = currentLocale()
    val todayLabel = remember(calendar.today, locale) { calendar.today.format(StatsFormats.fullDay(locale)) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = dimensions.paddingExtraMedium,
                end = dimensions.paddingExtraMedium,
                bottom = dimensions.paddingExtraMedium,
            ),
        verticalArrangement = Arrangement.spacedBy(dimensions.paddingMedium),
    ) {
        HorizontalDivider(color = colors.border, thickness = dimensions.dividerSize)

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
        CalendarLegend()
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
                if (ring != null) Modifier.border(dimensions.borderWidthThick, ring, CircleShape) else Modifier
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
private fun LegendItem(label: String, marker: @Composable () -> Modifier) {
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
