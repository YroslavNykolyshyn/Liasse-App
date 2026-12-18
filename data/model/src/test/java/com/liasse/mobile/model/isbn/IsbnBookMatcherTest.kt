package com.liasse.mobile.model.isbn

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IsbnBookMatcherTest {
    private val isbn = IsbnValidator.parse("9780306406157")!!

    @Test
    fun `books with a different ISBN are dropped`() {
        val result = IsbnBookMatcher.match(isbn, listOf(book(id = "other", isbn13 = "9791032305690")))

        assertTrue(result.isEmpty())
    }

    @Test
    fun `ISBN-10 match counts as exact`() {
        val result = IsbnBookMatcher.match(isbn, listOf(book(id = "a", isbn13 = null, isbn10 = "0306406152")))

        assertEquals(listOf("a"), result.map { it.id })
    }

    @Test
    fun `exact matches come before books without identifiers`() {
        val result = IsbnBookMatcher.match(
            isbn,
            listOf(
                book(id = "unknown", isbn13 = null, title = "Unknown"),
                book(id = "exact", isbn13 = "9780306406157", title = "Exact"),
            ),
        )

        assertEquals(listOf("exact", "unknown"), result.map { it.id })
    }

    @Test
    fun `duplicate editions keep the most complete one`() {
        val result = IsbnBookMatcher.match(
            isbn,
            listOf(
                book(id = "bare", isbn13 = "9780306406157"),
                book(id = "full", isbn13 = "9780306406157", coverUrl = "https://cover", publisher = "Pub"),
            ),
        )

        assertEquals(listOf("full"), result.map { it.id })
    }

    @Test
    fun `books without a title are dropped`() {
        val result = IsbnBookMatcher.match(isbn, listOf(book(id = "a", isbn13 = "9780306406157", title = " ")))

        assertTrue(result.isEmpty())
    }

    private fun book(
        id: String,
        isbn13: String?,
        isbn10: String? = null,
        title: String = "Title",
        coverUrl: String? = null,
        publisher: String? = null,
    ) = IsbnBook(
        id = id,
        title = title,
        authors = emptyList(),
        publisher = publisher,
        publishedYear = null,
        isbn13 = isbn13,
        isbn10 = isbn10,
        coverUrl = coverUrl,
        pageCount = null,
        source = IsbnBookSource.GOOGLE_BOOKS,
    )
}
