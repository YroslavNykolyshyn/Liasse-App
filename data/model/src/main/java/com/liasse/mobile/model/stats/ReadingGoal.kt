package com.liasse.mobile.model.stats

enum class GoalMetric(
    val value: String,
) {
    BOOKS_FINISHED("books_finished"),
    ;

    companion object {
        fun fromValue(value: String): GoalMetric = entries.firstOrNull { it.value == value } ?: BOOKS_FINISHED
    }
}

data class ReadingGoal(
    val period: GoalPeriod,
    val metric: GoalMetric,
    val target: Int,
    val createdAt: Long,
    val isInherited: Boolean = false,
)

data class GoalProgress(
    val period: GoalPeriod,
    val goal: ReadingGoal?,
    val current: Int,
    val completedAt: Long?,
) {
    val target: Int get() = goal?.target ?: 0
    val isCompleted: Boolean get() = goal != null && current >= goal.target
    val remaining: Int get() = (target - current).coerceAtLeast(0)
    val overTarget: Int get() = if (goal == null) 0 else (current - target).coerceAtLeast(0)
    val percent: Int get() = if (target > 0) current * 100 / target else 0
    val fraction: Float get() = if (target > 0) (current.toFloat() / target).coerceIn(0f, 1f) else 0f
}

data class FinishedBook(
    val id: String,
    val title: String,
    val finishedDate: Long,
    val totalPages: Long? = null,
)
