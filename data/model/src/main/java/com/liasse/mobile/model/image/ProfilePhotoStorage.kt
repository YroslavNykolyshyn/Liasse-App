package com.liasse.mobile.model.image

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject

class ProfilePhotoStorage @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    suspend fun save(uri: Uri): String = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, PROFILE_DIR).apply { mkdirs() }
        val file = File(dir, "${UUID.randomUUID()}.jpg")

        context.contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "Unable to open selected image" }
            file.outputStream().use { output -> input.copyTo(output) }
        }

        file.absolutePath
    }

    suspend fun deleteAll() = withContext(Dispatchers.IO) {
        File(context.filesDir, PROFILE_DIR).deleteRecursively()
    }

    private companion object {
        const val PROFILE_DIR = "profile"
    }
}
