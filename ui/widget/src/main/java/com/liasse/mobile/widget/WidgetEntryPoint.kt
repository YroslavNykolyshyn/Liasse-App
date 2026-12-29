package com.liasse.mobile.widget

import android.content.Context
import com.liasse.mobile.widget.books.BooksWidgetSource
import com.liasse.mobile.widget.stats.StatsWidgetSource
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface WidgetEntryPoint {
    fun themeSource(): WidgetThemeSource

    fun booksSource(): BooksWidgetSource

    fun coverLoader(): WidgetCoverLoader

    fun statsSource(): StatsWidgetSource
}

internal fun widgetEntryPoint(context: Context): WidgetEntryPoint =
    EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
