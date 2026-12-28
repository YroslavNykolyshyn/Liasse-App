package com.liasse.mobile.model.cover

import com.liasse.mobile.model.isbn.IsbnBook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverBookMatcherTest {
    @Test
    fun `unrelated titles are left out`() {
        val result = match(CoverText("The Hobbit", "J. R. R. Tolkien"), book("a", "Cooking for Two"))

        assertTrue(result.isEmpty())
    }

    @Test
    fun `better title and author matches come first`() {
        val result = match(
            CoverText("The Hobbit", "J. R. R. Tolkien"),
            book("guide", "Hobbit guide", "Someone Else"),
            book("other", "The Hobbit", "Someone Else"),
            book("exact", "The Hobbit", "J. R. R. Tolkien"),
        )

        assertEquals(listOf("exact", "other", "guide"), result)
    }

    @Test
    fun `case, punctuation and subtitles do not matter`() {
        val result = match(CoverText("ТИГРОЛОВИ", null), book("a", "Тигролови: роман"))

        assertEquals(listOf("a"), result)
    }

    @Test
    fun `the same volume is listed once`() {
        val result = match(CoverText("Dune", null), book("a", "Dune"), book("a", "Dune"))

        assertEquals(listOf("a"), result)
    }

    private fun match(
        cover: CoverText,
        vararg books: IsbnBook,
    ) = CoverBookMatcher.match(cover, books.toList()).map { it.id }

    private fun book(
        id: String,
        title: String,
        vararg authors: String,
    ) = IsbnBook(
        id = id,
        title = title,
        authors = authors.toList(),
        publisher = null,
        publishedYear = null,
        isbn13 = null,
        isbn10 = null,
        coverUrl = null,
        pageCount = null,
    )
}
