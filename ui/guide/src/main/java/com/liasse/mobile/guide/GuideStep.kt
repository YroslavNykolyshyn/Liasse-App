package com.liasse.mobile.guide

import androidx.annotation.StringRes
import androidx.navigation3.runtime.NavKey
import com.liasse.mobile.core.navigation.AddBookInProgress
import com.liasse.mobile.core.navigation.AddBookToRead
import com.liasse.mobile.core.navigation.AddLibraryBook
import com.liasse.mobile.core.navigation.BookFlight
import com.liasse.mobile.core.navigation.Preferences
import com.liasse.mobile.core.navigation.Stats

enum class GuideStep(
    @StringRes val title: Int,
    @StringRes val description: Int,
    val link: GuideLink? = null,
) {
    Welcome(
        title = R.string.guide_welcome_title,
        description = R.string.guide_welcome_description,
    ),
    BookInProgress(
        title = R.string.guide_in_progress_title,
        description = R.string.guide_in_progress_description,
        link = GuideLink(R.string.guide_in_progress_action, AddBookInProgress),
    ),
    BookToRead(
        title = R.string.guide_to_read_title,
        description = R.string.guide_to_read_description,
        link = GuideLink(R.string.guide_to_read_action, AddBookToRead),
    ),
    LibraryBook(
        title = R.string.guide_library_title,
        description = R.string.guide_library_description,
        link = GuideLink(R.string.guide_library_action, AddLibraryBook),
    ),
    ReadingStats(
        title = R.string.guide_stats_title,
        description = R.string.guide_stats_description,
        link = GuideLink(R.string.guide_stats_action, Stats),
    ),
    Appearance(
        title = R.string.guide_preferences_title,
        description = R.string.guide_preferences_description,
        link = GuideLink(R.string.guide_preferences_action, Preferences),
    ),
    GoogleSignIn(
        title = R.string.guide_google_title,
        description = R.string.guide_google_description,
        link = GuideLink(R.string.guide_google_action, Preferences),
    ),
    Game(
        title = R.string.guide_game_title,
        description = R.string.guide_game_description,
        link = GuideLink(R.string.guide_game_action, BookFlight),
    ),
}

data class GuideLink(
    @StringRes val label: Int,
    val destination: NavKey,
)
