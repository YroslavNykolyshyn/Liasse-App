package com.liasse.mobile.home.di

import com.liasse.mobile.core.navigation.AddBookInProgress
import com.liasse.mobile.core.navigation.AddBookInProgressFromCover
import com.liasse.mobile.core.navigation.AddBookToRead
import com.liasse.mobile.core.navigation.AddBookToReadFromCover
import com.liasse.mobile.core.navigation.EditBookInProgress
import com.liasse.mobile.core.navigation.EditBookToRead
import com.liasse.mobile.core.navigation.EntryProviderInstaller
import com.liasse.mobile.core.navigation.FinishBook
import com.liasse.mobile.core.navigation.Home
import com.liasse.mobile.core.navigation.ViewAllToReadBooks
import com.liasse.mobile.home.HomeRouter
import com.liasse.mobile.home.book_in_progress.add.BookInProgressRouter
import com.liasse.mobile.home.book_in_progress.finish.FinishBookRouter
import com.liasse.mobile.home.book_to_read.BookToReadRouter
import com.liasse.mobile.home.book_to_read.list.BookToReadListRouter
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
class HomeUIModule {
    @IntoSet
    @Provides
    fun provideEntryProviderInstaller(): EntryProviderInstaller = {
        entry<Home> {
            HomeRouter()
        }
        entry<AddBookInProgress> {
            BookInProgressRouter()
        }
        entry<AddBookInProgressFromCover> { data ->
            BookInProgressRouter(title = data.title, author = data.author)
        }
        entry<EditBookInProgress> { data ->
            BookInProgressRouter(bookId = data.bookId)
        }
        entry<FinishBook> { data ->
            FinishBookRouter(data)
        }
        entry<AddBookToRead> {
            BookToReadRouter()
        }
        entry<AddBookToReadFromCover> { data ->
            BookToReadRouter(title = data.title, author = data.author)
        }
        entry<EditBookToRead> { data ->
            BookToReadRouter(bookId = data.bookId)
        }
        entry<ViewAllToReadBooks> {
            BookToReadListRouter()
        }
    }
}
