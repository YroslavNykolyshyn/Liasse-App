package com.liasse.mobile.model.repository.recommendation

import com.liasse.mobile.api.apimodels.GoogleBooksResponse
import com.liasse.mobile.api.apimodels.GoogleImageLinks
import com.liasse.mobile.api.apimodels.GoogleVolumeInfo
import com.liasse.mobile.api.apimodels.GoogleVolumeItem
import com.liasse.mobile.api.books.GoogleBooksApi
import com.liasse.mobile.api.books.GoogleBooksConfig
import com.liasse.mobile.database.BookDao
import com.liasse.mobile.database.LibraryBookRow
import com.liasse.mobile.sharedapp.logger.ILogger
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import kotlin.random.Random

class RecommendationRepositoryTest {
    private val api = mockk<GoogleBooksApi>()
    private val bookDao = mockk<BookDao> { coEvery { getLibraryBooks() } returns emptyList() }
    private val repository = RecommendationRepository(
        api = api,
        config = GoogleBooksConfig(apiKey = "key"),
        bookDao = bookDao,
        logger = mockk<ILogger>(relaxed = true),
        random = LastChoiceRandom,
    )

    @Test
    fun `books from each genre are interleaved`() = runTest {
        givenGenre("fantasy", volume("f1"), volume("f2"))
        givenGenre("history", volume("h1"), volume("h2"))

        val books = repository.getRecommendations(listOf("fantasy", "history")).getOrThrow()

        assertEquals(listOf("f1", "h1", "f2", "h2"), books.map { it.id })
    }

    @Test
    fun `duplicate volumes and editions are removed`() = runTest {
        givenGenre("fantasy", volume("a", title = "Dune"), volume("b", title = "dune"), volume("a", title = "Dune"))

        val books = repository.getRecommendations(listOf("fantasy")).getOrThrow()

        assertEquals(listOf("a"), books.map { it.id })
    }

    @Test
    fun `books with a page count come first and the list is capped at ten`() = runTest {
        val volumes = (1..12).map { volume("v$it", pageCount = if (it == 12) 300 else null) }
        givenGenre("fantasy", *volumes.toTypedArray())

        val books = repository.getRecommendations(listOf("fantasy")).getOrThrow()

        assertEquals(10, books.size)
        assertEquals("v12", books.first().id)
    }

    @Test
    fun `books already in the library are left out`() = runTest {
        coEvery { bookDao.getLibraryBooks() } returns listOf(
            LibraryBookRow(id = "owned", title = "Any", author = "Any"),
            LibraryBookRow(id = "other-id", title = " dune ", author = "AUTHOR"),
        )
        givenGenre("fantasy", volume("owned"), volume("d", title = "Dune"), volume("new"))

        val books = repository.getRecommendations(listOf("fantasy")).getOrThrow()

        assertEquals(listOf("new"), books.map { it.id })
    }

    @Test
    fun `next search shows books that were not shown before`() = runTest {
        givenGenre("fantasy", *(1..20).map { volume("v$it") }.toTypedArray())

        val first = repository.getRecommendations(listOf("fantasy")).getOrThrow().map { it.id }
        val second = repository.getRecommendations(listOf("fantasy")).getOrThrow().map { it.id }

        assertEquals((1..10).map { "v$it" }, first)
        assertEquals((11..20).map { "v$it" }, second)
    }

    @Test
    fun `shown books are repeated when there are not enough new ones`() = runTest {
        givenGenre("fantasy", *(1..12).map { volume("v$it") }.toTypedArray())

        repository.getRecommendations(listOf("fantasy")).getOrThrow()
        val second = repository.getRecommendations(listOf("fantasy")).getOrThrow().map { it.id }

        assertEquals(10, second.size)
        assertEquals(listOf("v11", "v12"), second.take(2))
    }

    @Test
    fun `first page is used when the sampled page is empty`() = runTest {
        coEvery { api.searchVolumes("subject:\"fantasy\"", "key", any(), any(), SAMPLED_START_INDEX) } returns
            GoogleBooksResponse()
        coEvery { api.searchVolumes("subject:\"fantasy\"", "key", any(), any(), 0) } returns
            GoogleBooksResponse(totalItems = 1, items = listOf(volume("first")))

        val books = repository.getRecommendations(listOf("fantasy")).getOrThrow()

        assertEquals(listOf("first"), books.map { it.id })
    }

    @Test
    fun `volume is mapped with the searched genre and a secure cover`() = runTest {
        givenGenre(
            "science fiction",
            GoogleVolumeItem(
                id = "v",
                volumeInfo = GoogleVolumeInfo(
                    title = " Title ",
                    authors = listOf("Ann", " ", "Bob", "Cid"),
                    pageCount = 320,
                    categories = listOf("Fiction"),
                    imageLinks = GoogleImageLinks(thumbnail = "http://books.google.com/c?id=1&edge=curl"),
                ),
            ),
        )

        val book = repository.getRecommendations(listOf("science fiction")).getOrThrow().single()

        assertEquals("Title", book.title)
        assertEquals("Ann, Bob", book.author)
        assertEquals(320L, book.pageCount)
        assertEquals(listOf("science fiction", "Fiction"), book.genres)
        assertEquals("https://books.google.com/c?id=1", book.coverUrl)
    }

    @Test
    fun `failure when Google Books fails`() = runTest {
        coEvery { api.searchVolumes(any(), any(), any(), any(), any()) } throws IOException("offline")

        val result = repository.getRecommendations(listOf("fantasy"))

        assertTrue(result.isFailure)
    }

    private fun givenGenre(
        genre: String,
        vararg volumes: GoogleVolumeItem,
    ) {
        coEvery { api.searchVolumes("subject:\"$genre\"", "key", any(), any(), any()) } returns
            GoogleBooksResponse(totalItems = volumes.size, items = volumes.toList())
    }

    private fun volume(
        id: String,
        title: String = "Title $id",
        pageCount: Int? = 100,
    ) = GoogleVolumeItem(
        id = id,
        volumeInfo = GoogleVolumeInfo(title = title, authors = listOf("Author"), pageCount = pageCount),
    )

    private object LastChoiceRandom : Random() {
        override fun nextBits(bitCount: Int): Int = 0

        override fun nextInt(until: Int): Int = until - 1
    }

    private companion object {
        const val SAMPLED_START_INDEX = 80
    }
}
