package com.liasse.mobile.model.repository.isbn

import com.liasse.mobile.model.isbn.Isbn
import com.liasse.mobile.model.isbn.IsbnBook

interface IIsbnBookRepository {
    suspend fun findByIsbn(isbn: Isbn): Result<List<IsbnBook>>
}
