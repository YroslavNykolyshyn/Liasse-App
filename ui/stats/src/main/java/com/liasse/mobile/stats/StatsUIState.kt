package com.liasse.mobile.stats

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.liasse.mobile.model.stats.AchievementType
import com.liasse.mobile.model.stats.GoalPeriodType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

@Immutable
data class StatsUIState(
    val isLoading: Boolean = true,
    @StringRes val error: Int? = null,
    val overview: StatsOverviewUi? = null,
    val calendar: CalendarMonthUi? = null,
    val selectedDay: DayDetailsUi? = null,
    val monthlyGoal: GoalUi? = null,
    val yearlyGoal: GoalUi? = null,
    val achievements: AchievementsUi = AchievementsUi(),
    val goalEditor: GoalEditorUi? = null,
    val monthCard: MonthCardUi? = null,
    @StringRes val monthCardError: Int? = null,
) {
    val canShareMonth: Boolean
        get() = (overview?.readingDays ?: 0) > 0 || (monthlyGoal?.current ?: 0) > 0
}

@Immutable
data class StatsOverviewUi(
    val booksRead: Int,
    val readingDays: Int,
    val month: YearMonth,
    val isCurrentMonth: Boolean,
)

@Immutable
data class CalendarMonthUi(
    val month: YearMonth,
    val today: LocalDate,
    val weekDays: List<DayOfWeek>,
    val cells: List<CalendarCellUi>,
    val canGoNext: Boolean,
)

@Immutable
sealed interface CalendarCellUi {
    val key: String

    data class Blank(
        val index: Int,
    ) : CalendarCellUi {
        override val key: String = "blank-$index"
    }

    data class Day(
        val date: LocalDate,
        val hasReading: Boolean,
        val isToday: Boolean,
        val isSelected: Boolean,
        val isFuture: Boolean,
    ) : CalendarCellUi {
        override val key: String = date.toString()
    }
}

@Immutable
data class DayDetailsUi(
    val date: LocalDate,
    val totalMinutes: Long,
    val pagesRead: Long,
    val books: List<DayBookUi>,
    val sessions: List<DaySessionUi>,
) {
    val isEmpty: Boolean get() = sessions.isEmpty()
}

@Immutable
data class DayBookUi(
    val bookId: String,
    val title: String,
    val author: String,
    val minutes: Long,
    val pagesRead: Long,
    val sessionCount: Int,
)

@Immutable
data class DaySessionUi(
    val id: String,
    val bookTitle: String,
    val start: LocalTime,
    val end: LocalTime?,
    val minutes: Long,
    val pagesRead: Long,
)

@Immutable
data class GoalUi(
    val periodType: GoalPeriodType,
    val month: YearMonth,
    val hasGoal: Boolean,
    val current: Int,
    val target: Int,
    val percent: Int,
    val remaining: Int,
    val overTarget: Int,
    val fraction: Float,
    val isCompleted: Boolean,
    val isInherited: Boolean,
    val isEditable: Boolean,
)

@Immutable
data class AchievementsUi(
    val current: List<AchievementUi> = emptyList(),
    val earlier: List<AchievementUi> = emptyList(),
)

@Immutable
data class AchievementUi(
    val type: AchievementType,
    val periodKey: String,
    val month: YearMonth?,
    val year: Int,
    val target: Int?,
    val unlockedOn: LocalDate?,
) {
    val isUnlocked: Boolean get() = unlockedOn != null
}

@Immutable
data class GoalEditorUi(
    val periodType: GoalPeriodType,
    val month: YearMonth,
    val value: String,
    val isError: Boolean = false,
    val isSaving: Boolean = false,
)
