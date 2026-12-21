package com.liasse.mobile.model.stats

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalProgressCalculatorTest {
    private val period = GoalPeriod.Month(YearMonth.of(2026, 10))

    @Test
    fun noGoal_reportsCountWithoutCompletion() {
        val progress = GoalProgressCalculator.progress(period, null, listOf(finished("a", 1)))

        assertEquals(1, progress.current)
        assertFalse(progress.isCompleted)
        assertEquals(0, progress.percent)
        assertNull(progress.completedAt)
    }

    @Test
    fun partialProgress_reportsPercentAndRemaining() {
        val progress = GoalProgressCalculator.progress(
            period,
            monthGoal(2026, 10, target = 4),
            listOf(finished("a", 1)),
        )

        assertEquals(25, progress.percent)
        assertEquals(3, progress.remaining)
        assertEquals(0.25f, progress.fraction)
        assertFalse(progress.isCompleted)
    }

    @Test
    fun reachingTarget_completesAtDateOfTheBookThatHitIt() {
        val progress = GoalProgressCalculator.progress(
            period,
            monthGoal(2026, 10, target = 2),
            listOf(finished("c", 300), finished("a", 100), finished("b", 200)),
        )

        assertTrue(progress.isCompleted)
        assertEquals(200L, progress.completedAt)
        assertEquals(150, progress.percent)
        assertEquals(1, progress.overTarget)
        assertEquals(1f, progress.fraction)
        assertEquals(0, progress.remaining)
    }

    @Test
    fun periodKeysAndRangesFollowLocalBoundaries() {
        assertEquals("2026-01", GoalPeriod.Month(YearMonth.of(2026, 1)).key)
        assertEquals("2026", GoalPeriod.Year(2026).key)

        val year = GoalPeriod.Year(2026).range(TestZone)
        assertTrue(millis(2026, 1, 1, 0, 0) in year)
        assertFalse(millis(2025, 12, 31, 23, 59) in year)
        assertFalse(millis(2027, 1, 1, 0, 0) in year)
    }

    @Test
    fun onlyCurrentAndFuturePeriodsAreEditable() {
        val today = LocalDate.of(2026, 10, 19)

        assertTrue(GoalPeriod.Month(YearMonth.of(2026, 10)).isEditable(today))
        assertTrue(GoalPeriod.Month(YearMonth.of(2026, 11)).isEditable(today))
        assertFalse(GoalPeriod.Month(YearMonth.of(2026, 9)).isEditable(today))
        assertTrue(GoalPeriod.Year(2026).isEditable(today))
        assertFalse(GoalPeriod.Year(2025).isEditable(today))
    }
}
