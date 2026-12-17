package com.liasse.mobile.database.stats

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "achievement")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val type: String,
    val periodKey: String,
    val metric: String,
    val target: Int,
    val unlockedAt: Long,
)
