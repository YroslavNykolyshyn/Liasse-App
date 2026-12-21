package com.liasse.mobile.model.stats

enum class AchievementType(
    val value: String,
    val periodType: GoalPeriodType,
) {
    MONTHLY_GOAL("monthly_goal", GoalPeriodType.MONTH),
    YEARLY_GOAL("yearly_goal", GoalPeriodType.YEAR),
    ;

    companion object {
        fun fromValue(value: String): AchievementType? = entries.firstOrNull { it.value == value }

        fun forPeriod(type: GoalPeriodType): AchievementType = entries.first { it.periodType == type }
    }
}

data class Achievement(
    val type: AchievementType,
    val periodKey: String,
    val metric: GoalMetric,
    val target: Int,
    val unlockedAt: Long,
) {
    val id: String get() = idFor(type, periodKey)

    companion object {
        fun idFor(
            type: AchievementType,
            periodKey: String,
        ): String = "${type.value}:$periodKey"
    }
}
