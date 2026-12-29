package com.liasse.mobile.widget.books

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import com.liasse.mobile.widget.WidgetColors
import com.liasse.mobile.widget.widgetEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class BooksWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val entryPoint = widgetEntryPoint(context)
        val coverLoader = entryPoint.coverLoader()
        val themes = entryPoint.themeSource().observe()
        val contents = entryPoint.booksSource().observe().map {
            Content(it, coverLoader.loadCover(it.current?.coverPath))
        }
        val firstTheme = themes.first()
        val firstContent = contents.first()

        provideContent {
            val theme by themes.collectAsState(firstTheme)
            val content by contents.collectAsState(firstContent)
            val colors = remember(theme) { WidgetColors(theme) }

            BooksWidgetContent(state = content.state, cover = content.cover, colors = colors)
        }
    }

    private data class Content(
        val state: BooksWidgetState,
        val cover: Bitmap?,
    )
}

class BooksWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BooksWidget()
}
