package com.liasse.mobile.widget.books

import com.liasse.mobile.model.ReadingStatus
import com.liasse.mobile.model.repository.IBookRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject

class BooksWidgetSource @Inject constructor(
    private val bookRepository: IBookRepository,
) {
    fun observe(): Flow<BooksWidgetState> = combine(
        bookRepository.observeBooks(ReadingStatus.READING),
        bookRepository.observeBooks(ReadingStatus.TO_READ),
    ) { reading, toRead ->
        BooksWidgetState(
            current = reading.firstOrNull()?.toWidgetBook(),
            shelf = toRead.take(MAX_SHELF_BOOKS).map { it.toWidgetBook() },
            shelfCount = toRead.size,
        )
    }.distinctUntilChanged()

    internal companion object {
        const val MAX_SHELF_BOOKS = 10
    }
}
