package com.liasse.mobile.model.repository.session

import kotlinx.coroutines.flow.Flow

interface IReadingSessionRepository {
    val activeSession: Flow<ReadingSession?>

    suspend fun setPage(page: Long)

    suspend fun start(bookId: String)

    suspend fun changePage(delta: Long)

    suspend fun finish(): ReadingSessionSummary?
}
