package com.liasse.mobile.widget.stats

import com.liasse.mobile.model.repository.stats.IReadingGoalRepository
import com.liasse.mobile.model.repository.stats.IReadingStatsRepository
import com.liasse.mobile.model.stats.GoalPeriod
import com.liasse.mobile.model.time.ITimeSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import java.time.YearMonth
import javax.inject.Inject
import kotlin.time.Duration.Companion.hours

class StatsWidgetSource @Inject constructor(
    private val statsRepository: IReadingStatsRepository,
    private val goalRepository: IReadingGoalRepository,
    private val time: ITimeSource,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(): Flow<StatsWidgetState> = observeCurrentMonth()
        .flatMapLatest(::observeMonth)
        .distinctUntilChanged()

    private fun observeCurrentMonth(): Flow<YearMonth> = flow {
        while (true) {
            emit(YearMonth.from(time.today()))
            delay(MONTH_CHECK_INTERVAL)
        }
    }.distinctUntilChanged()

    private fun observeMonth(month: YearMonth): Flow<StatsWidgetState> = combine(
        statsRepository.observeMonth(month),
        statsRepository.observeTotalBooksRead(),
        goalRepository.observeProgress(GoalPeriod.Month(month)),
        goalRepository.observeProgress(GoalPeriod.Year(month.year)),
    ) { stats, booksRead, monthlyGoal, yearlyGoal ->
        StatsWidgetState(
            month = month,
            readingDays = stats.readingDayCount,
            booksRead = booksRead,
            monthlyGoal = monthlyGoal.toWidgetGoal(),
            yearlyGoal = yearlyGoal.toWidgetGoal(),
        )
    }

    internal companion object {
        val MONTH_CHECK_INTERVAL = 1.hours
    }
}
