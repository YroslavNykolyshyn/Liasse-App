package com.liasse.mobile.widget

import com.liasse.mobile.model.repository.stats.IReadingStatsRepository
import com.liasse.mobile.model.stats.BookReadingSummary
import com.liasse.mobile.model.stats.MonthReadingStats
import com.liasse.mobile.model.stats.ReadingDay
import com.liasse.mobile.model.time.ITimeSource
import com.liasse.mobile.widget.stats.StatsWidgetSource
import com.liasse.mobile.widget.stats.StatsWidgetState
import com.liasse.mobile.widget.stats.toWidgetState
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
class StatsWidgetSourceTest {
    @Test
    fun `calendar starts on the first weekday and fills whole weeks`() {
        val state = stats().toWidgetState(DECEMBER.atDay(16), DayOfWeek.MONDAY)

        assertEquals(DayOfWeek.MONDAY, state.weekDays.first())
        assertNull(state.weeks.first()[0])
        assertEquals(1, state.weeks.first()[1]?.dayOfMonth)
        assertTrue(state.weeks.all { it.size == 7 })
        assertEquals(31, state.weeks.flatten().count { it != null })
    }

    @Test
    fun `a reading day shows the cover of the book read longest`() {
        val stats = stats(
            readingDay(2, summary("/short.jpg", minutes = 5), summary("/long.jpg", minutes = 40)),
            readingDay(3, summary(null, minutes = 10)),
        )

        val state = stats.toWidgetState(DECEMBER.atDay(16), DayOfWeek.MONDAY)
        val days = state.weeks.flatten().filterNotNull().associateBy { it.dayOfMonth }

        assertEquals("/long.jpg", days.getValue(2).coverPath)
        assertTrue(days.getValue(3).hasReading)
        assertNull(days.getValue(3).coverPath)
        assertFalse(days.getValue(4).hasReading)
        assertEquals(2, state.readingDays)
        assertEquals(setOf("/long.jpg"), state.coverPaths)
    }

    @Test
    fun `a low widget keeps the week of today`() {
        val state = stats().toWidgetState(DECEMBER.atDay(16), DayOfWeek.MONDAY)

        assertTrue(state.visibleWeeks(1).single().any { it?.isToday == true })
        assertTrue(state.visibleWeeks(2).last().any { it?.isToday == true })
        assertEquals(state.weeks, state.visibleWeeks(6))
    }

    @Test
    fun `moves to the new month while the app keeps running`() = runTest {
        var today = LocalDate.of(2026, 12, 31)
        val time = mockk<ITimeSource> { every { today() } answers { today } }
        val repository = mockk<IReadingStatsRepository> {
            every { observeMonth(any()) } answers { flowOf(MonthReadingStats(firstArg(), emptyMap())) }
        }
        val states = mutableListOf<StatsWidgetState>()
        StatsWidgetSource(repository, time).observe().onEach(states::add).launchIn(backgroundScope)
        runCurrent()

        today = LocalDate.of(2027, 1, 1)
        advanceTimeBy(StatsWidgetSource.DAY_CHECK_INTERVAL + 1.minutes)

        assertEquals(listOf(DECEMBER, YearMonth.of(2027, 1)), states.map { it.month })
    }

    private fun stats(vararg days: ReadingDay) = MonthReadingStats(DECEMBER, days.associateBy { it.date })

    private fun readingDay(
        dayOfMonth: Int,
        vararg books: BookReadingSummary,
    ) = ReadingDay(
        date = DECEMBER.atDay(dayOfMonth),
        sessions = emptyList(),
        books = books.toList(),
        totalDurationMillis = books.sumOf { it.durationMillis },
        pagesRead = 0,
    )

    private fun summary(
        coverPath: String?,
        minutes: Long,
    ) = BookReadingSummary(
        bookId = coverPath.orEmpty(),
        title = "Dune",
        author = "Frank Herbert",
        coverPath = coverPath,
        durationMillis = minutes * 60_000,
        pagesRead = 0,
        sessionCount = 1,
    )

    private companion object {
        val DECEMBER: YearMonth = YearMonth.of(2026, 12)
    }
}
