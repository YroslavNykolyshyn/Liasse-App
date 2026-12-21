package com.liasse.mobile.sync

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.liasse.mobile.R
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.core.theme.AppTheme.colors
import com.liasse.mobile.core.theme.MaterialAppTheme
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.transformLatest
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal val SYNCING_PILL_DELAY: Duration = 2.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal fun Flow<Boolean>.shownAfter(
    wait: Duration,
    libraryHasBooks: Flow<Boolean> = flowOf(true),
): Flow<Boolean> = distinctUntilChanged()
    .transformLatest { running ->
        if (!running) {
            emit(false)
        } else if (libraryHasBooks.first()) {
            delay(wait)
            emit(true)
        } else {
            emit(true)
            libraryHasBooks.first { it }
            emit(false)
        }
    }
    .distinctUntilChanged()

@Composable
fun SyncingPill(
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
    ) {
        Row(
            modifier = Modifier
                .shadow(AppTheme.dimensions.elevationSmall, CircleShape)
                .background(colors.bottomBarBackground, CircleShape)
                .padding(horizontal = AppTheme.dimensions.paddingMedium, vertical = AppTheme.dimensions.paddingSmall)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(AppTheme.dimensions.iconSizeMini),
                color = colors.primary,
                strokeWidth = AppTheme.dimensions.borderWidthThick,
            )
            Spacer(Modifier.width(AppTheme.dimensions.paddingSmall))
            Text(
                text = stringResource(R.string.sync_in_progress),
                color = colors.primary,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SyncingPillPreview() {
    MaterialAppTheme {
        SyncingPill(visible = true, modifier = Modifier.padding(AppTheme.dimensions.paddingMedium))
    }
}
