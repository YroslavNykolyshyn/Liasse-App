package com.liasse.mobile.widget.stats

import com.liasse.mobile.model.repository.stats.IReadingStatsRepository
import com.liasse.mobile.model.time.ITimeSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.WeekFields
import java.util.Locale
import javax.inject.Inject
import kotlin.time.Duration.Companion.hours

class StatsWidgetSource @Inject constructor(
    private val statsRepository: IReadingStatsRepository,
    private val time: ITimeSource,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(): Flow<StatsWidgetState> = observeToday()
        .flatMapLatest { today ->
            statsRepository.observeMonth(YearMonth.from(today)).map { stats ->
                stats.toWidgetState(today, WeekFields.of(Locale.getDefault()).firstDayOfWeek)
            }
        }
        .distinctUntilChanged()

    private fun observeToday(): Flow<LocalDate> = flow {
        while (true) {
            emit(time.today())
            delay(DAY_CHECK_INTERVAL)
        }
    }.distinctUntilChanged()

    internal companion object {
        val DAY_CHECK_INTERVAL = 1.hours
    }
}
