package com.liasse.mobile.model.repository.session

import com.liasse.mobile.model.BookData

data class ReadingSession(
    val id: String,
    val book: BookData,
    val startedAt: Long,
    val startPage: Long,
) {
    val pagesRead: Long
        get() = ((book.currentPage ?: 0L) - startPage).coerceAtLeast(0L)
}

data class ReadingSessionSummary(
    val bookId: String,
    val bookTitle: String,
    val startPage: Long,
    val endPage: Long,
    val startedAt: Long,
    val endedAt: Long,
) {
    val pagesRead: Long get() = (endPage - startPage).coerceAtLeast(0L)
    val durationMillis: Long get() = (endedAt - startedAt).coerceAtLeast(0L)
}
