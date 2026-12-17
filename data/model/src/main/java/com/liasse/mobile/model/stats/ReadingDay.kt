package com.liasse.mobile.model.stats

import java.time.LocalDate
import java.time.YearMonth

data class ReadingSessionRecord(
    val id: String,
    val bookId: String,
    val bookTitle: String,
    val bookAuthor: String,
    val bookCoverPath: String?,
    val startedAt: Long,
    val endedAt: Long?,
    val startPage: Long,
    val endPage: Long,
) {
    val isActive: Boolean get() = endedAt == null
    val pagesRead: Long get() = (endPage - startPage).coerceAtLeast(0L)

    fun durationMillis(nowMillis: Long): Long = ((endedAt ?: nowMillis) - startedAt).coerceAtLeast(0L)
}

data class BookReadingSummary(
    val bookId: String,
    val title: String,
    val author: String,
    val coverPath: String?,
    val durationMillis: Long,
    val pagesRead: Long,
    val sessionCount: Int,
)

data class ReadingDay(
    val date: LocalDate,
    val sessions: List<ReadingSessionRecord>,
    val books: List<BookReadingSummary>,
    val totalDurationMillis: Long,
    val pagesRead: Long,
)

data class MonthReadingStats(
    val month: YearMonth,
    val days: Map<LocalDate, ReadingDay>,
) {
    val readingDayCount: Int get() = days.size
}
