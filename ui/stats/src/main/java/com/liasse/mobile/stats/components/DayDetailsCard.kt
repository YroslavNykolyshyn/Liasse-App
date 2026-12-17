package com.liasse.mobile.stats.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.stats.DayBookUi
import com.liasse.mobile.stats.DayDetailsUi
import com.liasse.mobile.stats.DaySessionUi
import com.liasse.mobile.stats.R

@Composable
fun DayDetailsCard(
    day: DayDetailsUi,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimensions = AppTheme.dimensions
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(dimensions.cornerRadiusExtraLarge)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(dimensions.dividerSize, colors.border, shape),
    ) {
        DayDetailsHeader(day = day, expanded = expanded, onToggle = onToggle)

        AnimatedVisibility(visible = expanded) {
            DayDetailsBody(day)
        }
    }
}

@Composable
private fun DayDetailsHeader(
    day: DayDetailsUi,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val dimensions = AppTheme.dimensions
    val colors = AppTheme.colors
    val locale = currentLocale()
    val title = remember(day.date, locale) { day.date.format(StatsFormats.fullDay(locale)) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) CHEVRON_EXPANDED_ROTATION else CHEVRON_COLLAPSED_ROTATION,
        label = "dayDetailsChevron",
    )
    val stateLabel = stringResource(if (expanded) R.string.stats_expanded else R.string.stats_collapsed)
    val summary = if (day.isEmpty) {
        stringResource(R.string.stats_day_empty_title)
    } else {
        listOf(
            pluralStringResource(R.plurals.stats_minutes, day.totalMinutes.toQuantity(), day.totalMinutes),
            pluralStringResource(R.plurals.stats_pages, day.pagesRead.toQuantity(), day.pagesRead),
        ).joinToString(SEPARATOR)
    }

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
                imageVector = Icons.Outlined.AutoStories,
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
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = summary,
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
private fun DayDetailsBody(day: DayDetailsUi) {
    val dimensions = AppTheme.dimensions
    val colors = AppTheme.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = dimensions.paddingExtraMedium,
                end = dimensions.paddingExtraMedium,
                bottom = dimensions.paddingExtraMedium,
            ),
        verticalArrangement = Arrangement.spacedBy(dimensions.paddingExtraSmall),
    ) {
        HorizontalDivider(color = colors.border, thickness = dimensions.dividerSize)

        if (day.isEmpty) {
            Text(
                text = stringResource(R.string.stats_day_empty_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
            return@Column
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(dimensions.paddingSmall),
            verticalArrangement = Arrangement.spacedBy(dimensions.paddingSmall),
        ) {
            StatChip(pluralStringResource(R.plurals.stats_minutes, day.totalMinutes.toQuantity(), day.totalMinutes))
            StatChip(pluralStringResource(R.plurals.stats_sessions, day.sessionCount, day.sessionCount))
            StatChip(pluralStringResource(R.plurals.stats_pages, day.pagesRead.toQuantity(), day.pagesRead))
        }

        day.books.forEach { book -> DayBookRow(book) }

        Column(verticalArrangement = Arrangement.spacedBy(dimensions.paddingTiny)) {
            day.sessions.forEach { session -> DaySessionRow(session) }
        }
    }
}

@Composable
private fun StatChip(text: String) {
    val dimensions = AppTheme.dimensions
    Text(
        text = text,
        modifier = Modifier
            .clip(RoundedCornerShape(dimensions.cornerRadiusSmall))
            .background(AppTheme.colors.surfaceVariant)
            .padding(horizontal = dimensions.paddingExtraSmall, vertical = dimensions.paddingTiny),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = AppTheme.colors.textPrimary,
    )
}

@Composable
private fun DayBookRow(book: DayBookUi) {
    val colors = AppTheme.colors
    Column {
        Text(
            text = book.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = listOf(
                book.author,
                pluralStringResource(R.plurals.stats_minutes, book.minutes.toQuantity(), book.minutes),
                pluralStringResource(R.plurals.stats_pages, book.pagesRead.toQuantity(), book.pagesRead),
            ).joinToString(SEPARATOR),
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DaySessionRow(session: DaySessionUi) {
    val colors = AppTheme.colors
    val locale = currentLocale()
    val formatter = remember(locale) { StatsFormats.time(locale) }
    val end = session.end?.format(formatter) ?: stringResource(R.string.stats_session_in_progress)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.stats_session_time_range, session.start.format(formatter), end),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textPrimary,
        )
        Text(
            text = listOf(
                pluralStringResource(R.plurals.stats_minutes, session.minutes.toQuantity(), session.minutes),
                pluralStringResource(R.plurals.stats_pages, session.pagesRead.toQuantity(), session.pagesRead),
            ).joinToString(SEPARATOR),
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
    }
}

private const val SEPARATOR = " · "
private const val CHEVRON_EXPANDED_ROTATION = 90f
private const val CHEVRON_COLLAPSED_ROTATION = 0f

private fun Long.toQuantity(): Int = coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
