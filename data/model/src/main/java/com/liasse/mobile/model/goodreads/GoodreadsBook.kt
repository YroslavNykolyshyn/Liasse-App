package com.liasse.mobile.model.goodreads

import java.time.LocalDate

internal data class GoodreadsBook(
    val id: String,
    val title: String,
    val author: String,
    val shelf: GoodreadsShelf,
    val tags: List<String> = emptyList(),
    val rating: Int? = null,
    val pages: Long? = null,
    val dateRead: LocalDate? = null,
    val dateAdded: LocalDate? = null,
    val review: String? = null,
    val privateNotes: String? = null,
)

internal enum class GoodreadsShelf { READ, CURRENTLY_READING, TO_READ }

internal data class GoodreadsExport(
    val books: List<GoodreadsBook>,
    val unreadableRows: Int,
)
