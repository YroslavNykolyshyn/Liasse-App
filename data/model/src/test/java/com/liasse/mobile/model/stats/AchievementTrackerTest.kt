package com.liasse.mobile.model.stats

import com.liasse.mobile.model.repository.stats.IAchievementRepository
import com.liasse.mobile.model.repository.stats.IReadingGoalRepository
import com.liasse.mobile.model.repository.stats.IReadingStatsRepository
import com.liasse.mobile.sharedapp.logger.ILogger
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AchievementTrackerTest {
    private val goals = MutableStateFlow<List<ReadingGoal>>(emptyList())
    private val finishedBooks = MutableStateFlow<List<FinishedBook>>(emptyList())
    private val achievements = FakeAchievementRepository()

    private val goalRepository = mockk<IReadingGoalRepository> {
        every { observeAllGoals() } returns goals
    }
    private val statsRepository = mockk<IReadingStatsRepository> {
        every { observeAllFinishedBooks() } returns finishedBooks
    }

    private fun tracker(scope: TestScope) = AchievementTracker(
        goalRepository = goalRepository,
        statsRepository = statsRepository,
        achievementRepository = achievements,
        time = FakeTimeSource(),
        logger = mockk<ILogger>(relaxed = true),
        appScope = scope,
    )

    @Test
    fun unlocksWhenFinishingTheBookThatReachesTheGoal() = runTest(UnconfinedTestDispatcher()) {
        val tracker = tracker(this)
        val job = tracker.start(backgroundScope)
        goals.value = listOf(monthGoal(2026, 10, target = 2))

        finishedBooks.value = listOf(finished("a", millis(2026, 10, 3)))
        assertEquals(0, achievements.stored.size)

        finishedBooks.value = finishedBooks.value + finished("b", millis(2026, 10, 18))
        assertEquals(listOf("monthly_goal:2026-10"), achievements.stored.keys.toList())

        job?.cancel()
    }

    @Test
    fun reEvaluation_doesNotDuplicateOrRevokeAchievements() = runTest(UnconfinedTestDispatcher()) {
        tracker(this).start(backgroundScope)
        goals.value = listOf(monthGoal(2026, 10, target = 1))
        finishedBooks.value = listOf(finished("a", millis(2026, 10, 3)))
        finishedBooks.value = finishedBooks.value + finished("b", millis(2026, 10, 4))

        assertEquals(1, achievements.stored.size)
        assertEquals(2, achievements.insertAttempts)

        finishedBooks.value = emptyList()
        assertEquals(1, achievements.stored.size)
    }

    @Test
    fun startTwice_launchesOnce() = runTest(UnconfinedTestDispatcher()) {
        val tracker = tracker(this)
        tracker.start(backgroundScope)

        assertNull(tracker.start(backgroundScope))
    }

    private class FakeAchievementRepository : IAchievementRepository {
        val stored = linkedMapOf<String, Achievement>()
        var insertAttempts = 0

        override fun observeAchievements(): Flow<List<Achievement>> = MutableStateFlow(stored.values.toList())

        override suspend fun unlockIfAbsent(achievement: Achievement): Boolean {
            insertAttempts++
            if (achievement.id in stored) return false
            stored[achievement.id] = achievement
            return true
        }
    }
}
