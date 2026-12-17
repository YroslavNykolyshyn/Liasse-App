package com.liasse.mobile.model.isbn

data class IsbnBook(
    val id: String,
    val title: String,
    val authors: List<String>,
    val publisher: String?,
    val publishedYear: Int?,
    val isbn13: String?,
    val isbn10: String?,
    val coverUrl: String?,
    val pageCount: Long?,
    val source: IsbnBookSource,
)

enum class IsbnBookSource {
    GOOGLE_BOOKS,
    OPEN_LIBRARY,
}
