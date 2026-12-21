package com.liasse.mobile.sync

import com.liasse.mobile.database.BookEntity
import com.liasse.mobile.database.genre.BookGenreEntity
import com.liasse.mobile.database.session.ReadingSessionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SyncMappersTest {
    @Test
    fun book_roundTripsThroughRemoteRow() {
        val local = BookEntity(
            id = "OL1W",
            title = "Dune",
            author = "Frank Herbert",
            genreId = "fantasy",
            status = "reading",
            rating = 4.5f,
            startedDate = 10,
            finishedDate = null,
            summary = "Spice",
            note = null,
            coverPath = "/data/covers/a.jpg",
            favorite = true,
            totalPages = 600,
            currentPage = 42,
            coverObjectPath = "user/OL1W/a.jpg",
            updatedAt = 1_700_000_000_123,
            deletedAt = 1_700_000_000_456,
            dirty = true,
        )

        val pulled = local.toRemote().toEntity(localCoverPath = "/data/covers/a.jpg")

        assertEquals(local.copy(dirty = false), pulled)
    }

    @Test
    fun book_withUnsetFavorite_isSentAsNotFavorite() {
        val local = BookEntity(id = "b", title = "T", author = "A", status = "none", favorite = null)

        assertFalse(local.toRemote().favorite)
    }

    @Test
    fun book_localCoverFileIsNeverSent() {
        val remote = BookEntity(id = "b", title = "T", author = "A", status = "none", coverPath = "/x.jpg")
            .toRemote()

        assertEquals(null, remote.coverObjectPath)
    }

    @Test
    fun genre_roundTripsThroughRemoteRow() {
        val local = BookGenreEntity(
            id = "g1",
            name = "Poetry",
            isCustom = true,
            updatedAt = 5,
            deletedAt = 1_700_000_000_000,
            dirty = true,
        )

        assertEquals(local.copy(dirty = false), local.toRemote().toEntity())
    }

    @Test
    fun session_roundTripsThroughRemoteRow() {
        val local = ReadingSessionEntity(
            id = "s1",
            bookId = "OL1W",
            startedAt = 1,
            endedAt = 2,
            startPage = 0,
            endPage = 30,
            updatedAt = 3,
            deletedAt = null,
            dirty = true,
        )

        assertEquals(local.copy(dirty = false), local.toRemote().toEntity())
    }

    @Test
    fun serverTimestamp_isReadWithMicrosecondsAndOffset() {
        assertEquals(1_797_450_002_387L, "2026-12-16T19:40:02.387496+00:00".toEpochMillis())
        assertEquals(1_797_450_002_387L, "2026-12-16T21:40:02.387+02:00".toEpochMillis())
    }

    @Test
    fun deletedAt_isSentAsIsoTimestamp() {
        assertEquals("2026-12-16T19:40:02.387Z", 1_797_450_002_387L.toTimestamp())
    }
}
