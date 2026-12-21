package com.liasse.mobile.database.stats

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ReadingGoalDao {
    @Query(
        """
        SELECT * FROM reading_goal
        WHERE period = :period AND periodKey <= :periodKey
        ORDER BY periodKey DESC
        LIMIT 1
        """,
    )
    fun observeEffective(
        period: String,
        periodKey: String,
    ): Flow<ReadingGoalEntity?>

    @Query("SELECT * FROM reading_goal ORDER BY period, periodKey")
    fun observeAll(): Flow<List<ReadingGoalEntity>>

    @Query("SELECT * FROM reading_goal WHERE period = :period AND periodKey = :periodKey")
    suspend fun get(
        period: String,
        periodKey: String,
    ): ReadingGoalEntity?

    @Upsert
    suspend fun upsert(goal: ReadingGoalEntity)

    @Transaction
    suspend fun setTarget(
        period: String,
        periodKey: String,
        metric: String,
        target: Int,
        now: Long,
    ) {
        val existing = get(period, periodKey)
        upsert(
            ReadingGoalEntity(
                period = period,
                periodKey = periodKey,
                metric = metric,
                target = target,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
            ),
        )
    }
}
