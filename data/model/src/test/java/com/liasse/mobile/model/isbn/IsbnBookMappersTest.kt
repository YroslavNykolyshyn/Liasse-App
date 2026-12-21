package com.liasse.mobile.model.isbn

import com.liasse.mobile.api.apimodels.GoogleImageLinks
import com.liasse.mobile.api.apimodels.GoogleIndustryIdentifier
import com.liasse.mobile.api.apimodels.GoogleVolumeInfo
import com.liasse.mobile.api.apimodels.GoogleVolumeItem
import com.liasse.mobile.model.ReadingStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IsbnBookMappersTest {

    @Test
    fun `Google volume is mapped`() {
        val item = GoogleVolumeItem(
            id = "vol1",
            volumeInfo = GoogleVolumeInfo(
                title = " Title ",
                authors = listOf("Ann", " ", "Bob"),
                publisher = "Pub",
                publishedDate = "2004-05-01",
                pageCount = 320,
                industryIdentifiers = listOf(
                    GoogleIndustryIdentifier("ISBN_10", "0306406152"),
                    GoogleIndustryIdentifier("ISBN_13", "9780306406157"),
                ),
                imageLinks = GoogleImageLinks(thumbnail = "http://books.google.com/c?id=1&edge=curl"),
            ),
        )

        val book = item.toIsbnBook()!!

        assertEquals("Title", book.title)
        assertEquals(listOf("Ann", "Bob"), book.authors)
        assertEquals(2004, book.publishedYear)
        assertEquals("9780306406157", book.isbn13)
        assertEquals("0306406152", book.isbn10)
        assertEquals("https://books.google.com/c?id=1", book.coverUrl)
        assertEquals(320L, book.pageCount)
    }

    @Test
    fun `Google volume without title is skipped`() {
        assertNull(GoogleVolumeItem(id = "v", volumeInfo = GoogleVolumeInfo(title = null)).toIsbnBook())
    }

    @Test
    fun `reading book gets a start date and page zero`() {
        val data = isbnBook().toBookData(id = "id", status = ReadingStatus.READING, totalPages = 250L, now = 42L)

        assertEquals(42L, data.startedDate)
        assertEquals(0L, data.currentPage)
        assertEquals("Ann, Bob", data.author)
        assertEquals(ReadingStatus.READING, data.status)
        assertEquals(250L, data.totalPages)
    }

    @Test
    fun `book to read has no start date and falls back to unknown author`() {
        val data = isbnBook(
            authors = emptyList(),
        ).toBookData(id = "id", status = ReadingStatus.TO_READ, totalPages = 250L, now = 42L)

        assertNull(data.startedDate)
        assertNull(data.currentPage)
        assertEquals("Unknown author", data.author)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `book without a valid page count cannot become book data`() {
        isbnBook().toBookData(id = "id", status = ReadingStatus.TO_READ, totalPages = 0L, now = 42L)
    }

    private fun isbnBook(authors: List<String> = listOf("Ann", "Bob", "Cid")) = IsbnBook(
        id = "b",
        title = "Title",
        authors = authors,
        publisher = null,
        publishedYear = null,
        isbn13 = "9780306406157",
        isbn10 = null,
        coverUrl = null,
        pageCount = 100,
    )
}
