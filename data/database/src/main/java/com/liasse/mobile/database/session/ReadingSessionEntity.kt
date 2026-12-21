package com.liasse.mobile.database.session

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.liasse.mobile.database.BookEntity
import com.liasse.mobile.database.BookWithGenre

@Entity(
    tableName = "reading_session",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("bookId"), Index("endedAt"), Index("startedAt")],
)
data class ReadingSessionEntity(
    @PrimaryKey val id: String,
    val bookId: String,
    val startedAt: Long,
    val endedAt: Long? = null,
    val startPage: Long,
    val endPage: Long? = null,
    val updatedAt: Long = 0,
    val deletedAt: Long? = null,
    val dirty: Boolean = true,
    val syncAttempts: Int = 0,
    val syncError: String? = null,
    val rejectedVersion: Long? = null,
    val nextSyncAt: Long? = null,
)

data class ActiveSessionWithBook(
    @Embedded val session: ReadingSessionEntity,
    @Relation(parentColumn = "bookId", entityColumn = "id", entity = BookEntity::class)
    val book: BookWithGenre,
)
