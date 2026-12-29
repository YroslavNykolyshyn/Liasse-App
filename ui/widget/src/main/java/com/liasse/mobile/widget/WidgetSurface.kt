package com.liasse.mobile.widget

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import kotlin.math.max

internal val WidgetPadding: Dp = 14.dp

@Composable
internal fun widgetFontScale(): Float = max(1f, LocalContext.current.resources.configuration.fontScale)

@Composable
internal fun WidgetSurface(
    colors: WidgetColors,
    tab: WidgetTab,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .widgetBackground(colors)
            .clickable(actionStartActivity(openTabIntent(LocalContext.current, tab)))
            .padding(WidgetPadding),
    ) {
        content()
    }
}

private fun GlanceModifier.widgetBackground(colors: WidgetColors): GlanceModifier =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        background(colors.background).cornerRadius(android.R.dimen.system_app_widget_background_radius)
    } else {
        background(
            imageProvider = ImageProvider(R.drawable.widget_surface),
            colorFilter = ColorFilter.tint(colors.background),
        )
    }
