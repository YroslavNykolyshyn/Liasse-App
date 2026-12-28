package com.liasse.mobile.core.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.liasse.mobile.core.R
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.core.theme.AppTheme.colors
import kotlin.math.roundToInt

@Composable
fun AppReadingProgressSlider(
    state: SliderState,
    totalPages: Long,
    modifier: Modifier = Modifier,
    onProgressChanged: (Long) -> Unit = {},
) {
    val progress = if (totalPages > 0) {
        (state.value / totalPages).coerceIn(0f, 1f)
    } else {
        0f
    }

    val sliderDescription = stringResource(R.string.reading_progress_description)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingExtraSmall),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.reading_progress_pages, state.value.roundToInt(), totalPages),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )

            Text(
                text = stringResource(R.string.reading_progress_percent, (progress * 100).roundToInt()),
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold,
            )
        }

        Slider(
            state = state,
            modifier = Modifier.semantics { contentDescription = sliderDescription },
            enabled = totalPages > 0,
            onValueChange = { value -> state.value = value },
            onValueChangeFinished = { onProgressChanged(state.value.roundToInt().toLong()) },
            colors = SliderDefaults.colors(
                thumbColor = colors.primary,
                activeTrackColor = colors.primary,
                inactiveTrackColor = colors.border,
                activeTickColor = colors.surface,
                inactiveTickColor = colors.border,
            ),
        )
    }
}
