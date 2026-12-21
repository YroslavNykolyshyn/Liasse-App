package com.liasse.mobile.model.image

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import io.mockk.every
import io.mockk.mockk
import java.io.File
import java.io.InputStream
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class BookCoverStorageTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val uri = mockk<Uri>()
    private val resolver = mockk<ContentResolver>()
    private val context = mockk<Context> {
        every { contentResolver } returns resolver
        every { filesDir } answers { folder.root }
    }
    private val storage = BookCoverStorage(context)

    @Test
    fun `an image over the limit is too large`() = runTest {
        givenImageOf(BookCoverStorage.MAX_COVER_BYTES + 1)

        assertTrue(storage.isTooLarge(uri))
    }

    @Test
    fun `an image of exactly the limit is accepted`() = runTest {
        givenImageOf(BookCoverStorage.MAX_COVER_BYTES)

        assertFalse(storage.isTooLarge(uri))
    }

    @Test
    fun `an image that cannot be opened is not reported as too large`() = runTest {
        every { resolver.query(uri, any(), any(), any(), any()) } returns null
        every { resolver.openInputStream(uri) } throws SecurityException()

        assertFalse(storage.isTooLarge(uri))
    }

    @Test
    fun `saving an image over the limit fails and keeps no file`() = runTest {
        givenImageOf(BookCoverStorage.MAX_COVER_BYTES + 1)

        val result = runCatching { storage.save(uri) }

        assertTrue(result.exceptionOrNull() is CoverTooLargeException)
        assertEquals(emptyList<String>(), File(folder.root, "covers").list().orEmpty().toList())
    }

    @Test
    fun `saving an image under the limit keeps all its bytes`() = runTest {
        givenImageOf(1_000)

        val path = storage.save(uri)

        assertEquals(1_000L, File(path).length())
    }

    private fun givenImageOf(size: Long) {
        every { resolver.query(uri, any(), any(), any(), any()) } returns null
        every { resolver.openInputStream(uri) } answers { ZeroStream(size) }
    }

    private class ZeroStream(private var remaining: Long) : InputStream() {
        override fun read(): Int = if (remaining-- > 0) 0 else -1

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (remaining <= 0) return -1
            val count = minOf(len.toLong(), remaining).toInt()
            b.fill(0, off, off + count)
            remaining -= count
            return count
        }
    }
}
