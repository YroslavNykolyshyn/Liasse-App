package com.liasse.mobile.stats

import com.liasse.mobile.model.stats.Achievement
import com.liasse.mobile.model.stats.AchievementType
import com.liasse.mobile.model.stats.GoalPeriod
import com.liasse.mobile.model.stats.GoalPeriodType
import com.liasse.mobile.model.stats.GoalProgress
import com.liasse.mobile.model.stats.MonthReadingStats
import com.liasse.mobile.model.stats.ReadingDay
import com.liasse.mobile.model.stats.isEditable
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.concurrent.TimeUnit

object StatsUiMapper {
    fun overview(
        stats: MonthReadingStats,
        booksRead: Int,
        today: LocalDate,
    ) = StatsOverviewUi(
        booksRead = booksRead,
        readingDays = stats.readingDayCount,
        month = stats.month,
        isCurrentMonth = stats.month == YearMonth.from(today),
    )

    fun calendar(
        stats: MonthReadingStats,
        selectedDate: LocalDate?,
        today: LocalDate,
        firstDayOfWeek: DayOfWeek,
    ): CalendarMonthUi {
        val month = stats.month
        val leading = Math.floorMod(month.atDay(1).dayOfWeek.value - firstDayOfWeek.value, DAYS_IN_WEEK)
        val blanks = List(leading) { CalendarCellUi.Blank(it) }
        val days = (1..month.lengthOfMonth()).map { dayOfMonth ->
            val date = month.atDay(dayOfMonth)
            CalendarCellUi.Day(
                date = date,
                hasReading = date in stats.days,
                isToday = date == today,
                isSelected = date == selectedDate,
                isFuture = date.isAfter(today),
            )
        }
        return CalendarMonthUi(
            month = month,
            today = today,
            weekDays = List(DAYS_IN_WEEK) { firstDayOfWeek.plus(it.toLong()) },
            cells = blanks + days,
            canGoNext = month.isBefore(YearMonth.from(today)),
        )
    }

    fun dayDetails(
        date: LocalDate,
        day: ReadingDay?,
        zone: ZoneId,
        nowMillis: Long,
    ): DayDetailsUi {
        if (day == null) {
            return DayDetailsUi(date, totalMinutes = 0, pagesRead = 0, books = emptyList(), sessions = emptyList())
        }
        return DayDetailsUi(
            date = date,
            totalMinutes = day.totalDurationMillis.toMinutes(),
            pagesRead = day.pagesRead,
            books = day.books.map { book ->
                DayBookUi(
                    bookId = book.bookId,
                    title = book.title,
                    author = book.author,
                    minutes = book.durationMillis.toMinutes(),
                    pagesRead = book.pagesRead,
                    sessionCount = book.sessionCount,
                )
            },
            sessions = day.sessions.map { session ->
                DaySessionUi(
                    id = session.id,
                    bookTitle = session.bookTitle,
                    start = session.startedAt.toLocalTime(zone),
                    end = session.endedAt?.toLocalTime(zone),
                    minutes = session.durationMillis(nowMillis).toMinutes(),
                    pagesRead = session.pagesRead,
                )
            },
        )
    }

    fun goal(
        progress: GoalProgress,
        month: YearMonth,
        today: LocalDate,
    ) = GoalUi(
        periodType = progress.period.type,
        month = month,
        hasGoal = progress.goal != null,
        current = progress.current,
        target = progress.target,
        percent = progress.percent,
        remaining = progress.remaining,
        overTarget = progress.overTarget,
        fraction = progress.fraction,
        isCompleted = progress.isCompleted,
        isInherited = progress.goal?.isInherited == true,
        isEditable = progress.period.isEditable(today),
    )

    fun achievements(
        unlocked: List<Achievement>,
        month: YearMonth,
        monthlyGoal: GoalProgress,
        yearlyGoal: GoalProgress,
        zone: ZoneId,
    ): AchievementsUi {
        val monthKey = GoalPeriod.Month(month).key
        val yearKey = GoalPeriod.Year(month.year).key
        val byId = unlocked.associateBy { it.id }

        fun current(
            type: AchievementType,
            key: String,
            progress: GoalProgress,
        ): AchievementUi? {
            val achievement = byId[Achievement.idFor(type, key)]
            if (achievement == null && progress.goal == null) return null
            return achievement?.toUi(zone) ?: AchievementUi(
                type = type,
                periodKey = key,
                month = if (type == AchievementType.MONTHLY_GOAL) month else null,
                year = month.year,
                target = progress.goal?.target,
                unlockedOn = null,
            )
        }

        val currentIds = setOf(
            Achievement.idFor(AchievementType.MONTHLY_GOAL, monthKey),
            Achievement.idFor(AchievementType.YEARLY_GOAL, yearKey),
        )
        return AchievementsUi(
            current = listOfNotNull(
                current(AchievementType.MONTHLY_GOAL, monthKey, monthlyGoal),
                current(AchievementType.YEARLY_GOAL, yearKey, yearlyGoal),
            ),
            earlier = unlocked
                .filter { it.id !in currentIds }
                .sortedByDescending { it.unlockedAt }
                .mapNotNull { it.toUi(zone) },
        )
    }

    private fun Achievement.toUi(zone: ZoneId): AchievementUi? {
        val period = GoalPeriod.fromKey(type.periodType, periodKey) ?: return null
        return AchievementUi(
            type = type,
            periodKey = periodKey,
            month = (period as? GoalPeriod.Month)?.month,
            year = when (period) {
                is GoalPeriod.Month -> period.month.year
                is GoalPeriod.Year -> period.year
            },
            target = target,
            unlockedOn = Instant.ofEpochMilli(unlockedAt).atZone(zone).toLocalDate(),
        )
    }

    private fun Long.toLocalTime(zone: ZoneId) = Instant.ofEpochMilli(this).atZone(zone).toLocalTime()

    private fun Long.toMinutes(): Long = TimeUnit.MILLISECONDS.toMinutes(this)

    fun GoalPeriodType.periodFor(month: YearMonth): GoalPeriod = when (this) {
        GoalPeriodType.MONTH -> GoalPeriod.Month(month)
        GoalPeriodType.YEAR -> GoalPeriod.Year(month.year)
    }

    private const val DAYS_IN_WEEK = 7
}
