package com.liasse.mobile.model.repository.stats

import com.liasse.mobile.database.BookDao
import com.liasse.mobile.database.session.ReadingSessionDao
import com.liasse.mobile.model.ReadingStatus
import com.liasse.mobile.model.image.BookCoverStorage
import com.liasse.mobile.model.stats.FinishedBook
import com.liasse.mobile.model.stats.GoalPeriod
import com.liasse.mobile.model.stats.MonthReadingStats
import com.liasse.mobile.model.stats.ReadingDayAggregator
import com.liasse.mobile.model.stats.range
import com.liasse.mobile.model.stats.toDomain
import com.liasse.mobile.model.time.ITimeSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.YearMonth
import javax.inject.Inject

class ReadingStatsRepository @Inject constructor(
    private val sessionDao: ReadingSessionDao,
    private val bookDao: BookDao,
    private val time: ITimeSource,
    private val coverStorage: BookCoverStorage,
) : IReadingStatsRepository {
    override fun observeMonth(month: YearMonth): Flow<MonthReadingStats> {
        val zone = time.zone()
        val range = month.range(zone)
        return sessionDao.observeHistoryBetween(range.fromMillis, range.toMillis)
            .distinctUntilChanged()
            .map { rows ->
                ReadingDayAggregator.aggregate(
                    month = month,
                    sessions = rows.map { it.toDomain(coverStorage::absolutePath) },
                    zone = zone,
                    nowMillis = time.nowMillis(),
                )
            }
    }

    override fun observeFinishedBooks(period: GoalPeriod): Flow<List<FinishedBook>> {
        val range = period.range(time.zone())
        return observeFinishedBetween(range.fromMillis, range.toMillis)
    }

    override fun observeAllFinishedBooks(): Flow<List<FinishedBook>> =
        observeFinishedBetween(Long.MIN_VALUE, Long.MAX_VALUE)

    override fun observeTotalBooksRead(): Flow<Int> =
        bookDao.observeBookCount(ReadingStatus.ALREADY_READ.value).distinctUntilChanged()

    private fun observeFinishedBetween(
        from: Long,
        to: Long,
    ): Flow<List<FinishedBook>> = bookDao.observeFinishedBetween(ReadingStatus.ALREADY_READ.value, from, to)
        .distinctUntilChanged()
        .map { rows -> rows.map { it.toDomain() } }
}
