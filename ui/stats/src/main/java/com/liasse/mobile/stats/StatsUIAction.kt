package com.liasse.mobile.stats

import com.liasse.mobile.model.stats.GoalPeriodType
import java.time.LocalDate

sealed interface StatsUIAction {
    data object OnPreviousMonth : StatsUIAction

    data object OnNextMonth : StatsUIAction

    data class OnDaySelected(
        val date: LocalDate,
    ) : StatsUIAction

    data object OnDayDetailsCollapsed : StatsUIAction

    data class OnEditGoal(
        val periodType: GoalPeriodType,
    ) : StatsUIAction

    data class OnGoalTargetChanged(
        val value: String,
    ) : StatsUIAction

    data object OnSaveGoal : StatsUIAction

    data object OnDismissGoalEditor : StatsUIAction

    data object OnRetry : StatsUIAction

    data object OnOpenMonthCard : StatsUIAction

    data object OnToggleMonthCardTitles : StatsUIAction

    data class OnMonthCardShareFailed(
        val error: Exception,
    ) : StatsUIAction

    data object OnDismissMonthCard : StatsUIAction
}
