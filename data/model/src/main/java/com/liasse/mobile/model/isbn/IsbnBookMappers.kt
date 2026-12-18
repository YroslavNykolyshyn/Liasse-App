package com.liasse.mobile.model.isbn

import com.liasse.mobile.api.apimodels.GoogleVolumeItem
import com.liasse.mobile.api.apimodels.OpenLibraryEdition
import com.liasse.mobile.model.BookData
import com.liasse.mobile.model.ReadingStatus

private const val GOOGLE_ISBN_13 = "ISBN_13"
private const val GOOGLE_ISBN_10 = "ISBN_10"
private const val MAX_TITLE_LENGTH = 120
private const val MAX_AUTHOR_LENGTH = 100
private val TOTAL_PAGES_RANGE = 1L..100_000L
private const val UNKNOWN_AUTHOR = "Unknown author"
private val YEAR_REGEX = Regex("""\b(\d{4})\b""")

fun GoogleVolumeItem.toIsbnBook(): IsbnBook? {
    val info = volumeInfo ?: return null
    val title = info.title?.trim().orEmpty()
    if (title.isEmpty()) return null

    val identifiers = info.industryIdentifiers.orEmpty()
    return IsbnBook(
        id = id,
        title = title,
        authors = info.authors.cleaned(),
        publisher = info.publisher?.trim()?.ifEmpty { null },
        publishedYear = parseYear(info.publishedDate),
        isbn13 = identifiers.firstOrNull { it.type == GOOGLE_ISBN_13 }?.identifier?.let(IsbnValidator::normalize),
        isbn10 = identifiers.firstOrNull { it.type == GOOGLE_ISBN_10 }?.identifier?.let(IsbnValidator::normalize),
        coverUrl = (info.imageLinks?.thumbnail ?: info.imageLinks?.smallThumbnail)?.toSecureCoverUrl(),
        pageCount = info.pageCount?.takeIf { it > 0 }?.toLong(),
        source = IsbnBookSource.GOOGLE_BOOKS,
    )
}

fun OpenLibraryEdition.toIsbnBook(fallbackId: String): IsbnBook? {
    val title = title?.trim().orEmpty()
    if (title.isEmpty()) return null

    return IsbnBook(
        id = key?.substringAfterLast('/')?.ifEmpty { null } ?: fallbackId,
        title = title,
        authors = authors.orEmpty().map { it.name }.cleaned(),
        publisher = publishers.orEmpty().firstNotNullOfOrNull { it.name?.trim()?.ifEmpty { null } },
        publishedYear = parseYear(publishDate),
        isbn13 = identifiers?.isbn13?.firstOrNull()?.let(IsbnValidator::normalize),
        isbn10 = identifiers?.isbn10?.firstOrNull()?.let(IsbnValidator::normalize),
        coverUrl = (cover?.medium ?: cover?.large ?: cover?.small)?.toSecureCoverUrl(),
        pageCount = numberOfPages?.takeIf { it > 0 }?.toLong(),
        source = IsbnBookSource.OPEN_LIBRARY,
    )
}

fun IsbnBook.toBookData(
    id: String,
    status: ReadingStatus,
    totalPages: Long,
    now: Long,
): BookData {
    require(totalPages in TOTAL_PAGES_RANGE) { "Total pages must be between 1 and 100000" }
    val isReading = status == ReadingStatus.READING
    return BookData(
        id = id,
        title = title.take(MAX_TITLE_LENGTH),
        author = authors.take(2).joinToString(", ").ifBlank { UNKNOWN_AUTHOR }.take(MAX_AUTHOR_LENGTH),
        status = status,
        totalPages = totalPages,
        startedDate = now.takeIf { isReading },
        currentPage = 0L.takeIf { isReading },
        coverPath = null,
    )
}

private fun List<String?>?.cleaned(): List<String> =
    orEmpty().mapNotNull { it?.trim()?.ifEmpty { null } }.distinct()

private fun parseYear(date: String?): Int? =
    date?.let { YEAR_REGEX.find(it)?.groupValues?.get(1)?.toIntOrNull() }

private fun String.toSecureCoverUrl(): String =
    replaceFirst("http://", "https://").replace("&edge=curl", "")
