package com.liasse.mobile.model.repository

import com.liasse.mobile.model.ReadingStatus
import kotlinx.coroutines.flow.firstOrNull

suspend fun IBookRepository.hasBookInProgress(): Boolean =
    (observeBooksCount(ReadingStatus.READING).firstOrNull() ?: 0) > 0
