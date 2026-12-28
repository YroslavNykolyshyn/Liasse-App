package com.liasse.mobile.model.image

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import java.io.File
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.roundToInt

class CoverEncoder @Inject constructor() {
    fun encode(
        source: File,
        target: File,
        maxSide: Int = MAX_COVER_SIDE,
    ) {
        val decoded = ImageDecoder.decodeBitmap(ImageDecoder.createSource(source)) { decoder, info, _ ->
            val (width, height) = coverSize(info.size.width, info.size.height, maxSide)
            decoder.setTargetSize(width, height)
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        val opaque = Bitmap.createBitmap(decoded.width, decoded.height, Bitmap.Config.ARGB_8888)
        Canvas(opaque).apply {
            drawColor(Color.WHITE)
            drawBitmap(decoded, 0f, 0f, null)
        }
        decoded.recycle()
        try {
            target.outputStream().use { output ->
                check(opaque.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)) {
                    "Unable to encode the cover"
                }
            }
        } finally {
            opaque.recycle()
        }
    }

    companion object {
        const val MAX_COVER_SIDE = 1600
        private const val JPEG_QUALITY = 85
    }
}

internal fun coverSize(
    width: Int,
    height: Int,
    maxSide: Int = CoverEncoder.MAX_COVER_SIDE,
): Pair<Int, Int> {
    val longSide = max(width, height)
    if (longSide <= maxSide) return width to height
    val scale = maxSide.toDouble() / longSide
    return max(1, (width * scale).roundToInt()) to max(1, (height * scale).roundToInt())
}
