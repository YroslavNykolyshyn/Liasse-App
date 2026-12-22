package com.liasse.mobile.guide

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

class SampleReadingTest {
    private val firstOfMonth = LocalDate.of(2026, 3, 1)
    private val sample = SampleReading(firstOfMonth, ZoneOffset.UTC, bookTitle = "Title", bookAuthor = "Author")

    @Test
    fun currentMonth_onItsFirstDay_stillHasReading() {
        assertEquals(setOf(firstOfMonth), sample.month(YearMonth.of(2026, 3)).days.keys)
    }

    @Test
    fun previousMonth_containsOnlyItsOwnDays() {
        val previous = YearMonth.of(2026, 2)

        val days = sample.month(previous).days

        assertTrue(days.isNotEmpty())
        assertTrue(days.keys.all { YearMonth.from(it) == previous })
    }
}
