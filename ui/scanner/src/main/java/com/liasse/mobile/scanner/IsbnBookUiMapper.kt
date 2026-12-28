package com.liasse.mobile.scanner

import com.liasse.mobile.model.isbn.Isbn
import com.liasse.mobile.model.isbn.IsbnBook
import com.liasse.mobile.model.isbn.IsbnValidation

internal object IsbnBookUiMapper {
    fun toUiModel(
        book: IsbnBook,
        scanned: Isbn?,
    ): IsbnBookUiModel = IsbnBookUiModel(
        id = book.id,
        title = book.title,
        authors = book.authors.joinToString(", ").ifBlank { null },
        publisher = book.publisher,
        publishedYear = book.publishedYear?.toString(),
        isbn = book.isbn13 ?: book.isbn10 ?: scanned?.isbn13,
        coverUrl = book.coverUrl,
        pageCount = book.pageCount?.toString(),
    )

    fun toScanHint(validation: IsbnValidation): ScanHint? = when (validation) {
        is IsbnValidation.Valid -> null

        IsbnValidation.InvalidChecksum -> ScanHint.INVALID_CHECKSUM

        IsbnValidation.NotAnIsbn,
        IsbnValidation.InvalidFormat,
        -> ScanHint.NOT_AN_ISBN
    }

    fun toInputError(validation: IsbnValidation): IsbnInputError? = when (validation) {
        is IsbnValidation.Valid -> null
        IsbnValidation.InvalidChecksum -> IsbnInputError.INVALID_CHECKSUM
        IsbnValidation.NotAnIsbn -> IsbnInputError.NOT_AN_ISBN
        IsbnValidation.InvalidFormat -> IsbnInputError.INVALID_FORMAT
    }
}
