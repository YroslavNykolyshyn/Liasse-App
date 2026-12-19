package com.liasse.mobile.model.repository.recommendation

import com.liasse.mobile.api.apimodels.GoogleBooksResponse
import com.liasse.mobile.api.apimodels.GoogleImageLinks
import com.liasse.mobile.api.apimodels.GoogleVolumeInfo
import com.liasse.mobile.api.apimodels.GoogleVolumeItem
import com.liasse.mobile.api.books.GoogleBooksApi
import com.liasse.mobile.api.books.GoogleBooksConfig
import com.liasse.mobile.sharedapp.logger.ILogger
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class RecommendationRepositoryTest {
    private val api = mockk<GoogleBooksApi>()
    private val repository = RecommendationRepository(
        api = api,
        config = GoogleBooksConfig(apiKey = "key"),
        logger = mockk<ILogger>(relaxed = true),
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
        coEvery { api.searchVolumes(any(), any(), any(), any()) } throws IOException("offline")

        val result = repository.getRecommendations(listOf("fantasy"))

        assertTrue(result.isFailure)
    }

    private fun givenGenre(genre: String, vararg volumes: GoogleVolumeItem) {
        coEvery { api.searchVolumes("subject:\"$genre\"", "key", any(), any()) } returns
            GoogleBooksResponse(totalItems = volumes.size, items = volumes.toList())
    }

    private fun volume(id: String, title: String = "Title $id", pageCount: Int? = 100) = GoogleVolumeItem(
        id = id,
        volumeInfo = GoogleVolumeInfo(title = title, authors = listOf("Author"), pageCount = pageCount),
    )
}
