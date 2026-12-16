package com.bc.database.genre

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "book_genres",
    indices = [Index(value = ["name"], unique = true)],
)
data class BookGenreEntity(
    @PrimaryKey val id: String,
    val name: String,
    val isCustom: Boolean = false,
    /** Client time of the last local change, epoch milliseconds. */
    val updatedAt: Long = 0,
    /**
     * Set when the genre is deleted. The row, and so its name, is kept until the delete is
     * synced; adding a genre with the same name brings the row back.
     */
    val deletedAt: Long? = null,
    /** True while the row has local changes that are not synced yet. */
    val dirty: Boolean = true,
)