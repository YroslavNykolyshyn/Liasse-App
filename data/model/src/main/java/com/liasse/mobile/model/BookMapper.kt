package com.liasse.mobile.model

import com.liasse.mobile.database.BookEntity
import com.liasse.mobile.database.BookWithGenre
import com.liasse.mobile.database.genre.BookGenreEntity
import com.liasse.mobile.database.session.ActiveSessionWithBook
import com.liasse.mobile.model.BookGenres.searchTerm
import com.liasse.mobile.model.repository.session.ReadingSession

fun BookWithGenre.toDomain() = book.toDomain(genre = genre?.toDomain())

fun BookEntity.toDomain(genre: BookGenre?) = BookData(
    id = id,
    title = title,
    author = author,
    genre = genre,
    status = ReadingStatus.fromValue(status),
    rating = rating,
    startedDate = startedDate,
    finishedDate = finishedDate,
    summary = summary,
    note = note,
    coverPath = coverPath,
    isFavorite = favorite ?: false,
    totalPages = totalPages,
    currentPage = currentPage,
)

fun BookData.toEntity() = BookEntity(
    id = id,
    title = title,
    author = author,
    genreId = genre?.id,
    status = status.value,
    rating = rating,
    startedDate = startedDate,
    finishedDate = finishedDate,
    summary = summary,
    note = note,
    coverPath = coverPath,
    favorite = isFavorite,
    totalPages = totalPages,
    currentPage = currentPage,
)

fun BookGenreEntity.toDomain() = BookGenre(
    id = id,
    name = name,
    isCustom = isCustom,
)

fun BookGenre.toEntity() = BookGenreEntity(
    id = id,
    name = name,
    isCustom = isCustom,
)

fun RecommendedBook.toBookData(
    status: ReadingStatus,
    selectedGenres: List<BookGenre>,
) = BookData(
    id = id,
    title = title,
    author = author,
    genre = pickGenre(selectedGenres),
    status = status,
    coverPath = null,
    totalPages = pageCount,
)

fun ActiveSessionWithBook.toDomain() = ReadingSession(
    id = session.id,
    book = book.toDomain(),
    startedAt = session.startedAt,
    startPage = session.startPage,
)

private fun RecommendedBook.pickGenre(selected: List<BookGenre>): BookGenre? {
    val specificFirst = selected.sortedBy { it.id == BookGenres.FICTION }
    return specificFirst.firstOrNull { g -> genres.any { it.contains(g.searchTerm, ignoreCase = true) } }
        ?: specificFirst.firstOrNull()
}