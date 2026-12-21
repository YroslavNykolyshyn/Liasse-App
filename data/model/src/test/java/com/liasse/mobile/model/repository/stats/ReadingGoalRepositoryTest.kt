package com.liasse.mobile.model.repository.stats

import com.liasse.mobile.database.stats.ReadingGoalDao
import com.liasse.mobile.database.stats.ReadingGoalEntity
import com.liasse.mobile.model.stats.FakeTimeSource
import com.liasse.mobile.model.stats.GoalPeriod
import com.liasse.mobile.model.stats.finished
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

class ReadingGoalRepositoryTest {
    private val goalDao = mockk<ReadingGoalDao>()
    private val statsRepository = mockk<IReadingStatsRepository>()
    private val time = FakeTimeSource()
    private val repository = ReadingGoalRepository(goalDao, statsRepository, time)

    private val october = GoalPeriod.Month(YearMonth.of(2026, 10))

    @Test
    fun observeGoal_marksCarriedForwardGoalAsInherited() = runTest {
        every { goalDao.observeEffective("month", "2026-10") } returns flowOf(entity("2026-08", target = 3))

        val goal = repository.observeGoal(october).first()!!

        assertEquals(october, goal.period)
        assertEquals(3, goal.target)
        assertTrue(goal.isInherited)
    }

    @Test
    fun observeGoal_ownRowIsNotInherited() = runTest {
        every { goalDao.observeEffective("month", "2026-10") } returns flowOf(entity("2026-10", target = 3))

        assertFalse(repository.observeGoal(october).first()!!.isInherited)
    }

    @Test
    fun observeProgress_combinesGoalAndFinishedBooks() = runTest {
        every { goalDao.observeEffective("month", "2026-10") } returns flowOf(entity("2026-10", target = 2))
        every { statsRepository.observeFinishedBooks(october) } returns flowOf(listOf(finished("a", 1)))

        val progress = repository.observeProgress(october).first()

        assertEquals(1, progress.current)
        assertEquals(50, progress.percent)
    }

    @Test
    fun setGoal_storesTargetForCurrentPeriod() = runTest {
        coEvery { goalDao.setTarget(any(), any(), any(), any(), any()) } just runs

        repository.setGoal(october, target = 5)

        coVerify { goalDao.setTarget("month", "2026-10", "books_finished", 5, time.now) }
    }

    @Test(expected = IllegalArgumentException::class)
    fun setGoal_rejectsPastPeriod() = runTest {
        repository.setGoal(GoalPeriod.Month(YearMonth.of(2026, 9)), target = 5)
    }

    @Test(expected = IllegalArgumentException::class)
    fun setGoal_rejectsNonPositiveTarget() = runTest {
        repository.setGoal(october, target = 0)
    }

    private fun entity(
        key: String,
        target: Int,
    ) = ReadingGoalEntity(
        period = "month",
        periodKey = key,
        metric = "books_finished",
        target = target,
        createdAt = 1,
        updatedAt = 1,
    )
}
