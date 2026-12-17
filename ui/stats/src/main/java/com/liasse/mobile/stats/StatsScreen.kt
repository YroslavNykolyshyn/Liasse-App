package com.liasse.mobile.stats

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.core.theme.DMSerifDisplay
import com.liasse.mobile.core.theme.MaterialAppTheme
import com.liasse.mobile.core.utils.plusBottomBar
import com.liasse.mobile.core.widgets.AppActionButton
import com.liasse.mobile.core.widgets.AppCircularLoadingIndicator
import com.liasse.mobile.core.widgets.ButtonStyle
import com.liasse.mobile.model.repository.settings.ThemeMode
import com.liasse.mobile.model.stats.AchievementType
import com.liasse.mobile.model.stats.GoalPeriodType
import com.liasse.mobile.stats.components.AchievementCard
import com.liasse.mobile.stats.components.DayDetailsCard
import com.liasse.mobile.stats.components.GoalCard
import com.liasse.mobile.stats.components.GoalEditorSheet
import com.liasse.mobile.stats.components.ReadingCalendar
import com.liasse.mobile.stats.components.StatsFormats
import com.liasse.mobile.stats.components.StatsOverviewTile
import com.liasse.mobile.stats.components.currentLocale
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

@Composable
fun StatsScreen(
    uiState: StatsUIState,
    onAction: (StatsUIAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val calendar = uiState.calendar
    when {
        calendar == null && uiState.error != null -> StatsError(
            message = stringResource(uiState.error),
            onRetry = { onAction(StatsUIAction.OnRetry) },
            modifier = modifier,
        )

        calendar == null -> Box(modifier = modifier.fillMaxSize()) {
            AppCircularLoadingIndicator()
        }

        else -> StatsContent(uiState = uiState, calendar = calendar, onAction = onAction, modifier = modifier)
    }

    uiState.goalEditor?.let { editor ->
        GoalEditorSheet(
            editor = editor,
            onValueChange = { onAction(StatsUIAction.OnGoalTargetChanged(it)) },
            onSave = { onAction(StatsUIAction.OnSaveGoal) },
            onDismiss = { onAction(StatsUIAction.OnDismissGoalEditor) },
        )
    }
}

@Composable
private fun StatsContent(
    uiState: StatsUIState,
    calendar: CalendarMonthUi,
    onAction: (StatsUIAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimensions = AppTheme.dimensions
    var calendarExpanded by rememberSaveable { mutableStateOf(true) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = dimensions.paddingBig,
            vertical = dimensions.paddingBig,
        ).plusBottomBar(),
        verticalArrangement = Arrangement.spacedBy(dimensions.paddingMedium),
    ) {
        item(key = "title") { SectionTitle(stringResource(R.string.stats_title)) }

        uiState.overview?.let { overview ->
            item(key = "overview") { OverviewRow(overview) }
        }

        item(key = "calendar") {
            ReadingCalendar(
                calendar = calendar,
                expanded = calendarExpanded,
                onToggle = { calendarExpanded = !calendarExpanded },
                onPreviousMonth = { onAction(StatsUIAction.OnPreviousMonth) },
                onNextMonth = { onAction(StatsUIAction.OnNextMonth) },
                onDayClick = { onAction(StatsUIAction.OnDaySelected(it)) },
            )
        }

        item(key = "day-details") {
            AnimatedVisibility(
                visible = calendarExpanded && uiState.selectedDay != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                uiState.selectedDay?.let { day ->
                    DayDetailsCard(day = day, onCollapse = { onAction(StatsUIAction.OnDayDetailsCollapsed) })
                }
            }
        }

        item(key = "goals-title") { SectionTitle(stringResource(R.string.stats_goals_title)) }
        uiState.monthlyGoal?.let { goal ->
            item(key = "goal-month") {
                GoalCard(goal = goal, onEdit = { onAction(StatsUIAction.OnEditGoal(GoalPeriodType.MONTH)) })
            }
        }
        uiState.yearlyGoal?.let { goal ->
            item(key = "goal-year") {
                GoalCard(goal = goal, onEdit = { onAction(StatsUIAction.OnEditGoal(GoalPeriodType.YEAR)) })
            }
        }

        item(key = "achievements-title") { SectionTitle(stringResource(R.string.stats_achievements_title)) }
        val achievements = uiState.achievements
        if (achievements.current.isEmpty() && achievements.earlier.isEmpty()) {
            item(key = "achievements-empty") {
                Text(
                    text = stringResource(R.string.stats_achievements_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.colors.textSecondary,
                )
            }
        }
        items(achievements.current, key = { "current-${it.type}-${it.periodKey}" }) { achievement ->
            AchievementCard(achievement)
        }
        if (achievements.earlier.isNotEmpty()) {
            item(key = "achievements-earlier") {
                Text(
                    text = stringResource(R.string.stats_achievements_earlier),
                    style = MaterialTheme.typography.titleSmall,
                    color = AppTheme.colors.textSecondary,
                )
            }
            items(achievements.earlier, key = { "earlier-${it.type}-${it.periodKey}" }) { achievement ->
                AchievementCard(achievement)
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = DMSerifDisplay),
        color = AppTheme.colors.textPrimary,
    )
}

@Composable
private fun OverviewRow(overview: StatsOverviewUi) {
    val locale = currentLocale()
    val monthName = remember(overview.month, locale) {
        overview.month.format(StatsFormats.month(locale)).replaceFirstChar { it.titlecase(locale) }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingMedium),
    ) {
        StatsOverviewTile(
            value = overview.booksRead.toString(),
            label = stringResource(R.string.stats_books_read_label),
            caption = stringResource(R.string.stats_books_read_caption),
            modifier = Modifier.weight(1f),
        )
        StatsOverviewTile(
            value = overview.readingDays.toString(),
            label = stringResource(R.string.stats_reading_days_label),
            caption = stringResource(
                if (overview.isCurrentMonth) {
                    R.string.stats_reading_days_caption_current
                } else {
                    R.string.stats_reading_days_caption_past
                },
                monthName,
            ),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StatsError(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimensions = AppTheme.dimensions
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(dimensions.paddingBig),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimensions.paddingMedium, Alignment.CenterVertically),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.titleMedium,
            color = AppTheme.colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        AppActionButton(
            text = stringResource(R.string.stats_retry),
            onClick = onRetry,
            style = ButtonStyle.White,
        )
    }
}

@Preview(showBackground = true, heightDp = 2200)
@Composable
private fun StatsScreenLightPreview() {
    MaterialAppTheme(themeMode = ThemeMode.LIGHT) {
        StatsScreen(uiState = previewState(), onAction = {})
    }
}

@Preview(showBackground = true, heightDp = 2200)
@Composable
private fun StatsScreenDarkPreview() {
    MaterialAppTheme(themeMode = ThemeMode.DARK) {
        StatsScreen(uiState = previewState(), onAction = {})
    }
}

private fun previewState(): StatsUIState {
    val month = YearMonth.of(2026, 10)
    val today = month.atDay(19)
    val readDays = setOf(1, 2, 4, 5, 7, 8, 10, 11, 13, 15, 16, 17, 18, 19)
    val blanks = List(3) { CalendarCellUi.Blank(it) }
    val days = (1..month.lengthOfMonth()).map { day ->
        val date = month.atDay(day)
        CalendarCellUi.Day(
            date = date,
            hasReading = day in readDays,
            isToday = date == today,
            isSelected = date == today,
            isFuture = date.isAfter(today),
        )
    }
    return StatsUIState(
        isLoading = false,
        overview = StatsOverviewUi(booksRead = 3, readingDays = readDays.size, month = month, isCurrentMonth = true),
        calendar = CalendarMonthUi(
            month = month,
            today = today,
            weekDays = List(7) { DayOfWeek.MONDAY.plus(it.toLong()) },
            cells = blanks + days,
            canGoNext = false,
        ),
        selectedDay = DayDetailsUi(
            date = today,
            totalMinutes = 45,
            pagesRead = 32,
            books = listOf(DayBookUi("b1", "Dune", "Frank Herbert", 45, 32, 2)),
            sessions = listOf(
                DaySessionUi("s1", "Dune", LocalTime.of(8, 10), LocalTime.of(8, 35), 25, 18),
                DaySessionUi("s2", "Dune", LocalTime.of(21, 0), null, 20, 14),
            ),
        ),
        monthlyGoal = GoalUi(
            GoalPeriodType.MONTH, month, hasGoal = true, current = 1, target = 2, percent = 50,
            remaining = 1, overTarget = 0, fraction = 0.5f, isCompleted = false, isInherited = false,
            isEditable = true,
        ),
        yearlyGoal = GoalUi(
            GoalPeriodType.YEAR, month, hasGoal = true, current = 3, target = 12, percent = 25,
            remaining = 9, overTarget = 0, fraction = 0.25f, isCompleted = false, isInherited = true,
            isEditable = true,
        ),
        achievements = AchievementsUi(
            current = listOf(
                AchievementUi(AchievementType.MONTHLY_GOAL, "2026-10", month, 2026, 2, null),
                AchievementUi(AchievementType.YEARLY_GOAL, "2026", null, 2026, 12, null),
            ),
            earlier = listOf(
                AchievementUi(AchievementType.MONTHLY_GOAL, "2026-09", month.minusMonths(1), 2026, 2, LocalDate.of(2026, 9, 24)),
            ),
        ),
    )
}
