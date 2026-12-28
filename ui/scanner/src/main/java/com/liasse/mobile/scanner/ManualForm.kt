package com.liasse.mobile.scanner

import androidx.navigation3.runtime.NavKey
import com.liasse.mobile.core.navigation.AddBookInProgress
import com.liasse.mobile.core.navigation.AddBookInProgressFromCover
import com.liasse.mobile.core.navigation.AddBookToRead
import com.liasse.mobile.core.navigation.AddBookToReadFromCover
import com.liasse.mobile.core.navigation.AddLibraryBook
import com.liasse.mobile.core.navigation.AddLibraryBookFromCover
import com.liasse.mobile.model.ReadingStatus
import com.liasse.mobile.model.cover.CoverText

internal fun manualFormFor(
    status: ReadingStatus,
    cover: CoverText? = null,
): NavKey = when (status) {
    ReadingStatus.READING ->
        cover?.let { AddBookInProgressFromCover(it.title, it.author) } ?: AddBookInProgress

    ReadingStatus.TO_READ ->
        cover?.let { AddBookToReadFromCover(it.title, it.author) } ?: AddBookToRead

    ReadingStatus.ALREADY_READ,
    ReadingStatus.NONE,
    -> cover?.let { AddLibraryBookFromCover(it.title, it.author) } ?: AddLibraryBook
}
