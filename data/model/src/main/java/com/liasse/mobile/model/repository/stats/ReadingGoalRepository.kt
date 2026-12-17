package com.liasse.mobile.model.repository.stats

import com.liasse.mobile.database.stats.ReadingGoalDao
import com.liasse.mobile.model.stats.GoalMetric
import com.liasse.mobile.model.stats.GoalPeriod
import com.liasse.mobile.model.stats.GoalProgress
import com.liasse.mobile.model.stats.GoalProgressCalculator
import com.liasse.mobile.model.stats.ReadingGoal
import com.liasse.mobile.model.stats.isEditable
import com.liasse.mobile.model.stats.toDomain
import com.liasse.mobile.model.time.ITimeSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class ReadingGoalRepository @Inject constructor(
    private val goalDao: ReadingGoalDao,
    private val statsRepository: IReadingStatsRepository,
    private val time: ITimeSource,
) : IReadingGoalRepository {

    override fun observeGoal(period: GoalPeriod): Flow<ReadingGoal?> =
        goalDao.observeEffective(period.type.value, period.key)
            .distinctUntilChanged()
            .map { it?.toDomain(requested = period) }

    override fun observeProgress(period: GoalPeriod): Flow<GoalProgress> =
        combine(
            observeGoal(period),
            statsRepository.observeFinishedBooks(period),
        ) { goal, finished ->
            GoalProgressCalculator.progress(period, goal, finished)
        }

    override fun observeAllGoals(): Flow<List<ReadingGoal>> =
        goalDao.observeAll()
            .distinctUntilChanged()
            .map { rows -> rows.mapNotNull { it.toDomain() } }

    override suspend fun setGoal(period: GoalPeriod, target: Int) {
        require(target > 0) { "Goal target must be positive" }
        require(period.isEditable(time.today())) { "Past goals are read-only" }
        goalDao.setTarget(
            period = period.type.value,
            periodKey = period.key,
            metric = GoalMetric.BOOKS_FINISHED.value,
            target = target,
            now = time.nowMillis(),
        )
    }
}
