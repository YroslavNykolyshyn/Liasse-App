package com.liasse.mobile.stats

import com.liasse.mobile.model.stats.Achievement
import com.liasse.mobile.model.stats.AchievementType
import com.liasse.mobile.model.stats.GoalMetric
import com.liasse.mobile.model.stats.GoalPeriod
import com.liasse.mobile.model.stats.GoalProgress
import com.liasse.mobile.model.stats.MonthReadingStats
import com.liasse.mobile.model.stats.ReadingDay
import com.liasse.mobile.model.stats.ReadingGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

class StatsUiMapperTest {
    private val october = YearMonth.of(2026, 10)
    private val today = LocalDate.of(2026, 10, 19)
    private val readDay = LocalDate.of(2026, 10, 5)
    private val stats = MonthReadingStats(
        month = october,
        days = mapOf(readDay to ReadingDay(readDay, emptyList(), emptyList(), 0, 0)),
    )

    @Test
    fun calendar_leadingBlanksFollowFirstDayOfWeek() {
        val mondayStart = StatsUiMapper.calendar(stats, null, today, DayOfWeek.MONDAY)
        val sundayStart = StatsUiMapper.calendar(stats, null, today, DayOfWeek.SUNDAY)

        assertEquals(3, mondayStart.cells.count { it is CalendarCellUi.Blank })
        assertEquals(4, sundayStart.cells.count { it is CalendarCellUi.Blank })
        assertEquals(DayOfWeek.SUNDAY, sundayStart.weekDays.first())
        assertEquals(31, mondayStart.cells.count { it is CalendarCellUi.Day })
    }

    @Test
    fun calendar_flagsReadingTodaySelectionAndFuture() {
        val calendar = StatsUiMapper.calendar(
            stats,
            selectedDate = readDay,
            today = today,
            firstDayOfWeek = DayOfWeek.MONDAY,
        )
        val days = calendar.cells.filterIsInstance<CalendarCellUi.Day>().associateBy { it.date.dayOfMonth }

        assertTrue(days.getValue(5).hasReading)
        assertTrue(days.getValue(5).isSelected)
        assertTrue(days.getValue(19).isToday)
        assertFalse(days.getValue(19).isFuture)
        assertTrue(days.getValue(20).isFuture)
        assertFalse(days.getValue(6).hasReading)
        assertFalse(calendar.canGoNext)
        assertTrue(
            StatsUiMapper.calendar(stats.copy(month = october.minusMonths(1)), null, today, DayOfWeek.MONDAY).canGoNext,
        )
    }

    @Test
    fun dayDetails_withoutReadingIsEmpty() {
        val details = StatsUiMapper.dayDetails(LocalDate.of(2026, 10, 6), null, ZoneOffset.UTC, 0)

        assertTrue(details.isEmpty)
        assertEquals(0L, details.totalMinutes)
    }

    @Test
    fun achievements_showLockedCurrentAndUnlockedEarlier() {
        val monthly = progress(GoalPeriod.Month(october), target = 2)
        val yearly = progress(GoalPeriod.Year(2026), target = null)
        val september = Achievement(AchievementType.MONTHLY_GOAL, "2026-09", GoalMetric.BOOKS_FINISHED, 2, 1_000)

        val result = StatsUiMapper.achievements(listOf(september), october, monthly, yearly, ZoneOffset.UTC)

        val current = result.current.single()
        assertEquals(AchievementType.MONTHLY_GOAL, current.type)
        assertFalse(current.isUnlocked)
        assertEquals(2, current.target)
        assertEquals("2026-09", result.earlier.single().periodKey)
        assertTrue(result.earlier.single().isUnlocked)
    }

    @Test
    fun achievements_unlockedCurrentPeriodIsNotRepeatedInEarlier() {
        val monthly = progress(GoalPeriod.Month(october), target = 1)
        val unlocked = Achievement(AchievementType.MONTHLY_GOAL, "2026-10", GoalMetric.BOOKS_FINISHED, 1, 1_000)

        val result = StatsUiMapper.achievements(
            listOf(unlocked),
            october,
            monthly,
            progress(GoalPeriod.Year(2026), null),
            ZoneOffset.UTC,
        )

        assertTrue(result.current.single().isUnlocked)
        assertTrue(result.earlier.isEmpty())
    }

    @Test
    fun goal_pastPeriodIsReadOnly() {
        val past = StatsUiMapper.goal(
            progress(GoalPeriod.Month(october.minusMonths(1)), 2),
            october.minusMonths(1),
            today,
        )
        val current = StatsUiMapper.goal(progress(GoalPeriod.Month(october), null), october, today)

        assertFalse(past.isEditable)
        assertTrue(current.isEditable)
        assertFalse(current.hasGoal)
        assertNull(StatsUiMapper.dayDetails(today, null, ZoneOffset.UTC, 0).sessions.firstOrNull())
    }

    private fun progress(
        period: GoalPeriod,
        target: Int?,
    ) = GoalProgress(
        period = period,
        goal = target?.let { ReadingGoal(period, GoalMetric.BOOKS_FINISHED, it, createdAt = 0) },
        current = 0,
        completedAt = null,
    )
}
