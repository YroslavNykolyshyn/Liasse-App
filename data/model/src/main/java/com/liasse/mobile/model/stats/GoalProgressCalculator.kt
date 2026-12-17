package com.liasse.mobile.model.stats

object GoalProgressCalculator {

    fun progress(
        period: GoalPeriod,
        goal: ReadingGoal?,
        finishedInPeriod: List<FinishedBook>,
    ): GoalProgress {
        val ordered = finishedInPeriod.sortedBy { it.finishedDate }
        val completedAt = goal
            ?.takeIf { it.target > 0 }
            ?.let { ordered.getOrNull(it.target - 1)?.finishedDate }
        return GoalProgress(
            period = period,
            goal = goal,
            current = ordered.size,
            completedAt = completedAt,
        )
    }
}
