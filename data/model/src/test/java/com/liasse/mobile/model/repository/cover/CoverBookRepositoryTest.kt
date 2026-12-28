package com.liasse.mobile.model.repository.cover

import com.liasse.mobile.api.apimodels.GoogleBooksResponse
import com.liasse.mobile.api.apimodels.GoogleVolumeInfo
import com.liasse.mobile.api.apimodels.GoogleVolumeItem
import com.liasse.mobile.api.books.GoogleBooksApi
import com.liasse.mobile.api.books.GoogleBooksConfig
import com.liasse.mobile.api.cloud.ai.AiLimitReachedException
import com.liasse.mobile.api.cloud.ai.CoverRecognitionDataSource
import com.liasse.mobile.api.cloud.ai.RemoteAiQuota
import com.liasse.mobile.api.cloud.ai.RemoteCoverText
import com.liasse.mobile.model.cover.AiQuota
import com.liasse.mobile.model.cover.CoverRecognition
import com.liasse.mobile.model.cover.CoverText
import com.liasse.mobile.model.image.CoverEncoder
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class CoverBookRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val recognition = mockk<CoverRecognitionDataSource>()
    private val encoder = mockk<CoverEncoder>()
    private val googleBooksApi = mockk<GoogleBooksApi>()
    private val repository = CoverBookRepository(
        recognition = recognition,
        coverEncoder = encoder,
        googleBooksApi = googleBooksApi,
        googleBooksConfig = GoogleBooksConfig("key"),
        logger = mockk(relaxed = true),
    )

    @Before
    fun setUp() {
        every { encoder.encode(any(), any(), any()) } answers { secondArg<File>().writeBytes(COMPRESSED) }
    }

    @Test
    fun `only the compressed photo is sent and it is deleted afterwards`() = runTest {
        val sent = mutableListOf<ByteArray>()
        coEvery { recognition.recognize(capture(sent)) } returns RemoteCoverText("Dune", "Frank Herbert", 5, 4)
        val photo = folder.newFile("photo.jpg")

        val result = repository.recognizeCover(photo)

        assertEquals(CoverRecognition.Recognized(CoverText("Dune", "Frank Herbert"), AiQuota(5, 4)), result)
        assertArrayEquals(COMPRESSED, sent.single())
        assertEquals(listOf("photo.jpg"), folder.root.list()?.toList())
    }

    @Test
    fun `cover without a title is unreadable`() = runTest {
        coEvery { recognition.recognize(any()) } returns RemoteCoverText(null, "Frank Herbert", 5, 4)

        assertEquals(CoverRecognition.Unreadable(AiQuota(5, 4)), repository.recognizeCover(folder.newFile()))
    }

    @Test
    fun `reached limit and failure are told apart`() = runTest {
        coEvery { recognition.recognize(any()) } throws AiLimitReachedException(IOException())
        assertEquals(CoverRecognition.LimitReached, repository.recognizeCover(folder.newFile()))

        coEvery { recognition.recognize(any()) } throws IOException()
        assertEquals(CoverRecognition.Failed, repository.recognizeCover(folder.newFile()))
    }

    @Test
    fun `unavailable quota is null`() = runTest {
        coEvery { recognition.quota() } returns RemoteAiQuota(5, 3)
        assertEquals(AiQuota(5, 3), repository.getQuota())

        coEvery { recognition.quota() } throws IOException()
        assertNull(repository.getQuota())
    }

    @Test
    fun `exact search is enough when it finds the book`() = runTest {
        givenBooks("intitle:\"Dune\" inauthor:\"Frank Herbert\"", "Dune")

        val books = repository.findEditions(CoverText("Dune", "Frank Herbert, Someone")).getOrThrow()

        assertEquals(listOf("Dune"), books.map { it.title })
        coVerify(exactly = 1) { googleBooksApi.searchVolumes(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `wider search is used when the exact one finds nothing`() = runTest {
        givenBooks("intitle:\"Dune\" inauthor:\"Frank Herbert\"")
        givenBooks("Dune Frank Herbert", "Dune")

        val books = repository.findEditions(CoverText("Dune", "Frank Herbert")).getOrThrow()

        assertEquals(listOf("Dune"), books.map { it.title })
    }

    @Test
    fun `failed search is a failure`() = runTest {
        coEvery { googleBooksApi.searchVolumes(any(), any(), any(), any(), any()) } throws IOException()

        assertTrue(repository.findEditions(CoverText("Dune", null)).isFailure)
    }

    private fun givenBooks(
        query: String,
        vararg titles: String,
    ) {
        coEvery { googleBooksApi.searchVolumes(query, any(), any(), any(), any()) } returns GoogleBooksResponse(
            totalItems = titles.size,
            items = titles.map { GoogleVolumeItem(id = it, volumeInfo = GoogleVolumeInfo(title = it)) },
        )
    }

    private companion object {
        val COMPRESSED = byteArrayOf(1, 2, 3)
    }
}
