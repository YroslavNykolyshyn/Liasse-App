package com.liasse.mobile.model.goodreads

import java.io.Reader
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

internal object GoodreadsParser {
    fun parse(reader: Reader): GoodreadsExport? {
        val records = try {
            val iterator = reader.csvRecords().iterator()
            if (!iterator.hasNext()) return null
            val header = iterator.next().map { it.trim() }
            if (!header.containsAll(REQUIRED_COLUMNS)) return null
            iterator.asSequence().map { values -> header.zip(values).toMap() }.toList()
        } catch (_: MalformedCsvException) {
            return null
        }
        val books = records.mapNotNull { it.toBook() }
        return GoodreadsExport(books = books, unreadableRows = records.size - books.size)
    }

    private fun Map<String, String>.toBook(): GoodreadsBook? {
        val dateRead = date(DATE_READ)
        return GoodreadsBook(
            id = text(BOOK_ID) ?: return null,
            title = text(TITLE)?.collapseSpaces() ?: return null,
            author = text(AUTHOR)?.collapseSpaces().orEmpty(),
            shelf = when (text(EXCLUSIVE_SHELF)) {
                "read" -> GoodreadsShelf.READ
                "currently-reading" -> GoodreadsShelf.CURRENTLY_READING
                "to-read" -> GoodreadsShelf.TO_READ
                else -> if (dateRead != null) GoodreadsShelf.READ else GoodreadsShelf.TO_READ
            },
            tags = text(BOOKSHELVES)?.split(',')?.map { it.trim() }.orEmpty(),
            rating = text(MY_RATING)?.toIntOrNull()?.takeIf { it in 1..5 },
            pages = text(PAGES)?.toLongOrNull(),
            dateRead = dateRead,
            dateAdded = date(DATE_ADDED),
            review = text(MY_REVIEW)?.htmlToText(),
            privateNotes = text(PRIVATE_NOTES)?.htmlToText(),
        )
    }

    private fun Map<String, String>.text(column: String): String? = get(column)?.trim()?.ifEmpty { null }

    private fun Map<String, String>.date(column: String): LocalDate? = text(column)?.let {
        try {
            LocalDate.parse(it.replace('-', '/'), DATE_FORMAT)
        } catch (_: DateTimeParseException) {
            null
        }
    }

    private fun String.collapseSpaces(): String = replace(WHITESPACE, " ")

    private fun String.htmlToText(): String? = replace(LINE_BREAK_TAG, "\n")
        .replace(FORMATTING_TAG, "")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .trim()
        .ifEmpty { null }

    private const val BOOK_ID = "Book Id"
    private const val TITLE = "Title"
    private const val AUTHOR = "Author"
    private const val EXCLUSIVE_SHELF = "Exclusive Shelf"
    private const val BOOKSHELVES = "Bookshelves"
    private const val MY_RATING = "My Rating"
    private const val PAGES = "Number of Pages"
    private const val DATE_READ = "Date Read"
    private const val DATE_ADDED = "Date Added"
    private const val MY_REVIEW = "My Review"
    private const val PRIVATE_NOTES = "Private Notes"

    private val REQUIRED_COLUMNS = listOf(BOOK_ID, TITLE, AUTHOR, EXCLUSIVE_SHELF)
    private val DATE_FORMAT = DateTimeFormatter.ofPattern("uuuu/M/d")
    private val WHITESPACE = Regex("""\s+""")
    private val LINE_BREAK_TAG = Regex("""<br\s*/?>|</p>""", RegexOption.IGNORE_CASE)
    private val FORMATTING_TAG =
        Regex("""</?(a|b|i|u|s|p|em|strong|blockquote|spoiler|span|div)(\s[^>]*)?>""", RegexOption.IGNORE_CASE)
}
