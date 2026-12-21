package com.liasse.mobile.model.stats

import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

object ReadingDayAggregator {

    fun aggregate(
        month: YearMonth,
        sessions: List<ReadingSessionRecord>,
        zone: ZoneId,
        nowMillis: Long,
    ): MonthReadingStats {
        val days = sessions
            .groupBy { Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate() }
            .filterKeys { YearMonth.from(it) == month }
            .mapValues { (date, daySessions) ->
                val ordered = daySessions.sortedBy { it.startedAt }
                ReadingDay(
                    date = date,
                    sessions = ordered,
                    books = summarizeBooks(ordered, nowMillis),
                    totalDurationMillis = ordered.sumOf { it.durationMillis(nowMillis) },
                    pagesRead = ordered.sumOf { it.pagesRead },
                )
            }
        return MonthReadingStats(month = month, days = days)
    }

    private fun summarizeBooks(sessions: List<ReadingSessionRecord>, nowMillis: Long): List<BookReadingSummary> =
        sessions
            .groupBy { it.bookId }
            .map { (bookId, bookSessions) ->
                val first = bookSessions.first()
                BookReadingSummary(
                    bookId = bookId,
                    title = first.bookTitle,
                    author = first.bookAuthor,
                    coverPath = first.bookCoverPath,
                    durationMillis = bookSessions.sumOf { it.durationMillis(nowMillis) },
                    pagesRead = bookSessions.sumOf { it.pagesRead },
                    sessionCount = bookSessions.size,
                )
            }
}
