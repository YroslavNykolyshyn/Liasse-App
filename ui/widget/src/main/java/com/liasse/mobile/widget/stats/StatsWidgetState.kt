package com.liasse.mobile.widget.stats

import com.liasse.mobile.model.stats.MonthReadingStats
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

internal const val DAYS_IN_WEEK = 7

data class StatsWidgetState(
    val month: YearMonth,
    val readingDays: Int,
    val weekDays: List<DayOfWeek>,
    val weeks: List<List<WidgetDay?>>,
) {
    val coverPaths: Set<String>
        get() = weeks.flatten().mapNotNullTo(mutableSetOf()) { it?.coverPath }

    fun visibleWeeks(count: Int): List<List<WidgetDay?>> {
        if (count >= weeks.size) return weeks
        val current = weeks.indexOfFirst { week -> week.any { it?.isToday == true } }.coerceAtLeast(0)
        val first = (current - count + 1).coerceAtLeast(0)
        return weeks.subList(first, first + count)
    }
}

data class WidgetDay(
    val dayOfMonth: Int,
    val hasReading: Boolean,
    val coverPath: String?,
    val isToday: Boolean,
    val isFuture: Boolean,
)

internal fun MonthReadingStats.toWidgetState(
    today: LocalDate,
    firstDayOfWeek: DayOfWeek,
): StatsWidgetState {
    val leading = Math.floorMod(month.atDay(1).dayOfWeek.value - firstDayOfWeek.value, DAYS_IN_WEEK)
    val cells = List<WidgetDay?>(leading) { null } + (1..month.lengthOfMonth()).map { dayOfMonth ->
        val date = month.atDay(dayOfMonth)
        val day = days[date]
        WidgetDay(
            dayOfMonth = dayOfMonth,
            hasReading = day != null,
            coverPath = day?.books?.filter { it.coverPath != null }?.maxByOrNull { it.durationMillis }?.coverPath,
            isToday = date == today,
            isFuture = date.isAfter(today),
        )
    }
    return StatsWidgetState(
        month = month,
        readingDays = readingDayCount,
        weekDays = List(DAYS_IN_WEEK) { firstDayOfWeek.plus(it.toLong()) },
        weeks = cells.chunked(DAYS_IN_WEEK) { week -> List(DAYS_IN_WEEK) { week.getOrNull(it) } },
    )
}
