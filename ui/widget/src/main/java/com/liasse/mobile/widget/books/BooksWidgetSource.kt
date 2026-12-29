package com.liasse.mobile.widget.books

import com.liasse.mobile.model.ReadingStatus
import com.liasse.mobile.model.repository.IBookRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class BooksWidgetSource @Inject constructor(
    private val bookRepository: IBookRepository,
) {
    fun observe(): Flow<BooksWidgetState> = bookRepository.observeBooks(ReadingStatus.READING)
        .map { books -> BooksWidgetState(current = books.firstOrNull()?.toWidgetBook()) }
        .distinctUntilChanged()
}
