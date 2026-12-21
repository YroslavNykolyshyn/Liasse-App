package com.liasse.mobile.model.stats

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingDayAggregatorTest {
    private val october = YearMonth.of(2026, 10)
    private val minute = 60_000L

    @Test
    fun emptyMonth_hasNoReadingDays() {
        val stats = ReadingDayAggregator.aggregate(october, emptyList(), TestZone, nowMillis = 0)

        assertTrue(stats.days.isEmpty())
        assertEquals(0, stats.readingDayCount)
    }

    @Test
    fun sessionsOnSameDay_areSummedAndGroupedByBook() {
        val start = millis(2026, 10, 19, 8)
        val sessions = listOf(
            record("s2", start + 120 * minute, start + 150 * minute, 30, 45, bookId = "b2", title = "Emma"),
            record("s1", start, start + 30 * minute, 0, 20),
            record("s3", start + 200 * minute, start + 210 * minute, 20, 30),
        )

        val day = ReadingDayAggregator.aggregate(
            october,
            sessions,
            TestZone,
            0,
        ).days.getValue(LocalDate.of(2026, 10, 19))

        assertEquals(listOf("s1", "s2", "s3"), day.sessions.map { it.id })
        assertEquals(70 * minute, day.totalDurationMillis)
        assertEquals(45L, day.pagesRead)
        val dune = day.books.first { it.bookId == "b1" }
        assertEquals(2, dune.sessionCount)
        assertEquals(30L, dune.pagesRead)
        assertEquals(40 * minute, dune.durationMillis)
        assertEquals(2, day.books.size)
    }

    @Test
    fun activeSession_usesNowForDuration() {
        val start = millis(2026, 10, 19, 20)
        val sessions = listOf(record("live", start, endedAt = null, startPage = 10, endPage = 25))

        val day = ReadingDayAggregator.aggregate(october, sessions, TestZone, nowMillis = start + 15 * minute)
            .days.getValue(LocalDate.of(2026, 10, 19))

        assertEquals(15 * minute, day.totalDurationMillis)
        assertEquals(15L, day.pagesRead)
    }

    @Test
    fun sessionCrossingMidnight_countsOnStartDay() {
        val start = millis(2026, 10, 19, 23, 30)
        val sessions = listOf(record("late", start, start + 60 * minute, 0, 10))

        val days = ReadingDayAggregator.aggregate(october, sessions, TestZone, 0).days

        assertEquals(setOf(LocalDate.of(2026, 10, 19)), days.keys)
        assertEquals(60 * minute, days.getValue(LocalDate.of(2026, 10, 19)).totalDurationMillis)
    }

    @Test
    fun pageDecrease_isNotNegative() {
        val start = millis(2026, 10, 5)
        val sessions = listOf(record("back", start, start + minute, startPage = 50, endPage = 40))

        assertEquals(0L, ReadingDayAggregator.aggregate(october, sessions, TestZone, 0).days.values.single().pagesRead)
    }

    @Test
    fun dayIsResolvedInGivenZone() {
        val sessions = listOf(record("edge", millis(2026, 11, 1, 0, 30), millis(2026, 11, 1, 1)))

        assertTrue(ReadingDayAggregator.aggregate(october, sessions, TestZone, 0).days.isEmpty())
        assertEquals(
            setOf(LocalDate.of(2026, 11, 1)),
            ReadingDayAggregator.aggregate(YearMonth.of(2026, 11), sessions, TestZone, 0).days.keys,
        )
    }
}
