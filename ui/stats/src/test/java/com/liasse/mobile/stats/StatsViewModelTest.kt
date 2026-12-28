package com.liasse.mobile.stats

import com.liasse.mobile.model.repository.stats.IAchievementRepository
import com.liasse.mobile.model.repository.stats.IReadingGoalRepository
import com.liasse.mobile.model.repository.stats.IReadingStatsRepository
import com.liasse.mobile.model.stats.FinishedBook
import com.liasse.mobile.model.stats.GoalPeriod
import com.liasse.mobile.model.stats.GoalPeriodType
import com.liasse.mobile.model.stats.GoalProgress
import com.liasse.mobile.model.stats.MonthReadingStats
import com.liasse.mobile.model.stats.ReadingDay
import com.liasse.mobile.model.time.ITimeSource
import com.liasse.mobile.sharedapp.logger.ILogger
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModelTest {
    private val today = LocalDate.of(2026, 10, 19)
    private val october = YearMonth.of(2026, 10)
    private val monthFlows = mutableMapOf<YearMonth, MutableStateFlow<MonthReadingStats>>()

    private val statsRepository = mockk<IReadingStatsRepository>()
    private val goalRepository = mockk<IReadingGoalRepository>()
    private val achievementRepository = mockk<IAchievementRepository> {
        every { observeAchievements() } returns flowOf(emptyList())
    }
    private val time = mockk<ITimeSource> {
        every { today() } returns today
        every { zone() } returns ZoneOffset.UTC
        every { nowMillis() } returns 0L
    }
    private val logger = mockk<ILogger>(relaxed = true)
    private lateinit var defaultLocale: Locale

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        defaultLocale = Locale.getDefault()
        Locale.setDefault(Locale.UK)
        every { statsRepository.observeMonth(any()) } answers { monthFlow(firstArg()) }
        every { statsRepository.observeTotalBooksRead() } returns flowOf(3)
        every { goalRepository.observeProgress(any()) } answers { flowOf(noGoal(firstArg())) }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        Locale.setDefault(defaultLocale)
    }

    @Test
    fun init_showsCurrentMonthWithTodaySelected() {
        val state = viewModel().uiState.value

        assertFalse(state.isLoading)
        assertEquals(october, state.calendar?.month)
        assertEquals(today, state.selectedDay?.date)
        assertEquals(3, state.overview?.booksRead)
        assertNull(state.error)
    }

    @Test
    fun previousMonth_switchesMonthAndCollapsesDetails() {
        val viewModel = viewModel()

        viewModel.onAction(StatsUIAction.OnPreviousMonth)

        assertEquals(october.minusMonths(1), viewModel.uiState.value.calendar?.month)
        assertNull(viewModel.uiState.value.selectedDay)
        assertTrue(viewModel.uiState.value.calendar!!.canGoNext)
    }

    @Test
    fun nextMonth_isCappedAtCurrentMonth() {
        val viewModel = viewModel()

        viewModel.onAction(StatsUIAction.OnNextMonth)

        assertEquals(october, viewModel.uiState.value.calendar?.month)
    }

    @Test
    fun selectingDay_togglesDetailsAndIgnoresFuture() {
        val viewModel = viewModel()
        val day = LocalDate.of(2026, 10, 5)

        viewModel.onAction(StatsUIAction.OnDaySelected(day))
        assertEquals(day, viewModel.uiState.value.selectedDay?.date)
        assertTrue(viewModel.uiState.value.selectedDay!!.isEmpty)

        viewModel.onAction(StatsUIAction.OnDaySelected(day))
        assertNull(viewModel.uiState.value.selectedDay)

        viewModel.onAction(StatsUIAction.OnDaySelected(today.plusDays(1)))
        assertNull(viewModel.uiState.value.selectedDay)
    }

    @Test
    fun newReadingData_updatesStateReactively() {
        val viewModel = viewModel()
        val day = LocalDate.of(2026, 10, 5)

        monthFlow(october).value = MonthReadingStats(
            month = october,
            days = mapOf(day to ReadingDay(day, emptyList(), emptyList(), 60_000, 10)),
        )

        assertEquals(1, viewModel.uiState.value.overview?.readingDays)
        val cell = viewModel.uiState.value.calendar!!.cells
            .filterIsInstance<CalendarCellUi.Day>()
            .first { it.date == day }
        assertTrue(cell.hasReading)
    }

    @Test
    fun saveGoal_validatesThenStoresGoalAndClosesEditor() = runTest {
        coEvery { goalRepository.setGoal(any(), any()) } just runs
        val viewModel = viewModel()

        viewModel.onAction(StatsUIAction.OnEditGoal(GoalPeriodType.MONTH))
        assertEquals("", viewModel.uiState.value.goalEditor?.value)

        viewModel.onAction(StatsUIAction.OnGoalTargetChanged("0"))
        viewModel.onAction(StatsUIAction.OnSaveGoal)
        assertTrue(viewModel.uiState.value.goalEditor!!.isError)

        viewModel.onAction(StatsUIAction.OnGoalTargetChanged("4a"))
        viewModel.onAction(StatsUIAction.OnSaveGoal)

        coVerify { goalRepository.setGoal(GoalPeriod.Month(october), 4) }
        assertNull(viewModel.uiState.value.goalEditor)
    }

    @Test
    fun saveGoal_failureKeepsEditorOpenWithError() = runTest {
        coEvery { goalRepository.setGoal(any(), any()) } throws IllegalStateException("db")
        val viewModel = viewModel()

        viewModel.onAction(StatsUIAction.OnEditGoal(GoalPeriodType.YEAR))
        viewModel.onAction(StatsUIAction.OnGoalTargetChanged("12"))
        viewModel.onAction(StatsUIAction.OnSaveGoal)

        val editor = assertNotNullEditor(viewModel)
        assertTrue(editor.isError)
        assertFalse(editor.isSaving)
    }

    @Test
    fun pastMonthGoal_cannotBeEdited() {
        val viewModel = viewModel()
        viewModel.onAction(StatsUIAction.OnPreviousMonth)

        viewModel.onAction(StatsUIAction.OnEditGoal(GoalPeriodType.MONTH))

        assertNull(viewModel.uiState.value.goalEditor)
    }

    @Test
    fun loadError_showsErrorAndRetryRecovers() {
        var fail = true
        every { statsRepository.observeMonth(any()) } answers {
            if (fail) flow { throw IllegalStateException("boom") } else monthFlow(firstArg())
        }
        val viewModel = viewModel()
        assertEquals(R.string.stats_error, viewModel.uiState.value.error)
        assertNull(viewModel.uiState.value.calendar)

        fail = false
        viewModel.onAction(StatsUIAction.OnRetry)

        assertNull(viewModel.uiState.value.error)
        assertEquals(october, viewModel.uiState.value.calendar?.month)
    }

    @Test
    fun openMonthCard_showsTheSelectedMonthAndDismissClosesIt() {
        val september = october.minusMonths(1)
        every { statsRepository.observeFinishedBooks(GoalPeriod.Month(september)) } returns
            flowOf(listOf(FinishedBook("b1", "Dune", finishedDate = 1, totalPages = 600)))
        val viewModel = viewModel()
        viewModel.onAction(StatsUIAction.OnPreviousMonth)

        viewModel.onAction(StatsUIAction.OnOpenMonthCard)

        assertEquals(september, viewModel.uiState.value.monthCard?.month)
        assertEquals(listOf("Dune"), viewModel.uiState.value.monthCard?.spines?.map { it.title })

        viewModel.onAction(StatsUIAction.OnDismissMonthCard)
        assertNull(viewModel.uiState.value.monthCard)
    }

    @Test
    fun toggleMonthCardTitles_hidesAndShowsThem() {
        every { statsRepository.observeFinishedBooks(any()) } returns flowOf(emptyList())
        val viewModel = viewModel()
        viewModel.onAction(StatsUIAction.OnOpenMonthCard)

        viewModel.onAction(StatsUIAction.OnToggleMonthCardTitles)
        assertTrue(viewModel.uiState.value.monthCard!!.areTitlesHidden)

        viewModel.onAction(StatsUIAction.OnToggleMonthCardTitles)
        assertFalse(viewModel.uiState.value.monthCard!!.areTitlesHidden)
    }

    @Test
    fun openMonthCard_failureShowsErrorAndRetryRecovers() {
        var fail = true
        every { statsRepository.observeFinishedBooks(any()) } answers {
            if (fail) flow { throw IllegalStateException("db") } else flowOf(emptyList())
        }
        val viewModel = viewModel()

        viewModel.onAction(StatsUIAction.OnOpenMonthCard)
        assertEquals(R.string.stats_card_load_error, viewModel.uiState.value.monthCardError)
        assertNull(viewModel.uiState.value.monthCard)

        fail = false
        viewModel.onAction(StatsUIAction.OnOpenMonthCard)
        assertNull(viewModel.uiState.value.monthCardError)
        assertNotNull(viewModel.uiState.value.monthCard)
    }

    @Test
    fun shareFailure_keepsTheCardOpenWithError() {
        every { statsRepository.observeFinishedBooks(any()) } returns flowOf(emptyList())
        val viewModel = viewModel()
        viewModel.onAction(StatsUIAction.OnOpenMonthCard)

        viewModel.onAction(StatsUIAction.OnMonthCardShareFailed(IllegalStateException("disk")))

        assertEquals(R.string.stats_card_share_error, viewModel.uiState.value.monthCardError)
        assertNotNull(viewModel.uiState.value.monthCard)
    }

    private fun viewModel() = StatsViewModel(statsRepository, goalRepository, achievementRepository, time, logger)

    private fun monthFlow(month: YearMonth): MutableStateFlow<MonthReadingStats> =
        monthFlows.getOrPut(month) { MutableStateFlow(MonthReadingStats(month, emptyMap())) }

    private fun noGoal(period: GoalPeriod) = GoalProgress(period, goal = null, current = 0, completedAt = null)

    private fun assertNotNullEditor(viewModel: StatsViewModel): GoalEditorUi {
        val editor = viewModel.uiState.value.goalEditor
        assertNotNull(editor)
        return editor!!
    }
}
