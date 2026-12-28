package com.liasse.mobile.model.goodreads

import com.liasse.mobile.model.BookData
import com.liasse.mobile.model.BookGenre
import com.liasse.mobile.model.BookGenres
import com.liasse.mobile.model.ReadingStatus
import com.liasse.mobile.model.isbn.MAX_AUTHOR_LENGTH
import com.liasse.mobile.model.isbn.MAX_TITLE_LENGTH
import com.liasse.mobile.model.isbn.TOTAL_PAGES_RANGE
import com.liasse.mobile.model.isbn.UNKNOWN_AUTHOR
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

private const val ID_PREFIX = "goodreads_"
private val SERIES_SUFFIX = Regex("""\s*\([^()]*#[^()]*\)$""")

internal fun GoodreadsBook.toBookData(
    status: ReadingStatus,
    zone: ZoneId,
): BookData = BookData(
    id = ID_PREFIX + id,
    title = title.take(MAX_TITLE_LENGTH),
    author = author.ifEmpty { UNKNOWN_AUTHOR }.take(MAX_AUTHOR_LENGTH),
    genre = tags.firstNotNullOfOrNull(::genreOf),
    status = status,
    rating = rating?.toFloat(),
    startedDate = dateAdded?.takeIf { status == ReadingStatus.READING }?.noonMillis(zone),
    finishedDate = dateRead?.takeIf { status == ReadingStatus.ALREADY_READ }?.noonMillis(zone),
    summary = review,
    note = privateNotes,
    totalPages = usablePages,
    currentPage = when (status) {
        ReadingStatus.READING -> 0L
        ReadingStatus.ALREADY_READ -> usablePages
        else -> null
    },
)

internal val GoodreadsBook.usablePages: Long?
    get() = pages?.takeIf { it in TOTAL_PAGES_RANGE }

internal fun editionKey(
    title: String,
    author: String,
): String = "${title.replace(SERIES_SUFFIX, "").trim().lowercase()}|${author.trim().lowercase()}"

private fun genreOf(tag: String): BookGenre? {
    val name = tag.replace('-', ' ')
    return BookGenres.predefined.firstOrNull { it.name.equals(name, ignoreCase = true) }
}

private fun LocalDate.noonMillis(zone: ZoneId): Long = atTime(LocalTime.NOON).atZone(zone).toInstant().toEpochMilli()
