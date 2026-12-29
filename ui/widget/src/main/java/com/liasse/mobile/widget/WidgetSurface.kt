package com.liasse.mobile.widget

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding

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
            .background(colors.background)
            .roundedAsWidget()
            .opensTab(tab)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        content()
    }
}

@Composable
internal fun GlanceModifier.opensTab(tab: WidgetTab): GlanceModifier =
    clickable(actionStartActivity(openTabIntent(LocalContext.current, tab)))

private fun GlanceModifier.roundedAsWidget(): GlanceModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    cornerRadius(android.R.dimen.system_app_widget_background_radius)
} else {
    this
}
