package com.liasse.mobile.model.image

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import javax.inject.Inject

class BookCoverStorage @Inject constructor(
    @ApplicationContext private val context: Context,
    private val encoder: CoverEncoder,
) {
    suspend fun save(uri: Uri): String = withContext(Dispatchers.IO) {
        val file = newCoverFile()
        val picked = File(file.parentFile, "${file.nameWithoutExtension}.picked")

        try {
            context.contentResolver.openInputStream(uri).use { input ->
                requireNotNull(input) { "Unable to open selected image" }

                picked.outputStream().use { output ->
                    if (input.copyAtMost(output, limit = MAX_COVER_BYTES) > MAX_COVER_BYTES) {
                        throw CoverTooLargeException()
                    }
                }
            }
            encoder.encode(picked, file)
        } catch (e: Exception) {
            file.delete()
            throw e
        } finally {
            picked.delete()
        }

        file.name
    }

    suspend fun isTooLarge(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val size = try {
            declaredSize(uri) ?: context.contentResolver.openInputStream(uri)?.use { input ->
                input.countBytes(limit = MAX_COVER_BYTES + 1)
            }
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }
        size != null && size > MAX_COVER_BYTES
    }

    private fun declaredSize(uri: Uri): Long? =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            val column = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (column >= 0 && cursor.moveToFirst() && !cursor.isNull(column)) cursor.getLong(column) else null
        }

    suspend fun saveBytes(bytes: ByteArray): String = withContext(Dispatchers.IO) {
        val file = newCoverFile()
        file.writeBytes(bytes)
        file.name
    }

    fun absolutePath(name: String): String = coverFile(name).path

    suspend fun read(name: String): ByteArray? = withContext(Dispatchers.IO) {
        coverFile(name).takeIf { it.isFile }?.readBytes()
    }

    suspend fun delete(name: String) = withContext(Dispatchers.IO) {
        val file = coverFile(name)

        // Only allow deleting files inside the covers directory.
        val coversDir = coversDir().canonicalFile
        val targetFile = file.canonicalFile

        require(targetFile.parentFile == coversDir) {
            "Cannot delete a file outside the covers directory"
        }

        if (targetFile.exists()) {
            targetFile.delete()
        }
    }

    suspend fun deleteAll() = withContext(Dispatchers.IO) {
        coversDir().deleteRecursively()
    }

    private fun coversDir() = File(context.filesDir, COVERS_DIR)

    private fun coverFile(name: String) = File(coversDir(), coverName(name))

    private fun newCoverFile() = File(coversDir().apply { mkdirs() }, "${UUID.randomUUID()}.jpg")

    companion object {
        const val MAX_COVER_BYTES = 10L * 1024 * 1024
        private const val COVERS_DIR = "covers"
    }
}

fun coverName(path: String): String = File(path).name

class CoverTooLargeException : IllegalArgumentException("The cover is larger than the upload limit")

private fun InputStream.copyAtMost(
    output: OutputStream,
    limit: Long,
): Long {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var copied = 0L
    while (copied <= limit) {
        val read = read(buffer)
        if (read < 0) break
        output.write(buffer, 0, read)
        copied += read
    }
    return copied
}

private fun InputStream.countBytes(limit: Long): Long {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var counted = 0L
    while (counted < limit) {
        val read = read(buffer)
        if (read < 0) break
        counted += read
    }
    return counted
}
