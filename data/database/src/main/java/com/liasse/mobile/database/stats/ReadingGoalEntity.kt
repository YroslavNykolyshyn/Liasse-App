package com.liasse.mobile.database.stats

import androidx.room.Entity

@Entity(tableName = "reading_goal", primaryKeys = ["period", "periodKey"])
data class ReadingGoalEntity(
    val period: String,
    val periodKey: String,
    val metric: String,
    val target: Int,
    val createdAt: Long,
    val updatedAt: Long,
)
