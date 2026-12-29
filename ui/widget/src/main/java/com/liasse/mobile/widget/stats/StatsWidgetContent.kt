package com.liasse.mobile.widget.stats

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.liasse.mobile.widget.R
import com.liasse.mobile.widget.WidgetColors
import com.liasse.mobile.widget.WidgetSurface
import com.liasse.mobile.widget.WidgetTab

@Composable
internal fun StatsWidgetContent(
    state: StatsWidgetState,
    colors: WidgetColors,
) {
    val isWide = LocalSize.current.width >= StatsWidget.WIDE_SIZE.width

    WidgetSurface(colors = colors, tab = WidgetTab.STATS) {
        Row(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatNumber(state.readingDays, R.string.widget_reading_days, colors)
                Spacer(modifier = GlanceModifier.height(4.dp))
                StatNumber(state.booksRead, R.string.widget_books_read, colors)
            }
            if (isWide) {
                Spacer(modifier = GlanceModifier.width(16.dp))
                Column(
                    modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Goal(state.monthlyGoal, R.string.widget_monthly_goal, colors)
                    Spacer(modifier = GlanceModifier.height(12.dp))
                    Goal(state.yearlyGoal, R.string.widget_yearly_goal, colors)
                }
            }
        }
    }
}

@Composable
private fun StatNumber(
    value: Int,
    @StringRes label: Int,
    colors: WidgetColors,
) {
    Text(
        text = value.toString(),
        style = TextStyle(
            color = colors.primary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Serif,
        ),
        maxLines = 1,
    )
    Text(
        text = LocalContext.current.getString(label),
        style = TextStyle(color = colors.textSecondary, fontSize = 11.sp),
        maxLines = 1,
    )
}

@Composable
private fun Goal(
    goal: WidgetGoal?,
    @StringRes label: Int,
    colors: WidgetColors,
) {
    val context = LocalContext.current

    Row(modifier = GlanceModifier.fillMaxWidth()) {
        Text(
            text = context.getString(label),
            modifier = GlanceModifier.defaultWeight(),
            style = TextStyle(color = colors.textPrimary, fontSize = 13.sp),
            maxLines = 1,
        )
        if (goal != null) {
            Text(
                text = context.getString(R.string.widget_goal_progress, goal.current, goal.target),
                style = TextStyle(color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
        }
    }
    Spacer(modifier = GlanceModifier.height(4.dp))
    if (goal == null) {
        Text(
            text = context.getString(R.string.widget_no_goal),
            style = TextStyle(color = colors.textSecondary, fontSize = 12.sp),
            maxLines = 1,
        )
    } else {
        LinearProgressIndicator(
            progress = goal.fraction,
            modifier = GlanceModifier.fillMaxWidth().height(6.dp),
            color = colors.primary,
            backgroundColor = colors.track,
        )
    }
}
