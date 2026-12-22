package com.liasse.mobile.core.utils

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.liasse.mobile.core.R
import com.liasse.mobile.model.BookGenre
import com.liasse.mobile.model.BookGenres

@Composable
fun BookGenre.localizedName(): String = when (id) {
    BookGenres.FICTION -> R.string.genre_fiction
    BookGenres.FANTASY -> R.string.genre_fantasy
    BookGenres.SCIENCE_FICTION -> R.string.genre_science_fiction
    BookGenres.MYSTERY -> R.string.genre_mystery
    BookGenres.THRILLER -> R.string.genre_thriller
    BookGenres.ROMANCE -> R.string.genre_romance
    BookGenres.HORROR -> R.string.genre_horror
    BookGenres.HISTORY -> R.string.genre_history
    BookGenres.BIOGRAPHY -> R.string.genre_biography
    BookGenres.SELF_HELP -> R.string.genre_self_help
    else -> null
}?.takeUnless { isCustom }?.let { stringResource(it) } ?: name
