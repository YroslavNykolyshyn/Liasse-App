package com.liasse.mobile.api.cloud.sync

import com.liasse.mobile.api.di.SupabaseModule
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteRowsJsonTest {
    private val json = SupabaseModule.cloudJson

    @Test
    fun book_isSentWithSnakeCaseColumnsAndExplicitNulls() {
        val encoded = encode(book())

        assertEquals("Dune", encoded["title"]?.jsonPrimitive?.content)
        assertEquals("1000", encoded["client_updated_at"]?.jsonPrimitive?.content)
        assertEquals(JsonNull, encoded["genre_id"])
        assertEquals(JsonNull, encoded["deleted_at"])
        assertTrue("favorite" in encoded)
    }

    @Test
    fun serverOnlyColumns_areNotSent() {
        val encoded = encode(book())

        assertFalse("updated_at" in encoded)
        assertFalse("user_id" in encoded)
    }

    @Test
    fun serverRow_isReadIgnoringUnknownColumns() {
        val row =
            """
            {"user_id":"u1","id":"g1","name":"Poetry","is_custom":true,
             "client_updated_at":5,"deleted_at":null,
             "created_at":"2026-12-16T19:00:00+00:00","updated_at":"2026-12-16T19:40:02.387496+00:00"}
            """.trimIndent()

        val genre = json.decodeFromString<RemoteGenre>(row)

        assertEquals(
            RemoteGenre("g1", "Poetry", true, 5, null, "2026-12-16T19:40:02.387496+00:00"),
            genre,
        )
    }

    private fun encode(book: RemoteBook): JsonObject =
        json.encodeToJsonElement(RemoteBook.serializer(), book).jsonObject

    private fun book() = RemoteBook(
        id = "OL1W",
        title = "Dune",
        author = "Frank Herbert",
        genreId = null,
        status = "to_read",
        rating = null,
        startedDate = null,
        finishedDate = null,
        summary = null,
        note = null,
        coverObjectPath = null,
        favorite = false,
        totalPages = null,
        currentPage = null,
        clientUpdatedAt = 1000,
        deletedAt = null,
    )
}
