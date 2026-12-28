package com.liasse.mobile.stats

import com.liasse.mobile.model.stats.FinishedBook
import com.liasse.mobile.model.stats.MonthReadingStats
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.roundToInt

object MonthCardMapper {
    fun map(
        stats: MonthReadingStats,
        finishedBooks: List<FinishedBook>,
        today: LocalDate,
        firstDayOfWeek: DayOfWeek,
    ): MonthCardUi {
        val calendar = StatsUiMapper.calendar(stats, selectedDate = null, today, firstDayOfWeek)
        val shownBooks = finishedBooks.take(MAX_SPINES)
        return MonthCardUi(
            month = stats.month,
            readingDays = stats.readingDayCount,
            pagesRead = stats.days.values.sumOf { it.pagesRead },
            booksFinished = finishedBooks.size,
            spines = shownBooks.map { book ->
                BookSpineUi(
                    bookId = book.id,
                    title = book.title,
                    width = spineWidth(book.totalPages, shownBooks.size),
                )
            },
            weekDays = calendar.weekDays,
            cells = calendar.cells,
        )
    }

    private fun spineWidth(
        pages: Long?,
        shownBooks: Int,
    ): Int {
        val freeWidth = SHELF_WIDTH - SPINE_GAP * (shownBooks - 1)
        val maxWidth = (freeWidth / shownBooks).coerceAtMost(MAX_SPINE_WIDTH)
        if (pages == null || pages <= 0) return UNKNOWN_SPINE_WIDTH.coerceAtMost(maxWidth)
        val thickness = ((pages - THIN_BOOK_PAGES).toFloat() / (THICK_BOOK_PAGES - THIN_BOOK_PAGES)).coerceIn(0f, 1f)
        return (MIN_SPINE_WIDTH + (maxWidth - MIN_SPINE_WIDTH) * thickness).roundToInt()
    }

    const val SHELF_WIDTH = 444
    const val SPINE_GAP = 6
    const val MAX_SPINES = 7
    private const val MIN_SPINE_WIDTH = 44
    private const val MAX_SPINE_WIDTH = 136
    private const val UNKNOWN_SPINE_WIDTH = 64
    private const val THIN_BOOK_PAGES = 80
    private const val THICK_BOOK_PAGES = 600
}
