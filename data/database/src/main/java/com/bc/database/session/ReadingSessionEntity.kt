package com.bc.database.session

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.bc.database.BookEntity
import com.bc.database.BookWithGenre

@Entity(
    tableName = "reading_session",
    foreignKeys = [ForeignKey(
        entity = BookEntity::class, parentColumns = ["id"],
        childColumns = ["bookId"], onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("bookId"), Index("endedAt")],
)
data class ReadingSessionEntity(
    @PrimaryKey val id: String,
    val bookId: String,
    val startedAt: Long,
    val endedAt: Long? = null,
    val startPage: Long,
    val endPage: Long? = null,
    /** Client time of the last local change, epoch milliseconds. */
    val updatedAt: Long = 0,
    /** Set when the session's book is deleted. The row is kept until the delete is synced. */
    val deletedAt: Long? = null,
    /** True while the row has local changes that are not synced yet. */
    val dirty: Boolean = true,
)

data class ActiveSessionWithBook(
    @Embedded val session: ReadingSessionEntity,
    @Relation(parentColumn = "bookId", entityColumn = "id", entity = BookEntity::class)
    val book: BookWithGenre,
)