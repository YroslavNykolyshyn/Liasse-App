package com.liasse.mobile.stats.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.core.theme.DMSerifDisplay

@Composable
fun StatsOverviewTile(
    value: String,
    label: String,
    caption: String,
    modifier: Modifier = Modifier,
) {
    val dimensions = AppTheme.dimensions
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(dimensions.cornerRadiusExtraLarge))
            .background(AppTheme.colors.surfaceVariant)
            .padding(dimensions.paddingExtraMedium)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(dimensions.paddingTiny),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.displaySmall.copy(fontFamily = DMSerifDisplay),
            color = AppTheme.colors.primary,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = AppTheme.colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = caption,
            style = MaterialTheme.typography.bodySmall,
            color = AppTheme.colors.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
