package com.liasse.mobile.model.cover

import com.liasse.mobile.model.isbn.IsbnBook

object CoverBookMatcher {
    private const val MIN_TITLE_MATCH = 0.5
    private val WORD_REGEX = Regex("""[\p{L}\p{N}]+""")

    fun match(
        cover: CoverText,
        candidates: List<IsbnBook>,
    ): List<IsbnBook> {
        val titleWords = cover.title.words()
        val authorWords = cover.author.orEmpty().words()
        return candidates
            .distinctBy { it.id }
            .map { it to titleWords.shareIn(it.title.words()) }
            .filter { (_, titleMatch) -> titleMatch >= MIN_TITLE_MATCH }
            .sortedWith(
                compareByDescending<Pair<IsbnBook, Double>> { (_, titleMatch) -> titleMatch }
                    .thenByDescending { (book, _) -> authorWords.shareIn(book.authors.joinToString(" ").words()) },
            )
            .map { (book, _) -> book }
    }

    private fun Set<String>.shareIn(other: Set<String>): Double =
        if (isEmpty()) 0.0 else count { it in other }.toDouble() / size

    private fun String.words(): Set<String> = WORD_REGEX.findAll(lowercase()).mapTo(mutableSetOf()) { it.value }
}
