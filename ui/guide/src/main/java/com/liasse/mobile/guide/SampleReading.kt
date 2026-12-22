package com.liasse.mobile.guide

import com.liasse.mobile.model.stats.BookReadingSummary
import com.liasse.mobile.model.stats.MonthReadingStats
import com.liasse.mobile.model.stats.ReadingDay
import com.liasse.mobile.model.stats.ReadingSessionRecord
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import kotlin.time.Duration.Companion.minutes

internal class SampleReading(
    private val today: LocalDate,
    private val zone: ZoneId,
    private val bookTitle: String,
    private val bookAuthor: String,
) {
    fun month(month: YearMonth): MonthReadingStats {
        val days = DAYS_AGO
            .map { today.minusDays(it) }
            .filter { YearMonth.from(it) == month }
            .associateWith(::readingDay)
        return MonthReadingStats(month = month, days = days)
    }

    private fun readingDay(date: LocalDate): ReadingDay {
        val startedAt = date.atTime(START_TIME).atZone(zone).toInstant().toEpochMilli()
        val session = ReadingSessionRecord(
            id = date.toString(),
            bookId = BOOK_ID,
            bookTitle = bookTitle,
            bookAuthor = bookAuthor,
            bookCoverPath = null,
            startedAt = startedAt,
            endedAt = startedAt + SESSION_MILLIS,
            startPage = 0,
            endPage = PAGES_READ,
        )
        val book = BookReadingSummary(
            bookId = BOOK_ID,
            title = bookTitle,
            author = bookAuthor,
            coverPath = null,
            durationMillis = SESSION_MILLIS,
            pagesRead = PAGES_READ,
            sessionCount = 1,
        )
        return ReadingDay(
            date = date,
            sessions = listOf(session),
            books = listOf(book),
            totalDurationMillis = SESSION_MILLIS,
            pagesRead = PAGES_READ,
        )
    }

    private companion object {
        val DAYS_AGO = listOf<Long>(0, 1, 2, 4, 5, 7, 8, 9, 12, 14, 15, 18, 20, 21, 23, 26, 27, 30, 33, 34, 37, 40)
        val START_TIME: LocalTime = LocalTime.of(20, 0)
        val SESSION_MILLIS = 35.minutes.inWholeMilliseconds
        const val PAGES_READ = 22L
        const val BOOK_ID = "sample"
    }
}
