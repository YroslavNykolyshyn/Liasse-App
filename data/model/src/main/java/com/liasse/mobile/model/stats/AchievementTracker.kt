package com.liasse.mobile.model.stats

import com.liasse.mobile.model.di.ApplicationScope
import com.liasse.mobile.model.repository.stats.IAchievementRepository
import com.liasse.mobile.model.repository.stats.IReadingGoalRepository
import com.liasse.mobile.model.repository.stats.IReadingStatsRepository
import com.liasse.mobile.model.time.ITimeSource
import com.liasse.mobile.sharedapp.logger.ILogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AchievementTracker @Inject constructor(
    private val goalRepository: IReadingGoalRepository,
    private val statsRepository: IReadingStatsRepository,
    private val achievementRepository: IAchievementRepository,
    private val time: ITimeSource,
    private val logger: ILogger,
    @ApplicationScope private val appScope: CoroutineScope,
) {
    private val started = AtomicBoolean(false)

    fun start(scope: CoroutineScope = appScope): Job? {
        if (!started.compareAndSet(false, true)) return null

        return combine(
            goalRepository.observeAllGoals(),
            statsRepository.observeAllFinishedBooks(),
        ) { goals, finished ->
            AchievementEvaluator.evaluate(goals, finished, time.today(), time.zone())
        }
            .onEach { eligible -> unlock(eligible) }
            .catch { logger.e(TAG, "Achievement evaluation failed", it) }
            .launchIn(scope)
    }

    private suspend fun unlock(eligible: List<Achievement>) {
        eligible.forEach { achievement ->
            if (achievementRepository.unlockIfAbsent(achievement)) {
                logger.i(TAG, "Unlocked achievement ${achievement.id}")
            }
        }
    }

    private companion object {
        const val TAG = "AchievementTracker"
    }
}
