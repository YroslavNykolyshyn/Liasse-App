package com.liasse.mobile.widget.stats

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import com.liasse.mobile.widget.WidgetColors
import com.liasse.mobile.widget.widgetEntryPoint
import kotlinx.coroutines.flow.first

class StatsWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(COMPACT_SIZE, WIDE_SIZE))

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val entryPoint = widgetEntryPoint(context)
        val themes = entryPoint.themeSource().observe()
        val states = entryPoint.statsSource().observe()
        val firstTheme = themes.first()
        val firstState = states.first()

        provideContent {
            val theme by themes.collectAsState(firstTheme)
            val state by states.collectAsState(firstState)
            val colors = remember(theme) { WidgetColors(theme) }

            StatsWidgetContent(state = state, colors = colors)
        }
    }

    internal companion object {
        val COMPACT_SIZE = DpSize(110.dp, 110.dp)
        val WIDE_SIZE = DpSize(240.dp, 110.dp)
    }
}

class StatsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StatsWidget()
}
