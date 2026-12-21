package com.liasse.mobile.model.stats

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementEvaluatorTest {
    private val today = LocalDate.of(2026, 12, 17)

    @Test
    fun noGoals_unlockNothing() {
        val result = AchievementEvaluator.evaluate(
            emptyList(),
            listOf(finished("a", millis(2026, 10, 1))),
            today,
            TestZone,
        )

        assertTrue(result.isEmpty())
    }

    @Test
    fun monthlyGoalReached_unlocksWithDateOfTargetBook() {
        val goals = listOf(monthGoal(2026, 10, target = 2, createdAt = millis(2026, 10, 1)))
        val books = listOf(finished("a", millis(2026, 10, 5)), finished("b", millis(2026, 10, 9)))

        val result = AchievementEvaluator.evaluate(goals, books, today, TestZone)

        val october = result.single { it.periodKey == "2026-10" }
        assertEquals(AchievementType.MONTHLY_GOAL, october.type)
        assertEquals(millis(2026, 10, 9), october.unlockedAt)
        assertEquals("monthly_goal:2026-10", october.id)
    }

    @Test
    fun belowTarget_doesNotUnlock() {
        val goals = listOf(monthGoal(2026, 12, target = 3))
        val books = listOf(finished("a", millis(2026, 12, 2)), finished("b", millis(2026, 12, 3)))

        assertTrue(AchievementEvaluator.evaluate(goals, books, today, TestZone).isEmpty())
    }

    @Test
    fun goalCarriesForwardToLaterMonthsButNotEarlierOnes() {
        val goals = listOf(monthGoal(2026, 10, target = 1))
        val books = listOf(
            finished("sep", millis(2026, 9, 10)),
            finished("nov", millis(2026, 11, 10)),
        )

        val keys = AchievementEvaluator.evaluate(goals, books, today, TestZone).map { it.periodKey }

        assertEquals(listOf("2026-11"), keys)
    }

    @Test
    fun goalSetAfterReachingTarget_unlocksAtGoalCreation() {
        val createdAt = millis(2026, 12, 15)
        val goals = listOf(yearGoal(2026, target = 1, createdAt = createdAt))
        val books = listOf(finished("a", millis(2026, 3, 1)))

        val yearly = AchievementEvaluator.evaluate(goals, books, today, TestZone).single()

        assertEquals(AchievementType.YEARLY_GOAL, yearly.type)
        assertEquals(createdAt, yearly.unlockedAt)
    }

    @Test
    fun futurePeriods_areNotEvaluated() {
        val goals = listOf(monthGoal(2027, 1, target = 1))
        val books = listOf(finished("a", millis(2027, 1, 2)))

        assertTrue(AchievementEvaluator.evaluate(goals, books, today, TestZone).isEmpty())
    }

    @Test
    fun laterGoalOverridesEarlierOne() {
        val goals = listOf(monthGoal(2026, 10, target = 1), monthGoal(2026, 11, target = 3))
        val books = listOf(finished("a", millis(2026, 11, 2)), finished("b", millis(2026, 11, 3)))

        assertTrue(AchievementEvaluator.evaluate(goals, books, today, TestZone).isEmpty())
    }
}
