package com.bc.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.bc.database.genre.BookGenreEntity

@Entity(
    tableName = "book",
    foreignKeys = [
        ForeignKey(
            entity = BookGenreEntity::class,
            parentColumns = ["id"],
            childColumns = ["genreId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("genreId")],
)
data class BookEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val author: String,
    val genreId: String? = null,
    val status: String,
    val rating: Float? = null,
    val startedDate: Long? = null,
    val finishedDate: Long? = null,
    val summary: String? = null,
    val note: String? = null,
    val coverPath: String? = null,
    val favorite: Boolean? = null,
    val totalPages: Long? = null,
    val currentPage: Long? = null,
    /** Object name in the Supabase `book-covers` bucket. [coverPath] is only the local copy. */
    val coverObjectPath: String? = null,
    /** Client time of the last local change, epoch milliseconds. */
    val updatedAt: Long = 0,
    /** Set when the book is deleted. The row is kept until the delete is synced. */
    val deletedAt: Long? = null,
    /** True while the row has local changes that are not synced yet. */
    val dirty: Boolean = true,
)