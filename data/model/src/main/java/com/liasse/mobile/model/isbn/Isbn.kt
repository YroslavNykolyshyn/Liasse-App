package com.liasse.mobile.model.isbn

@JvmInline
value class Isbn internal constructor(
    val isbn13: String,
) {
    val isbn10: String?
        get() = IsbnValidator.toIsbn10(isbn13)
}
