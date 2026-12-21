package com.liasse.mobile.stats.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.model.stats.AchievementType
import com.liasse.mobile.stats.AchievementUi
import com.liasse.mobile.stats.R

@Composable
fun AchievementCard(
    achievement: AchievementUi,
    modifier: Modifier = Modifier,
) {
    val dimensions = AppTheme.dimensions
    val colors = AppTheme.colors
    val locale = currentLocale()
    val shape = RoundedCornerShape(dimensions.cornerRadiusLarge)
    val unlocked = achievement.isUnlocked

    val periodLabel = remember(achievement, locale) {
        achievement.month
            ?.format(StatsFormats.monthYear(locale))
            ?.replaceFirstChar { it.titlecase(locale) }
            ?: achievement.year.toString()
    }
    val title = stringResource(
        if (achievement.type == AchievementType.MONTHLY_GOAL) {
            R.string.stats_achievement_monthly_title
        } else {
            R.string.stats_achievement_yearly_title
        },
        periodLabel,
    )
    val status = achievement.unlockedOn?.let { date ->
        stringResource(R.string.stats_achievement_unlocked_on, date.format(StatsFormats.shortDate(locale)))
    } ?: stringResource(R.string.stats_achievement_locked)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (unlocked) colors.surfaceVariant else colors.surface)
            .then(if (unlocked) Modifier else Modifier.border(dimensions.dividerSize, colors.border, shape))
            .padding(dimensions.paddingMedium)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(dimensions.paddingMedium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(dimensions.iconSizeMedium)
                .clip(CircleShape)
                .background(if (unlocked) colors.primary else colors.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (unlocked) Icons.Outlined.EmojiEvents else Icons.Outlined.Lock,
                contentDescription = null,
                tint = if (unlocked) colors.onPrimary else colors.textHint,
                modifier = Modifier.size(dimensions.iconSizeSmall),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (unlocked) colors.textPrimary else colors.textSecondary,
            )
            achievement.target?.let { target ->
                Text(
                    text = pluralStringResource(R.plurals.stats_achievement_description, target, target),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            Text(
                text = status,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (unlocked) FontWeight.SemiBold else FontWeight.Normal,
                color = if (unlocked) colors.primary else colors.textHint,
            )
        }
    }
}
