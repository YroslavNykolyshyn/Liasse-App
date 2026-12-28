package com.liasse.mobile.stats.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.core.theme.DMSerifDisplay
import com.liasse.mobile.stats.BookSpineUi
import com.liasse.mobile.stats.CalendarCellUi
import com.liasse.mobile.stats.MonthCardMapper
import com.liasse.mobile.stats.MonthCardStyle
import com.liasse.mobile.stats.MonthCardUi
import com.liasse.mobile.stats.R
import java.time.format.TextStyle as DateTextStyle

@Composable
internal fun MonthCard(
    card: MonthCardUi,
    modifier: Modifier = Modifier,
) {
    when (card.style) {
        MonthCardStyle.SHELF -> ShelfCard(card, modifier)
        MonthCardStyle.CALENDAR -> CalendarCard(card, modifier)
    }
}

@Composable
private fun ShelfCard(
    card: MonthCardUi,
    modifier: Modifier = Modifier,
) {
    val locale = currentLocale()
    val monthLabel = remember(card.month, locale) {
        card.month.format(StatsFormats.monthYear(locale)).replaceFirstChar { it.titlecase(locale) }
    }
    Column(
        modifier = modifier
            .background(ShelfBackground)
            .padding(
                start = AppTheme.dimensions.paddingHuge,
                top = AppTheme.dimensions.monthCardTopPadding,
                end = AppTheme.dimensions.paddingHuge,
            ),
    ) {
        Text(text = monthLabel, color = ShelfTextSecondary, fontSize = 20.sp, lineHeight = 26.sp)
        Spacer(Modifier.height(AppTheme.dimensions.paddingCompact))
        Text(
            text = pluralStringResource(R.plurals.stats_card_shelf_title, card.booksFinished, card.booksFinished),
            color = ShelfText,
            fontFamily = DMSerifDisplay,
            fontSize = 60.sp,
            lineHeight = 62.sp,
        )
        Spacer(Modifier.height(AppTheme.dimensions.paddingExtraBig))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(AppTheme.dimensions.monthCardShelfHeight),
            horizontalArrangement = Arrangement.spacedBy(
                MonthCardMapper.SPINE_GAP.dp,
                Alignment.CenterHorizontally,
            ),
            verticalAlignment = Alignment.Bottom,
        ) {
            card.spines.forEachIndexed { index, spine ->
                BookSpine(spine = spine, index = index, isTitleHidden = card.areTitlesHidden)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(AppTheme.dimensions.paddingRegular)
                .background(ShelfPlank, RoundedCornerShape(AppTheme.dimensions.cornerRadiusMini)),
        )
        Spacer(Modifier.height(AppTheme.dimensions.paddingLarge))
        Row(verticalAlignment = Alignment.Bottom) {
            ShelfFacts(card = card, modifier = Modifier.weight(1f))
            BrandMark(textColor = ShelfText)
        }
    }
}

@Composable
private fun ShelfFacts(
    card: MonthCardUi,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        if (card.booksNotShown > 0) {
            Text(
                text = stringResource(R.string.stats_card_more_books, card.booksNotShown),
                color = ShelfText,
                fontSize = 22.sp,
                lineHeight = 32.sp,
            )
        }
        if (card.readingDays > 0) {
            Text(
                text = pluralStringResource(R.plurals.stats_card_reading_days, card.readingDays, card.readingDays),
                color = ShelfText,
                fontSize = 22.sp,
                lineHeight = 32.sp,
            )
        }
        if (card.pagesRead > 0) {
            Text(
                text = pluralStringResource(R.plurals.stats_card_pages, card.pagesRead.toInt(), card.pagesRead),
                color = ShelfTextSecondary,
                fontSize = 22.sp,
                lineHeight = 32.sp,
            )
        }
    }
}

@Composable
private fun BookSpine(
    spine: BookSpineUi,
    index: Int,
    isTitleHidden: Boolean,
) {
    val colors = SpinePalette[index % SpinePalette.size]
    val dimensions = AppTheme.dimensions
    Column(
        modifier = Modifier
            .width(spine.width.dp)
            .height(SpineHeights[index % SpineHeights.size].dp)
            .background(
                colors.cloth,
                RoundedCornerShape(topStart = dimensions.paddingMini, topEnd = dimensions.paddingMini),
            )
            .padding(vertical = dimensions.paddingModerate),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SpineRule(spine = spine, color = colors.ink)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = dimensions.paddingNarrow),
            contentAlignment = Alignment.Center,
        ) {
            if (!isTitleHidden) {
                BasicText(
                    text = spine.title,
                    modifier = Modifier.rotateClockwise(),
                    style = TextStyle(
                        color = colors.ink,
                        fontFamily = DMSerifDisplay,
                        textAlign = TextAlign.Center,
                    ),
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = 15.sp,
                        maxFontSize = (spine.width * SPINE_TEXT_SHARE).sp,
                        stepSize = 1.sp,
                    ),
                )
            }
        }
        SpineRule(spine = spine, color = colors.ink)
    }
}

@Composable
private fun SpineRule(
    spine: BookSpineUi,
    color: Color,
) {
    Box(
        modifier = Modifier
            .width((spine.width * SPINE_RULE_SHARE).dp)
            .height(AppTheme.dimensions.borderWidthThick)
            .background(color),
    )
}

@Composable
private fun CalendarCard(
    card: MonthCardUi,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val locale = currentLocale()
    val monthName = remember(card.month, locale) {
        card.month.format(StatsFormats.month(locale)).replaceFirstChar { it.titlecase(locale) }
    }
    Column(
        modifier = modifier
            .background(colors.background)
            .padding(
                start = AppTheme.dimensions.paddingHuge,
                top = AppTheme.dimensions.monthCardTopPadding,
                end = AppTheme.dimensions.paddingHuge,
            ),
    ) {
        Text(
            text = stringResource(R.string.stats_card_eyebrow),
            color = colors.textPrimary.copy(alpha = SECONDARY_ALPHA),
            fontSize = 20.sp,
            lineHeight = 26.sp,
        )
        Text(
            text = monthName,
            color = colors.textPrimary,
            fontFamily = DMSerifDisplay,
            fontSize = 88.sp,
            lineHeight = 96.sp,
            maxLines = 1,
        )
        Spacer(Modifier.height(AppTheme.dimensions.paddingExtraBig))
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingSmall)) {
            card.weekDays.forEach { day ->
                Text(
                    text = day.getDisplayName(DateTextStyle.SHORT, locale).take(1).uppercase(locale),
                    modifier = Modifier.weight(1f),
                    color = colors.textPrimary.copy(alpha = SECONDARY_ALPHA),
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(AppTheme.dimensions.paddingNarrow))
        CalendarGrid(cells = card.cells)
        Spacer(Modifier.height(AppTheme.dimensions.paddingLarge))
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingExtraLarge)) {
            CalendarFact(card.readingDays.toString(), stringResource(R.string.stats_card_days_label))
            if (card.pagesRead > 0) {
                CalendarFact(card.pagesRead.toString(), stringResource(R.string.stats_card_pages_label))
            }
        }
        Spacer(Modifier.height(AppTheme.dimensions.paddingBig))
        BrandMark(textColor = colors.textPrimary)
    }
}

@Composable
private fun CalendarGrid(cells: List<CalendarCellUi>) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingSmall)) {
        cells.chunked(DAYS_IN_WEEK).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingSmall)) {
                week.forEach { cell ->
                    when (cell) {
                        is CalendarCellUi.Blank -> Spacer(Modifier.weight(1f))
                        is CalendarCellUi.Day -> CalendarDay(day = cell, modifier = Modifier.weight(1f))
                    }
                }
                repeat(DAYS_IN_WEEK - week.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun CalendarDay(
    day: CalendarCellUi.Day,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    Box(
        modifier = modifier
            .height(AppTheme.dimensions.monthCardDayHeight)
            .clip(CircleShape)
            .background(if (day.hasReading) colors.primary else colors.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = day.date.dayOfMonth.toString(),
            color = if (day.hasReading) colors.onPrimary else colors.textPrimary.copy(alpha = SECONDARY_ALPHA),
            fontSize = 20.sp,
        )
    }
}

@Composable
private fun CalendarFact(
    value: String,
    label: String,
) {
    val colors = AppTheme.colors
    Column {
        Text(
            text = value,
            color = colors.textPrimary,
            fontFamily = DMSerifDisplay,
            fontSize = 48.sp,
            lineHeight = 52.sp,
        )
        Text(
            text = label,
            color = colors.textPrimary.copy(alpha = SECONDARY_ALPHA),
            fontSize = 18.sp,
            lineHeight = 24.sp,
        )
    }
}

@Composable
private fun BrandMark(textColor: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingNarrow),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(modifier = Modifier.size(AppTheme.dimensions.monthCardRibbonSize)) {
            val ribbon = Path().apply {
                lineTo(size.width, 0f)
                lineTo(size.width, size.height)
                lineTo(size.width / 2, size.height * RIBBON_NOTCH)
                lineTo(0f, size.height)
                close()
            }
            drawPath(ribbon, BrandRibbon)
        }
        Text(
            text = stringResource(R.string.stats_card_brand),
            color = textColor,
            fontFamily = DMSerifDisplay,
            fontSize = 24.sp,
            lineHeight = 30.sp,
        )
    }
}

private fun Modifier.rotateClockwise(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(
        Constraints(maxWidth = constraints.maxHeight, maxHeight = constraints.maxWidth),
    )
    layout(placeable.height, placeable.width) {
        placeable.placeWithLayer(
            x = (placeable.height - placeable.width) / 2,
            y = (placeable.width - placeable.height) / 2,
        ) {
            rotationZ = QUARTER_TURN
        }
    }
}

@Immutable
private data class SpineColors(
    val cloth: Color,
    val ink: Color,
)

private const val DAYS_IN_WEEK = 7
private const val QUARTER_TURN = 90f
private const val SECONDARY_ALPHA = 0.75f
private const val SPINE_TEXT_SHARE = 0.4f
private const val SPINE_RULE_SHARE = 0.7f
private const val RIBBON_NOTCH = 0.72f

private val ShelfBackground = Color(0xFF2E1F15)
private val ShelfText = Color(0xFFF8F5EF)
private val ShelfTextSecondary = Color(0xFFD0B79F)
private val ShelfPlank = Color(0xFF73513D)
private val BrandRibbon = Color(0xFFD99A5B)

private val SpineHeights = listOf(336, 296, 262, 318, 280, 326, 270)
private val SpinePalette = listOf(
    SpineColors(cloth = Color(0xFFD99A5B), ink = Color(0xFF2A1D13)),
    SpineColors(cloth = Color(0xFF8CC49D), ink = Color(0xFF16261B)),
    SpineColors(cloth = Color(0xFFF1E3CC), ink = Color(0xFF7A2D3F)),
    SpineColors(cloth = Color(0xFF8FB0D0), ink = Color(0xFF14222F)),
    SpineColors(cloth = Color(0xFFD883A6), ink = Color(0xFF33101F)),
)
