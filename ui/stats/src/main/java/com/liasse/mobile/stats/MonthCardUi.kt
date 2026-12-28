package com.liasse.mobile.stats

import androidx.compose.runtime.Immutable
import java.time.DayOfWeek
import java.time.YearMonth

@Immutable
data class MonthCardUi(
    val month: YearMonth,
    val readingDays: Int,
    val pagesRead: Long,
    val booksFinished: Int,
    val spines: List<BookSpineUi>,
    val weekDays: List<DayOfWeek>,
    val cells: List<CalendarCellUi>,
    val areTitlesHidden: Boolean = false,
) {
    val style: MonthCardStyle
        get() = if (booksFinished > 0) MonthCardStyle.SHELF else MonthCardStyle.CALENDAR
    val booksNotShown: Int get() = booksFinished - spines.size
}

enum class MonthCardStyle {
    SHELF,
    CALENDAR,
}

@Immutable
data class BookSpineUi(
    val bookId: String,
    val title: String,
    val width: Int,
)
