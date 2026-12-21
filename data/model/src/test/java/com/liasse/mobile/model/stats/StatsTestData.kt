package com.liasse.mobile.model.stats

import java.time.LocalDateTime
import java.time.ZoneId

val TestZone: ZoneId = ZoneId.of("Europe/Kyiv")

fun millis(
    year: Int,
    month: Int,
    day: Int,
    hour: Int = 12,
    minute: Int = 0,
): Long = LocalDateTime.of(year, month, day, hour, minute).atZone(TestZone).toInstant().toEpochMilli()

fun record(
    id: String,
    startedAt: Long,
    endedAt: Long?,
    startPage: Long = 0,
    endPage: Long = 0,
    bookId: String = "b1",
    title: String = "Dune",
) = ReadingSessionRecord(
    id = id,
    bookId = bookId,
    bookTitle = title,
    bookAuthor = "Author",
    bookCoverPath = null,
    startedAt = startedAt,
    endedAt = endedAt,
    startPage = startPage,
    endPage = endPage,
)

fun finished(
    id: String,
    at: Long,
) = FinishedBook(id = id, title = id, finishedDate = at)

fun monthGoal(
    year: Int,
    month: Int,
    target: Int,
    createdAt: Long = 0,
) = ReadingGoal(
    period = GoalPeriod.Month(java.time.YearMonth.of(year, month)),
    metric = GoalMetric.BOOKS_FINISHED,
    target = target,
    createdAt = createdAt,
)

fun yearGoal(
    year: Int,
    target: Int,
    createdAt: Long = 0,
) = ReadingGoal(
    period = GoalPeriod.Year(year),
    metric = GoalMetric.BOOKS_FINISHED,
    target = target,
    createdAt = createdAt,
)
