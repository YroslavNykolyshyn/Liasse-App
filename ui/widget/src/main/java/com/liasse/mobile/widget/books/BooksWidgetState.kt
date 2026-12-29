package com.liasse.mobile.widget.books

import com.liasse.mobile.model.BookData
import kotlin.math.roundToInt

data class BooksWidgetState(
    val current: WidgetBook?,
)

data class WidgetBook(
    val title: String,
    val author: String,
    val coverPath: String?,
    val currentPage: Long,
    val totalPages: Long,
) {
    val progress: Float
        get() = if (totalPages > 0) (currentPage.toFloat() / totalPages).coerceIn(0f, 1f) else 0f

    val percent: Int
        get() = (progress * 100).roundToInt()
}

internal fun BookData.toWidgetBook() = WidgetBook(
    title = title,
    author = author,
    coverPath = coverPath,
    currentPage = currentPage ?: 0L,
    totalPages = totalPages ?: 0L,
)
