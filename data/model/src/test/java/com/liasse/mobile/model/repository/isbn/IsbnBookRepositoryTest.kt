package com.liasse.mobile.model.repository.isbn

import com.liasse.mobile.api.apimodels.GoogleBooksResponse
import com.liasse.mobile.api.apimodels.GoogleIndustryIdentifier
import com.liasse.mobile.api.apimodels.GoogleVolumeInfo
import com.liasse.mobile.api.apimodels.GoogleVolumeItem
import com.liasse.mobile.api.apimodels.OpenLibraryEdition
import com.liasse.mobile.api.apimodels.OpenLibraryIdentifiers
import com.liasse.mobile.api.books.GoogleBooksApi
import com.liasse.mobile.api.books.GoogleBooksConfig
import com.liasse.mobile.api.library.OpenLibraryApi
import com.liasse.mobile.model.isbn.IsbnBookSource
import com.liasse.mobile.model.isbn.IsbnValidator
import com.liasse.mobile.sharedapp.logger.ILogger
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class IsbnBookRepositoryTest {
    private val isbn = IsbnValidator.parse("9780306406157")!!
    private val googleBooksApi = mockk<GoogleBooksApi>()
    private val openLibraryApi = mockk<OpenLibraryApi>()
    private val repository = repository(apiKey = "key")

    @Test
    fun `Google Books match is returned without asking Open Library`() = runTest {
        coEvery { googleBooksApi.searchVolumes("isbn:9780306406157", "key", any(), any()) } returns
            googleResponse("9780306406157")

        val result = repository.findByIsbn(isbn).getOrThrow()

        assertEquals(listOf(IsbnBookSource.GOOGLE_BOOKS), result.map { it.source })
        coVerify(exactly = 0) { openLibraryApi.getEditionsByBibKeys(any(), any(), any()) }
    }

    @Test
    fun `Open Library is used when Google Books has no suitable result`() = runTest {
        coEvery { googleBooksApi.searchVolumes(any(), any(), any(), any()) } returns googleResponse("9791032305690")
        coEvery { openLibraryApi.getEditionsByBibKeys("ISBN:9780306406157,ISBN:0306406152", any(), any()) } returns
            openLibraryResponse()

        val result = repository.findByIsbn(isbn).getOrThrow()

        assertEquals(listOf(IsbnBookSource.OPEN_LIBRARY), result.map { it.source })
    }

    @Test
    fun `Open Library is used when Google Books fails`() = runTest {
        coEvery { googleBooksApi.searchVolumes(any(), any(), any(), any()) } throws IOException("offline")
        coEvery { openLibraryApi.getEditionsByBibKeys(any(), any(), any()) } returns openLibraryResponse()

        val result = repository.findByIsbn(isbn).getOrThrow()

        assertEquals(1, result.size)
    }

    @Test
    fun `empty result when both sources find nothing`() = runTest {
        coEvery { googleBooksApi.searchVolumes(any(), any(), any(), any()) } returns GoogleBooksResponse()
        coEvery { openLibraryApi.getEditionsByBibKeys(any(), any(), any()) } returns emptyMap()

        val result = repository.findByIsbn(isbn)

        assertTrue(result.getOrThrow().isEmpty())
    }

    @Test
    fun `failure when both sources fail`() = runTest {
        coEvery { googleBooksApi.searchVolumes(any(), any(), any(), any()) } throws IOException("offline")
        coEvery { openLibraryApi.getEditionsByBibKeys(any(), any(), any()) } throws IOException("offline")

        val result = repository.findByIsbn(isbn)

        assertTrue(result.isFailure)
    }

    @Test
    fun `Google Books is skipped without an API key`() = runTest {
        coEvery { openLibraryApi.getEditionsByBibKeys(any(), any(), any()) } returns openLibraryResponse()

        val result = repository(apiKey = "").findByIsbn(isbn).getOrThrow()

        assertEquals(listOf(IsbnBookSource.OPEN_LIBRARY), result.map { it.source })
        coVerify(exactly = 0) { googleBooksApi.searchVolumes(any(), any(), any(), any()) }
    }

    private fun repository(apiKey: String) = IsbnBookRepository(
        googleBooksApi = googleBooksApi,
        googleBooksConfig = GoogleBooksConfig(apiKey),
        openLibraryApi = openLibraryApi,
        logger = mockk<ILogger>(relaxed = true),
    )

    private fun googleResponse(isbn13: String) = GoogleBooksResponse(
        totalItems = 1,
        items = listOf(
            GoogleVolumeItem(
                id = "vol",
                volumeInfo = GoogleVolumeInfo(
                    title = "Title",
                    industryIdentifiers = listOf(GoogleIndustryIdentifier("ISBN_13", isbn13)),
                ),
            )
        ),
    )

    private fun openLibraryResponse() = mapOf(
        "ISBN:9780306406157" to OpenLibraryEdition(
            key = "/books/OL1M",
            title = "Title",
            identifiers = OpenLibraryIdentifiers(isbn13 = listOf("9780306406157")),
        ),
    )
}
