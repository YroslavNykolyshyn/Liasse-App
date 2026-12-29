package com.liasse.mobile.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.updateAll
import com.liasse.mobile.model.di.ApplicationScope
import com.liasse.mobile.sharedapp.logger.ILogger
import com.liasse.mobile.widget.books.BooksWidget
import com.liasse.mobile.widget.books.BooksWidgetSource
import com.liasse.mobile.widget.stats.StatsWidget
import com.liasse.mobile.widget.stats.StatsWidgetSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WidgetUpdater @Inject constructor(
    @ApplicationContext private val context: Context,
    @ApplicationScope private val appScope: CoroutineScope,
    private val themeSource: WidgetThemeSource,
    private val booksSource: BooksWidgetSource,
    private val statsSource: StatsWidgetSource,
    private val logger: ILogger,
) {
    private val started = AtomicBoolean(false)

    fun start() {
        if (!started.compareAndSet(false, true)) return

        updateOnChange(BooksWidget(), booksSource.observe())
        updateOnChange(StatsWidget(), statsSource.observe())
    }

    private fun updateOnChange(
        widget: GlanceAppWidget,
        content: Flow<Any>,
    ) {
        combine(content, themeSource.observe()) { state, theme -> state to theme }
            .onEach { widget.updateAll(context) }
            .catch { logger.e(TAG, "Failed to update ${widget::class.simpleName}", it) }
            .launchIn(appScope)
    }

    private companion object {
        const val TAG = "WidgetUpdater"
    }
}
