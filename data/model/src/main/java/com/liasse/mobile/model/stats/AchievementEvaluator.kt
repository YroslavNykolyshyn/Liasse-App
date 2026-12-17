package com.liasse.mobile.model.stats

import java.time.LocalDate
import java.time.ZoneId

object AchievementEvaluator {

    fun evaluate(
        goals: List<ReadingGoal>,
        finishedBooks: List<FinishedBook>,
        today: LocalDate,
        zone: ZoneId,
    ): List<Achievement> = GoalPeriodType.entries.flatMap { type ->
        evaluateType(
            type = type,
            goals = goals.filter { it.period.type == type }.sortedBy { it.period.key },
            finishedBooks = finishedBooks,
            current = GoalPeriod.containing(today, type),
            zone = zone,
        )
    }

    private fun evaluateType(
        type: GoalPeriodType,
        goals: List<ReadingGoal>,
        finishedBooks: List<FinishedBook>,
        current: GoalPeriod,
        zone: ZoneId,
    ): List<Achievement> {
        if (goals.isEmpty()) return emptyList()

        val unlocked = mutableListOf<Achievement>()
        var period = goals.first().period
        while (period.key <= current.key) {
            val goal = goals.last { it.period.key <= period.key }
            val range = period.range(zone)
            val progress = GoalProgressCalculator.progress(
                period = period,
                goal = goal,
                finishedInPeriod = finishedBooks.filter { it.finishedDate in range },
            )
            val completedAt = progress.completedAt
            if (progress.isCompleted && completedAt != null) {
                unlocked += Achievement(
                    type = AchievementType.forPeriod(type),
                    periodKey = period.key,
                    metric = goal.metric,
                    target = goal.target,
                    unlockedAt = maxOf(completedAt, goal.createdAt),
                )
            }
            period = period.next()
        }
        return unlocked
    }
}
