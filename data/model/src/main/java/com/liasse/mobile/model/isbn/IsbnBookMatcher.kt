package com.liasse.mobile.model.isbn

object IsbnBookMatcher {

    fun match(isbn: Isbn, candidates: List<IsbnBook>): List<IsbnBook> =
        candidates
            .filter { it.title.isNotBlank() && it.matchOf(isbn) != Match.NONE }
            .sortedWith(
                compareBy<IsbnBook> { it.matchOf(isbn).ordinal }
                    .thenByDescending { it.completeness() }
            )
            .distinctBy { it.editionKey() }

    private fun IsbnBook.matchOf(isbn: Isbn): Match = when {
        isbn13 == isbn.isbn13 -> Match.EXACT
        isbn10 != null && isbn10 == isbn.isbn10 -> Match.EXACT
        isbn13 == null && isbn10 == null -> Match.UNKNOWN
        else -> Match.NONE
    }

    private fun IsbnBook.editionKey(): String =
        isbn13 ?: isbn10?.let(IsbnValidator::toIsbn13)
            ?: listOf(title, publisher, publishedYear).joinToString("|").lowercase()

    private fun IsbnBook.completeness(): Int = listOf(
        coverUrl != null,
        authors.isNotEmpty(),
        publisher != null,
        publishedYear != null,
        pageCount != null,
    ).count { it }

    private enum class Match { EXACT, UNKNOWN, NONE }
}
