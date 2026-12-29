package com.liasse.mobile.widget

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.math.max

class WidgetCoverLoader @Inject constructor() {
    suspend fun loadCover(path: String?): Bitmap? = withContext(Dispatchers.IO) {
        path?.let { render(it, CoverStyle.COVER) }
    }

    suspend fun loadDayCovers(paths: Set<String>): Map<String, Bitmap> = withContext(Dispatchers.IO) {
        paths.mapNotNull { path -> render(path, CoverStyle.DAY)?.let { path to it } }.toMap()
    }

    private fun render(
        path: String,
        style: CoverStyle,
    ): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        val options = BitmapFactory.Options().apply {
            inSampleSize = coverSampleSize(bounds.outWidth, style.width)
        }
        val source = BitmapFactory.decodeFile(path, options) ?: return null

        val scale = max(style.width.toFloat() / source.width, style.height.toFloat() / source.height)
        val matrix = Matrix().apply {
            setScale(scale, scale)
            postTranslate((style.width - source.width * scale) / 2, (style.height - source.height * scale) / 2)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            shader = BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { setLocalMatrix(matrix) }
        }
        val result = createBitmap(style.width, style.height)
        val canvas = Canvas(result)
        canvas.drawRoundRect(style, paint)
        if (style.isDimmed) {
            canvas.drawRoundRect(style, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = DIM_COLOR.toColorInt() })
        }
        return result
    }

    private fun Canvas.drawRoundRect(
        style: CoverStyle,
        paint: Paint,
    ) = drawRoundRect(0f, 0f, style.width.toFloat(), style.height.toFloat(), style.radius, style.radius, paint)

    private enum class CoverStyle(
        val width: Int,
        val height: Int,
        val radius: Float,
        val isDimmed: Boolean,
    ) {
        COVER(width = 240, height = 360, radius = 20f, isDimmed = false),
        DAY(width = 96, height = 96, radius = 26f, isDimmed = true),
    }

    private companion object {
        const val DIM_COLOR = "#73000000"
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
