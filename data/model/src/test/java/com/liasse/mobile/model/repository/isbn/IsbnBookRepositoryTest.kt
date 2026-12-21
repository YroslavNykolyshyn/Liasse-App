package com.liasse.mobile.model.repository.isbn

import com.liasse.mobile.api.apimodels.GoogleBooksResponse
import com.liasse.mobile.api.apimodels.GoogleIndustryIdentifier
import com.liasse.mobile.api.apimodels.GoogleVolumeInfo
import com.liasse.mobile.api.apimodels.GoogleVolumeItem
import com.liasse.mobile.api.books.GoogleBooksApi
import com.liasse.mobile.api.books.GoogleBooksConfig
import com.liasse.mobile.model.isbn.IsbnValidator
import com.liasse.mobile.sharedapp.logger.ILogger
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IsbnBookRepositoryTest {
    private val isbn = IsbnValidator.parse("9780306406157")!!
    private val googleBooksApi = mockk<GoogleBooksApi>()

    @Test
    fun `Google Books match is returned`() = runTest {
        coEvery { googleBooksApi.searchVolumes("isbn:9780306406157", "key", any(), any(), any()) } returns
            googleResponse("9780306406157")

        val result = repository(apiKey = "key").findByIsbn(isbn).getOrThrow()

        assertEquals(listOf("vol"), result.map { it.id })
    }

    @Test
    fun `empty result when Google Books has no suitable result`() = runTest {
        coEvery { googleBooksApi.searchVolumes(any(), any(), any(), any(), any()) } returns
            googleResponse("9791032305690")

        val result = repository(apiKey = "key").findByIsbn(isbn)

        assertTrue(result.getOrThrow().isEmpty())
    }

    @Test
    fun `failure when Google Books fails`() = runTest {
        coEvery { googleBooksApi.searchVolumes(any(), any(), any(), any(), any()) } throws IOException("offline")

        val result = repository(apiKey = "key").findByIsbn(isbn)

        assertTrue(result.isFailure)
    }

    @Test
    fun `Google Books is asked without a key when none is configured`() = runTest {
        coEvery { googleBooksApi.searchVolumes(any(), null, any(), any(), any()) } returns
            googleResponse("9780306406157")

        val result = repository(apiKey = null).findByIsbn(isbn).getOrThrow()

        assertEquals(1, result.size)
        coVerify { googleBooksApi.searchVolumes("isbn:9780306406157", null, any(), any(), any()) }
    }

    private fun repository(apiKey: String?) = IsbnBookRepository(
        googleBooksApi = googleBooksApi,
        googleBooksConfig = GoogleBooksConfig(apiKey),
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
            ),
        ),
    )
}
