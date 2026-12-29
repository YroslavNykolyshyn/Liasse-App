package com.liasse.mobile.widget

import com.liasse.mobile.model.repository.stats.IReadingGoalRepository
import com.liasse.mobile.model.repository.stats.IReadingStatsRepository
import com.liasse.mobile.model.stats.GoalMetric
import com.liasse.mobile.model.stats.GoalPeriod
import com.liasse.mobile.model.stats.GoalProgress
import com.liasse.mobile.model.stats.MonthReadingStats
import com.liasse.mobile.model.stats.ReadingDay
import com.liasse.mobile.model.stats.ReadingGoal
import com.liasse.mobile.model.time.ITimeSource
import com.liasse.mobile.widget.stats.StatsWidgetSource
import com.liasse.mobile.widget.stats.StatsWidgetState
import com.liasse.mobile.widget.stats.WidgetGoal
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
class StatsWidgetSourceTest {
    private var today = LocalDate.of(2026, 12, 31)
    private val time = mockk<ITimeSource> { every { today() } answers { today } }
    private val statsRepository = mockk<IReadingStatsRepository> {
        every { observeMonth(any()) } answers {
            val month = firstArg<YearMonth>()
            val days = if (month == DECEMBER) listOf(1, 2, 5) else emptyList()
            flowOf(MonthReadingStats(month, days.associate { month.atDay(it) to mockk<ReadingDay>() }))
        }
        every { observeTotalBooksRead() } returns flowOf(34)
    }
    private val goalRepository = mockk<IReadingGoalRepository> {
        every { observeProgress(any()) } answers {
            val period = firstArg<GoalPeriod>()
            val goal = ReadingGoal(period, GoalMetric.BOOKS_FINISHED, target = 4, createdAt = 0L)
            flowOf(GoalProgress(period, goal.takeIf { period is GoalPeriod.Month }, current = 2, completedAt = null))
        }
    }
    private val source = StatsWidgetSource(statsRepository, goalRepository, time)

    @Test
    fun `shows this month, all finished books and only goals that are set`() = runTest {
        val state = source.observe().first()

        assertEquals(DECEMBER, state.month)
        assertEquals(3, state.readingDays)
        assertEquals(34, state.booksRead)
        assertEquals(WidgetGoal(current = 2, target = 4, fraction = 0.5f), state.monthlyGoal)
        assertNull(state.yearlyGoal)
    }

    @Test
    fun `moves to the new month while the app keeps running`() = runTest {
        val states = mutableListOf<StatsWidgetState>()
        source.observe().onEach(states::add).launchIn(backgroundScope)
        runCurrent()

        today = LocalDate.of(2027, 1, 1)
        advanceTimeBy(StatsWidgetSource.MONTH_CHECK_INTERVAL + 1.minutes)

        assertEquals(listOf(DECEMBER, YearMonth.of(2027, 1)), states.map { it.month })
        assertEquals(0, states.last().readingDays)
    }

    private companion object {
        val DECEMBER: YearMonth = YearMonth.of(2026, 12)
    }
}
