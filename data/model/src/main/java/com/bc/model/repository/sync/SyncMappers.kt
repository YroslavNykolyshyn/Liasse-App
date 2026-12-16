package com.bc.model.repository.sync

import com.bc.api.cloud.sync.RemoteBook
import com.bc.api.cloud.sync.RemoteGenre
import com.bc.api.cloud.sync.RemoteReadingSession
import com.bc.database.BookEntity
import com.bc.database.genre.BookGenreEntity
import com.bc.database.session.ReadingSessionEntity
import java.time.Instant
import java.time.OffsetDateTime

fun BookGenreEntity.toRemote() = RemoteGenre(
    id = id,
    name = name,
    isCustom = isCustom,
    clientUpdatedAt = updatedAt,
    deletedAt = deletedAt?.toTimestamp(),
)

fun RemoteGenre.toEntity() = BookGenreEntity(
    id = id,
    name = name,
    isCustom = isCustom,
    updatedAt = clientUpdatedAt,
    deletedAt = deletedAt?.toEpochMillis(),
    dirty = false,
)

fun BookEntity.toRemote() = RemoteBook(
    id = id,
    title = title,
    author = author,
    genreId = genreId,
    status = status,
    rating = rating,
    startedDate = startedDate,
    finishedDate = finishedDate,
    summary = summary,
    note = note,
    coverObjectPath = coverObjectPath,
    favorite = favorite ?: false,
    totalPages = totalPages,
    currentPage = currentPage,
    clientUpdatedAt = updatedAt,
    deletedAt = deletedAt?.toTimestamp(),
)

fun RemoteBook.toEntity(localCoverPath: String?) = BookEntity(
    id = id,
    title = title,
    author = author,
    genreId = genreId,
    status = status,
    rating = rating,
    startedDate = startedDate,
    finishedDate = finishedDate,
    summary = summary,
    note = note,
    coverPath = localCoverPath,
    favorite = favorite,
    totalPages = totalPages,
    currentPage = currentPage,
    coverObjectPath = coverObjectPath,
    updatedAt = clientUpdatedAt,
    deletedAt = deletedAt?.toEpochMillis(),
    dirty = false,
)

fun ReadingSessionEntity.toRemote() = RemoteReadingSession(
    id = id,
    bookId = bookId,
    startedAt = startedAt,
    endedAt = endedAt,
    startPage = startPage,
    endPage = endPage,
    clientUpdatedAt = updatedAt,
    deletedAt = deletedAt?.toTimestamp(),
)

fun RemoteReadingSession.toEntity() = ReadingSessionEntity(
    id = id,
    bookId = bookId,
    startedAt = startedAt,
    endedAt = endedAt,
    startPage = startPage,
    endPage = endPage,
    updatedAt = clientUpdatedAt,
    deletedAt = deletedAt?.toEpochMillis(),
    dirty = false,
)

internal fun Long.toTimestamp(): String = Instant.ofEpochMilli(this).toString()

internal fun String.toEpochMillis(): Long = OffsetDateTime.parse(this).toInstant().toEpochMilli()
