package com.liasse.mobile.model

import com.liasse.mobile.api.apimodels.GoogleVolumeItem

data class RecommendedBook(
    val id: String,
    val title: String,
    val author: String,
    val coverUrl: String?,
    val pageCount: Long,
    val genres: List<String>,
)

private const val MAX_GENRES = 5

fun GoogleVolumeItem.toRecommendedBook(searchedGenre: String): RecommendedBook? {
    val info = volumeInfo ?: return null
    val cleanTitle = info.title?.trim().orEmpty()
    if (cleanTitle.isEmpty()) return null

    return RecommendedBook(
        id = id,
        title = cleanTitle,
        author = info.authors.orEmpty()
            .mapNotNull { it.trim().ifEmpty { null } }
            .take(2)
            .joinToString(", ")
            .ifBlank { "Unknown author" },
        coverUrl = info.imageLinks.toCoverUrl(),
        pageCount = (info.pageCount ?: 0).toLong(),
        genres = (listOf(searchedGenre) + info.categories.orEmpty()).distinct().take(MAX_GENRES),
    )
}
