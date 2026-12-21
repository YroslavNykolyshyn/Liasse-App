package com.liasse.mobile.model.repository.stats

import com.liasse.mobile.model.stats.Achievement
import kotlinx.coroutines.flow.Flow

interface IAchievementRepository {
    fun observeAchievements(): Flow<List<Achievement>>

    suspend fun unlockIfAbsent(achievement: Achievement): Boolean
}
