package com.liasse.mobile.widget.stats

import com.liasse.mobile.model.stats.GoalProgress
import java.time.YearMonth

data class StatsWidgetState(
    val month: YearMonth,
    val readingDays: Int,
    val booksRead: Int,
    val monthlyGoal: WidgetGoal?,
    val yearlyGoal: WidgetGoal?,
)

data class WidgetGoal(
    val current: Int,
    val target: Int,
    val fraction: Float,
)

internal fun GoalProgress.toWidgetGoal(): WidgetGoal? {
    if (target <= 0) return null
    return WidgetGoal(current = current, target = target, fraction = fraction)
}
