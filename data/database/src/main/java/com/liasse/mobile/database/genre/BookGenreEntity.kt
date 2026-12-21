package com.liasse.mobile.database.genre

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "book_genres",
    indices = [Index(value = ["name"], unique = true)],
)
data class BookGenreEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
    val isCustom: Boolean = false,
    val updatedAt: Long = 0,
    val deletedAt: Long? = null,
    val dirty: Boolean = true,
    val syncAttempts: Int = 0,
    val syncError: String? = null,
    val rejectedVersion: Long? = null,
    val nextSyncAt: Long? = null,
)
