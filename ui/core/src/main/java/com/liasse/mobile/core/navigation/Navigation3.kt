package com.liasse.mobile.core.navigation

import androidx.navigation3.runtime.NavKey
import com.liasse.mobile.model.ReadingStatus
import kotlinx.serialization.Serializable

@Serializable
data object Home : NavKey

@Serializable
data object AddBookInProgress : NavKey

@Serializable
data class AddBookInProgressFromCover(
    val title: String,
    val author: String?,
) : NavKey

@Serializable
data class EditBookInProgress(
    val bookId: String,
) : NavKey

@Serializable
data object AddBookToRead : NavKey

@Serializable
data class AddBookToReadFromCover(
    val title: String,
    val author: String?,
) : NavKey

@Serializable
data class EditBookToRead(
    val bookId: String,
) : NavKey

@Serializable
data class FinishBook(
    val bookId: String,
) : NavKey

@Serializable
data object ViewAllToReadBooks : NavKey

@Serializable
data class ScanIsbn(
    val status: ReadingStatus,
) : NavKey

@Serializable
data object Library : NavKey

@Serializable
data object AddLibraryBook : NavKey

@Serializable
data class AddLibraryBookFromCover(
    val title: String,
    val author: String?,
) : NavKey

@Serializable
data class EditLibraryBook(
    val id: String,
) : NavKey

@Serializable
data object Stats : NavKey

@Serializable
data object Preferences : NavKey

@Serializable
data object BookFlight : NavKey

@Serializable
data object Guide : NavKey
