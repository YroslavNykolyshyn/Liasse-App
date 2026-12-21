package com.liasse.mobile.model.repository.stats

import com.liasse.mobile.model.stats.GoalPeriod
import com.liasse.mobile.model.stats.GoalProgress
import com.liasse.mobile.model.stats.ReadingGoal
import kotlinx.coroutines.flow.Flow

interface IReadingGoalRepository {
    fun observeGoal(period: GoalPeriod): Flow<ReadingGoal?>

    fun observeProgress(period: GoalPeriod): Flow<GoalProgress>

    fun observeAllGoals(): Flow<List<ReadingGoal>>

    suspend fun setGoal(
        period: GoalPeriod,
        target: Int,
    )
}
