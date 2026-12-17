package com.liasse.mobile.model.repository.stats

import com.liasse.mobile.database.stats.AchievementDao
import com.liasse.mobile.model.stats.Achievement
import com.liasse.mobile.model.stats.toDomain
import com.liasse.mobile.model.stats.toEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class AchievementRepository @Inject constructor(
    private val achievementDao: AchievementDao,
) : IAchievementRepository {

    override fun observeAchievements(): Flow<List<Achievement>> =
        achievementDao.observeAll()
            .distinctUntilChanged()
            .map { rows -> rows.mapNotNull { it.toDomain() } }

    override suspend fun unlockIfAbsent(achievement: Achievement): Boolean =
        achievementDao.insert(achievement.toEntity()) != -1L
}
