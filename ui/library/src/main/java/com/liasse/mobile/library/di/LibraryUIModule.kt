package com.liasse.mobile.library.di

import com.liasse.mobile.core.navigation.AddLibraryBook
import com.liasse.mobile.core.navigation.AddLibraryBookFromCover
import com.liasse.mobile.core.navigation.EditLibraryBook
import com.liasse.mobile.core.navigation.EntryProviderInstaller
import com.liasse.mobile.core.navigation.Library
import com.liasse.mobile.library.add.AddBookRouter
import com.liasse.mobile.library.edit.EditLibraryBookRouter
import com.liasse.mobile.library.list.LibraryRouter
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
class LibraryUIModule {
    @IntoSet
    @Provides
    fun provideEntryProviderInstaller(): EntryProviderInstaller = {
        entry<Library> {
            LibraryRouter()
        }
        entry<AddLibraryBook> {
            AddBookRouter()
        }
        entry<AddLibraryBookFromCover> { data ->
            AddBookRouter(title = data.title, author = data.author)
        }
        entry<EditLibraryBook> { data ->
            EditLibraryBookRouter(data = data)
        }
    }
}
