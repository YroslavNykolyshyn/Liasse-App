package com.liasse.mobile.model.stats

import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

enum class GoalPeriodType(
    val value: String,
) {
    MONTH("month"),
    YEAR("year"),
    ;

    companion object {
        fun fromValue(value: String): GoalPeriodType? = entries.firstOrNull { it.value == value }
    }
}

sealed interface GoalPeriod {
    val type: GoalPeriodType
    val key: String

    fun startDate(): LocalDate

    fun next(): GoalPeriod

    data class Month(
        val month: YearMonth,
    ) : GoalPeriod {
        override val type = GoalPeriodType.MONTH
        override val key: String =
            "${month.year.toString().padStart(4, '0')}-${month.monthValue.toString().padStart(2, '0')}"

        override fun startDate(): LocalDate = month.atDay(1)

        override fun next(): GoalPeriod = Month(month.plusMonths(1))
    }

    data class Year(
        val year: Int,
    ) : GoalPeriod {
        override val type = GoalPeriodType.YEAR
        override val key: String = year.toString().padStart(4, '0')

        override fun startDate(): LocalDate = LocalDate.of(year, 1, 1)

        override fun next(): GoalPeriod = Year(year + 1)
    }

    companion object {
        fun containing(
            date: LocalDate,
            type: GoalPeriodType,
        ): GoalPeriod = when (type) {
            GoalPeriodType.MONTH -> Month(YearMonth.from(date))
            GoalPeriodType.YEAR -> Year(date.year)
        }

        fun fromKey(
            type: GoalPeriodType,
            key: String,
        ): GoalPeriod? = runCatching {
            when (type) {
                GoalPeriodType.MONTH -> Month(YearMonth.parse(key))
                GoalPeriodType.YEAR -> Year(key.toInt())
            }
        }.getOrNull()
    }
}

data class TimeRange(
    val fromMillis: Long,
    val toMillis: Long,
) {
    operator fun contains(millis: Long): Boolean = millis in fromMillis until toMillis
}

fun GoalPeriod.range(zone: ZoneId): TimeRange = TimeRange(
    fromMillis = startDate().atStartOfDay(zone).toInstant().toEpochMilli(),
    toMillis = next().startDate().atStartOfDay(zone).toInstant().toEpochMilli(),
)

fun YearMonth.range(zone: ZoneId): TimeRange = GoalPeriod.Month(this).range(zone)

fun GoalPeriod.isEditable(today: LocalDate): Boolean = key >= GoalPeriod.containing(today, type).key
