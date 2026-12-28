package com.liasse.mobile.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liasse.mobile.model.repository.stats.IAchievementRepository
import com.liasse.mobile.model.repository.stats.IReadingGoalRepository
import com.liasse.mobile.model.repository.stats.IReadingStatsRepository
import com.liasse.mobile.model.stats.Achievement
import com.liasse.mobile.model.stats.GoalPeriod
import com.liasse.mobile.model.stats.GoalPeriodType
import com.liasse.mobile.model.stats.GoalProgress
import com.liasse.mobile.model.stats.MonthReadingStats
import com.liasse.mobile.model.time.ITimeSource
import com.liasse.mobile.sharedapp.logger.ILogger
import com.liasse.mobile.stats.StatsUiMapper.periodFor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.WeekFields
import java.util.Locale
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

@HiltViewModel
class StatsViewModel @Inject constructor(
    private val statsRepository: IReadingStatsRepository,
    private val goalRepository: IReadingGoalRepository,
    private val achievementRepository: IAchievementRepository,
    private val time: ITimeSource,
    private val logger: ILogger,
) : ViewModel() {
    private val _uiState = MutableStateFlow(StatsUIState())
    val uiState: StateFlow<StatsUIState> = _uiState.asStateFlow()

    private val selection = MutableStateFlow(
        StatsSelection(month = YearMonth.from(time.today()), selectedDate = time.today()),
    )
    private val firstDayOfWeek: DayOfWeek = WeekFields.of(Locale.getDefault()).firstDayOfWeek
    private var observeJob: Job? = null
    private var monthCardJob: Job? = null

    init {
        observeStats()
    }

    fun onAction(action: StatsUIAction) {
        when (action) {
            StatsUIAction.OnPreviousMonth -> changeMonth(-1)

            StatsUIAction.OnNextMonth -> changeMonth(1)

            is StatsUIAction.OnDaySelected -> selectDay(action.date)

            StatsUIAction.OnDayDetailsCollapsed -> selection.update { it.copy(selectedDate = null) }

            is StatsUIAction.OnEditGoal -> openGoalEditor(action.periodType)

            is StatsUIAction.OnGoalTargetChanged -> updateEditor {
                copy(value = action.value.filter(Char::isDigit).take(MAX_TARGET_DIGITS), isError = false)
            }

            StatsUIAction.OnSaveGoal -> saveGoal()

            StatsUIAction.OnDismissGoalEditor -> _uiState.update { it.copy(goalEditor = null) }

            StatsUIAction.OnRetry -> observeStats()

            StatsUIAction.OnOpenMonthCard -> openMonthCard()

            StatsUIAction.OnToggleMonthCardTitles -> _uiState.update { state ->
                state.copy(
                    monthCard = state.monthCard?.let { it.copy(areTitlesHidden = !it.areTitlesHidden) },
                    monthCardError = null,
                )
            }

            is StatsUIAction.OnMonthCardShareFailed -> {
                logger.e(TAG, "Failed to share the month card", action.error)
                _uiState.update { it.copy(monthCardError = R.string.stats_card_share_error) }
            }

            StatsUIAction.OnDismissMonthCard -> _uiState.update {
                it.copy(monthCard = null, monthCardError = null)
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeStats() {
        observeJob?.cancel()
        _uiState.update { it.copy(isLoading = true, error = null) }

        val monthData = selection
            .map { it.month }
            .distinctUntilChanged()
            .flatMapLatest(::observeMonthData)

        observeJob = viewModelScope.launch {
            combine(monthData, selection) { data, current -> data to current }
                .filter { (data, current) -> data.stats.month == current.month }
                .catch { error ->
                    logger.e(TAG, "Failed to load stats", error)
                    _uiState.update { it.copy(isLoading = false, error = R.string.stats_error) }
                }
                .collect { (data, current) -> render(data, current) }
        }
    }

    private fun observeMonthData(month: YearMonth): Flow<MonthData> = combine(
        statsRepository.observeMonth(month),
        goalRepository.observeProgress(GoalPeriod.Month(month)),
        goalRepository.observeProgress(GoalPeriod.Year(month.year)),
        achievementRepository.observeAchievements(),
        statsRepository.observeTotalBooksRead(),
        ::MonthData,
    )

    private fun render(
        data: MonthData,
        current: StatsSelection,
    ) {
        val today = time.today()
        val zone = time.zone()
        val month = current.month
        _uiState.update { state ->
            state.copy(
                isLoading = false,
                error = null,
                overview = StatsUiMapper.overview(data.stats, data.totalBooksRead, today),
                calendar = StatsUiMapper.calendar(data.stats, current.selectedDate, today, firstDayOfWeek),
                selectedDay = current.selectedDate?.let { date ->
                    StatsUiMapper.dayDetails(date, data.stats.days[date], zone, time.nowMillis())
                },
                monthlyGoal = StatsUiMapper.goal(data.monthlyGoal, month, today),
                yearlyGoal = StatsUiMapper.goal(data.yearlyGoal, month, today),
                achievements = StatsUiMapper.achievements(
                    unlocked = data.achievements,
                    month = month,
                    monthlyGoal = data.monthlyGoal,
                    yearlyGoal = data.yearlyGoal,
                    zone = zone,
                ),
            )
        }
    }

    private fun changeMonth(delta: Long) {
        val currentMonth = YearMonth.from(time.today())
        selection.update { current ->
            val target = current.month.plusMonths(delta)
            if (target.isAfter(currentMonth)) current else StatsSelection(month = target, selectedDate = null)
        }
    }

    private fun selectDay(date: LocalDate) {
        if (date.isAfter(time.today())) return
        selection.update { current ->
            current.copy(
                month = YearMonth.from(date),
                selectedDate = if (current.selectedDate == date) null else date,
            )
        }
    }

    private fun openGoalEditor(periodType: GoalPeriodType) {
        val state = _uiState.value
        val goal = when (periodType) {
            GoalPeriodType.MONTH -> state.monthlyGoal
            GoalPeriodType.YEAR -> state.yearlyGoal
        } ?: return
        if (!goal.isEditable) return

        _uiState.update {
            it.copy(
                goalEditor = GoalEditorUi(
                    periodType = periodType,
                    month = selection.value.month,
                    value = if (goal.hasGoal) goal.target.toString() else "",
                ),
            )
        }
    }

    private fun saveGoal() {
        val editor = _uiState.value.goalEditor ?: return
        if (editor.isSaving) return
        val target = editor.value.toIntOrNull()
        if (target == null || target <= 0) {
            updateEditor { copy(isError = true) }
            return
        }

        viewModelScope.launch {
            updateEditor { copy(isSaving = true) }
            try {
                goalRepository.setGoal(editor.periodType.periodFor(editor.month), target)
                _uiState.update { it.copy(goalEditor = null) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.w(TAG, "Failed to save ${editor.periodType.value} goal", e)
                updateEditor { copy(isSaving = false, isError = true) }
            }
        }
    }

    private fun openMonthCard() {
        if (monthCardJob?.isActive == true) return
        val month = selection.value.month
        _uiState.update { it.copy(monthCardError = null) }
        monthCardJob = viewModelScope.launch {
            try {
                val stats = statsRepository.observeMonth(month).first()
                val finished = statsRepository.observeFinishedBooks(GoalPeriod.Month(month)).first()
                val card = MonthCardMapper.map(stats, finished, time.today(), firstDayOfWeek)
                _uiState.update { it.copy(monthCard = card) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.e(TAG, "Failed to load the month card for $month", e)
                _uiState.update { it.copy(monthCardError = R.string.stats_card_load_error) }
            }
        }
    }

    private inline fun updateEditor(transform: GoalEditorUi.() -> GoalEditorUi) {
        _uiState.update { state -> state.copy(goalEditor = state.goalEditor?.transform()) }
    }

    private data class StatsSelection(
        val month: YearMonth,
        val selectedDate: LocalDate?,
    )

    private data class MonthData(
        val stats: MonthReadingStats,
        val monthlyGoal: GoalProgress,
        val yearlyGoal: GoalProgress,
        val achievements: List<Achievement>,
        val totalBooksRead: Int,
    )

    private companion object {
        const val TAG = "StatsViewModel"
        const val MAX_TARGET_DIGITS = 4
    }
}
