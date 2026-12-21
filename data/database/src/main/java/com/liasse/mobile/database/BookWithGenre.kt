package com.liasse.mobile.database

import androidx.room.Embedded
import androidx.room.Relation
import com.liasse.mobile.database.genre.BookGenreEntity

data class BookWithGenre(
    @Embedded val book: BookEntity,

    @Relation(
        parentColumn = "genreId",
        entityColumn = "id",
    )
    val genre: BookGenreEntity?,
)
