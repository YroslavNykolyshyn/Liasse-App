package com.liasse.mobile.model.image

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.io.InputStream

class BookCoverStorageTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val uri = mockk<Uri>()
    private val resolver = mockk<ContentResolver>()
    private val context = mockk<Context> {
        every { contentResolver } returns resolver
        every { filesDir } answers { folder.root }
    }
    private val encoder = mockk<CoverEncoder> {
        every { encode(any(), any()) } answers { secondArg<File>().writeBytes(ENCODED) }
    }
    private val storage = BookCoverStorage(context, encoder)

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
    fun `saving an image under the limit encodes all its bytes under a bare file name`() = runTest {
        givenImageOf(1_000)
        every { encoder.encode(any(), any()) } answers {
            assertEquals(1_000L, firstArg<File>().length())
            secondArg<File>().writeBytes(ENCODED)
        }

        val name = storage.save(uri)

        assertEquals(File(name).name, name)
        assertTrue(name.endsWith(".jpg"))
        assertArrayEquals(ENCODED, File(storage.absolutePath(name)).readBytes())
        assertEquals(listOf(name), File(folder.root, "covers").list().orEmpty().toList())
    }

    @Test
    fun `a cover name resolves inside the covers folder`() {
        assertEquals(File(folder.root, "covers/a.jpg").path, storage.absolutePath("a.jpg"))
    }

    @Test
    fun `an old full path resolves by its file name inside this covers folder`() = runTest {
        val name = storage.saveBytes(byteArrayOf(7))

        val oldPath = "/data/user/10/com.liasse.mobile/files/covers/$name"

        assertEquals(storage.absolutePath(name), storage.absolutePath(oldPath))
        assertArrayEquals(byteArrayOf(7), storage.read(oldPath))
    }

    @Test
    fun `deleting by name removes only that cover`() = runTest {
        val kept = storage.saveBytes(byteArrayOf(1))
        val deleted = storage.saveBytes(byteArrayOf(2))

        storage.delete(deleted)

        assertEquals(listOf(kept), File(folder.root, "covers").list().orEmpty().toList())
    }

    @Test
    fun `a name that leaves the covers folder cannot be deleted`() = runTest {
        storage.saveBytes(byteArrayOf(1))

        val result = runCatching { storage.delete("..") }

        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        assertTrue(File(folder.root, "covers").exists())
    }

    @Test
    fun `saving an image that cannot be decoded fails and keeps no file`() = runTest {
        givenImageOf(1_000)
        every { encoder.encode(any(), any()) } answers {
            secondArg<File>().writeBytes(ENCODED)
            throw IOException("not an image")
        }

        val result = runCatching { storage.save(uri) }

        assertTrue(result.exceptionOrNull() is IOException)
        assertEquals(emptyList<String>(), File(folder.root, "covers").list().orEmpty().toList())
    }

    private fun givenImageOf(size: Long) {
        every { resolver.query(uri, any(), any(), any(), any()) } returns null
        every { resolver.openInputStream(uri) } answers { ZeroStream(size) }
    }

    private class ZeroStream(
        private var remaining: Long,
    ) : InputStream() {
        override fun read(): Int = if (remaining-- > 0) 0 else -1

        override fun read(
            b: ByteArray,
            off: Int,
            len: Int,
        ): Int {
            if (remaining <= 0) return -1
            val count = minOf(len.toLong(), remaining).toInt()
            b.fill(0, off, off + count)
            remaining -= count
            return count
        }
    }

    private companion object {
        val ENCODED = byteArrayOf(1, 2, 3)
    }
}
