package com.liasse.mobile.widget

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.liasse.mobile.widget.books.BooksWidgetState
import com.liasse.mobile.widget.books.WidgetBook
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class WidgetCoverLoader @Inject constructor() {
    suspend fun load(state: BooksWidgetState): Map<String, Bitmap> = withContext(Dispatchers.IO) {
        (listOfNotNull(state.current) + state.shelf)
            .mapNotNull { book -> decode(book)?.let { book.id to it } }
            .toMap()
    }

    private fun decode(book: WidgetBook): Bitmap? {
        val path = book.coverPath ?: return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        val options = BitmapFactory.Options().apply {
            inSampleSize = coverSampleSize(bounds.outWidth, COVER_WIDTH_PX)
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val decoded = BitmapFactory.decodeFile(path, options) ?: return null
        if (decoded.width <= COVER_WIDTH_PX) return decoded
        val height = (decoded.height * COVER_WIDTH_PX / decoded.width).coerceIn(1, MAX_COVER_HEIGHT_PX)
        return Bitmap.createScaledBitmap(decoded, COVER_WIDTH_PX, height, true)
    }

    private companion object {
        const val COVER_WIDTH_PX = 160
        const val MAX_COVER_HEIGHT_PX = 320
    }
}

internal fun coverSampleSize(
    width: Int,
    targetWidth: Int,
): Int {
    var sample = 1
    while (width / (sample * 2) >= targetWidth) sample *= 2
    return sample
}
