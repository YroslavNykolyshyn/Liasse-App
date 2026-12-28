package com.liasse.mobile.model.stats

import com.liasse.mobile.database.FinishedBookRow
import com.liasse.mobile.database.session.SessionHistoryRow
import com.liasse.mobile.database.stats.AchievementEntity
import com.liasse.mobile.database.stats.ReadingGoalEntity

fun SessionHistoryRow.toDomain(coverFile: (String) -> String) = ReadingSessionRecord(
    id = id,
    bookId = bookId,
    bookTitle = bookTitle,
    bookAuthor = bookAuthor,
    bookCoverPath = bookCoverPath?.let(coverFile),
    startedAt = startedAt,
    endedAt = endedAt,
    startPage = startPage,
    endPage = endPage,
)

fun FinishedBookRow.toDomain() = FinishedBook(
    id = id,
    title = title,
    finishedDate = finishedDate,
    totalPages = totalPages,
)

fun ReadingGoalEntity.toDomain(requested: GoalPeriod? = null): ReadingGoal? {
    val type = GoalPeriodType.fromValue(period) ?: return null
    val own = GoalPeriod.fromKey(type, periodKey) ?: return null
    return ReadingGoal(
        period = requested ?: own,
        metric = GoalMetric.fromValue(metric),
        target = target,
        createdAt = createdAt,
        isInherited = requested != null && requested.key != own.key,
    )
}

fun AchievementEntity.toDomain(): Achievement? {
    val achievementType = AchievementType.fromValue(type) ?: return null
    return Achievement(
        type = achievementType,
        periodKey = periodKey,
        metric = GoalMetric.fromValue(metric),
        target = target,
        unlockedAt = unlockedAt,
    )
}

fun Achievement.toEntity() = AchievementEntity(
    id = id,
    type = type.value,
    periodKey = periodKey,
    metric = metric.value,
    target = target,
    unlockedAt = unlockedAt,
)
