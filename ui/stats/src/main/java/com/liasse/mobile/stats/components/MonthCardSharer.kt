package com.liasse.mobile.stats.components

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.time.YearMonth

internal object MonthCardSharer {
    suspend fun save(
        context: Context,
        bitmap: Bitmap,
        month: YearMonth,
    ): Uri = withContext(Dispatchers.IO) {
        val directory = File(context.cacheDir, DIRECTORY).apply { mkdirs() }
        val file = File(directory, "liasse-$month.png")
        val isSaved = file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
        if (!isSaved) throw IOException("Could not encode the month card")
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun share(
        context: Context,
        uri: Uri,
    ) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = MIME_TYPE
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(null, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private const val DIRECTORY = "shared"
    private const val MIME_TYPE = "image/png"
    private const val PNG_QUALITY = 100
}
