package com.liasse.mobile.model.repository.stats

import com.liasse.mobile.model.stats.FinishedBook
import com.liasse.mobile.model.stats.GoalPeriod
import com.liasse.mobile.model.stats.MonthReadingStats
import kotlinx.coroutines.flow.Flow
import java.time.YearMonth

interface IReadingStatsRepository {
    fun observeMonth(month: YearMonth): Flow<MonthReadingStats>

    fun observeFinishedBooks(period: GoalPeriod): Flow<List<FinishedBook>>

    fun observeAllFinishedBooks(): Flow<List<FinishedBook>>

    fun observeTotalBooksRead(): Flow<Int>
}
