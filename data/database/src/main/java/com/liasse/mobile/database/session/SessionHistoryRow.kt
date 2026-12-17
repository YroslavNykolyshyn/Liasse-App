package com.liasse.mobile.database.session

data class SessionHistoryRow(
    val id: String,
    val bookId: String,
    val startedAt: Long,
    val endedAt: Long?,
    val startPage: Long,
    val endPage: Long,
    val bookTitle: String,
    val bookAuthor: String,
    val bookCoverPath: String?,
)
