package com.liasse.mobile.widget

import android.content.Context
import android.content.Intent
import androidx.navigation3.runtime.NavKey
import com.liasse.mobile.core.navigation.Home
import com.liasse.mobile.core.navigation.Stats

internal enum class WidgetTab(
    val key: NavKey,
) {
    HOME(Home),
    STATS(Stats),
}

internal fun openTabIntent(
    context: Context,
    tab: WidgetTab,
): Intent = checkNotNull(context.packageManager.getLaunchIntentForPackage(context.packageName))
    .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    .putExtra(EXTRA_TAB, tab.name)

fun Intent.widgetTab(): NavKey? {
    val name = getStringExtra(EXTRA_TAB) ?: return null
    return WidgetTab.entries.firstOrNull { it.name == name }?.key
}

private const val EXTRA_TAB = "com.liasse.mobile.widget.TAB"
