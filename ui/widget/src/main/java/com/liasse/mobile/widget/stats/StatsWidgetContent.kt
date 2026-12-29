package com.liasse.mobile.widget.stats

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.liasse.mobile.core.utils.appLocale
import com.liasse.mobile.widget.R
import com.liasse.mobile.widget.WidgetColors
import com.liasse.mobile.widget.WidgetPadding
import com.liasse.mobile.widget.WidgetSurface
import com.liasse.mobile.widget.WidgetTab
import com.liasse.mobile.widget.widgetFontScale
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import kotlin.math.min
import java.time.format.TextStyle as DateTextStyle

private val HeaderHeight = 28.dp
private val WeekDaysHeight = 18.dp
private val MinWeekHeight = 26.dp
private val MaxDaySize = 44.dp
private const val LINE_HEIGHT = 1.35f

@Composable
internal fun StatsWidgetContent(
    state: StatsWidgetState,
    covers: Map<String, Bitmap>,
    colors: WidgetColors,
) {
    val size = LocalSize.current
    val fontScale = widgetFontScale()
    val headerHeight = HeaderHeight * fontScale
    val weekDaysHeight = WeekDaysHeight * fontScale
    val weeksHeight = size.height - WidgetPadding * 2 - headerHeight - weekDaysHeight
    val weeks = state.visibleWeeks((weeksHeight / (MinWeekHeight * fontScale)).toInt().coerceAtLeast(1))
    val weekHeight = weeksHeight / weeks.size
    val daySize = min(MaxDaySize, min(weekHeight, (size.width - WidgetPadding * 2) / DAYS_IN_WEEK))

    WidgetSurface(colors = colors, tab = WidgetTab.STATS) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            MonthHeader(state, colors, headerHeight)
            WeekDays(state.weekDays, colors, weekDaysHeight)
            weeks.forEach { week ->
                Row(modifier = GlanceModifier.fillMaxWidth().height(weekHeight)) {
                    week.forEach { day ->
                        Box(
                            modifier = GlanceModifier.defaultWeight().height(weekHeight),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (day != null) Day(day, covers[day.coverPath], colors, daySize)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthHeader(
    state: StatsWidgetState,
    colors: WidgetColors,
    height: Dp,
) {
    val context = LocalContext.current
    val month = state.month.format(DateTimeFormatter.ofPattern("LLLL", appLocale()))

    Row(
        modifier = GlanceModifier.fillMaxWidth().height(height).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = month,
            modifier = GlanceModifier.defaultWeight(),
            style = TextStyle(
                color = colors.textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
            ),
            maxLines = 1,
        )
        Text(
            text = context.resources.getQuantityString(
                R.plurals.widget_reading_days,
                state.readingDays,
                state.readingDays,
            ),
            style = TextStyle(color = colors.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
    }
}

@Composable
private fun WeekDays(
    weekDays: List<DayOfWeek>,
    colors: WidgetColors,
    height: Dp,
) {
    val locale = appLocale()

    Row(
        modifier = GlanceModifier.fillMaxWidth().height(height),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        weekDays.forEach { day ->
            Text(
                text = day.getDisplayName(DateTextStyle.SHORT, locale).take(1).uppercase(locale),
                modifier = GlanceModifier.defaultWeight(),
                style = TextStyle(
                    color = colors.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun Day(
    day: WidgetDay,
    cover: Bitmap?,
    colors: WidgetColors,
    size: Dp,
) {
    val fontSize = min(12f, (size.value - 8f) / (LINE_HEIGHT * widgetFontScale())).sp
    val outline = if (day.isToday) {
        GlanceModifier.background(
            imageProvider = ImageProvider(R.drawable.widget_today),
            colorFilter = ColorFilter.tint(colors.primary),
        )
    } else {
        GlanceModifier
    }

    Box(
        modifier = GlanceModifier.size(size).then(outline).padding(3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = GlanceModifier.fillMaxSize().then(dayBackground(day, cover, colors)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = day.dayOfMonth.toString(),
                style = TextStyle(
                    color = when {
                        cover != null -> colors.onCover
                        day.hasReading -> colors.onPrimary
                        day.isToday -> colors.primary
                        day.isFuture -> colors.textHint
                        else -> colors.textPrimary
                    },
                    fontSize = fontSize,
                    fontWeight = if (day.hasReading || day.isToday) FontWeight.Bold else FontWeight.Normal,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun dayBackground(
    day: WidgetDay,
    cover: Bitmap?,
    colors: WidgetColors,
): GlanceModifier {
    if (!day.hasReading) return GlanceModifier
    val description = LocalContext.current.getString(R.string.widget_day_read, day.dayOfMonth)
    val background = if (cover != null) {
        GlanceModifier.background(ImageProvider(cover))
    } else {
        GlanceModifier.background(
            imageProvider = ImageProvider(R.drawable.widget_cell),
            colorFilter = ColorFilter.tint(colors.primary),
        )
    }
    return background.semantics { contentDescription = description }
}
