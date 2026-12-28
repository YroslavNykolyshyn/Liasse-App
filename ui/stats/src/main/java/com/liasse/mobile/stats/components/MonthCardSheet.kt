package com.liasse.mobile.stats.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.core.theme.DMSerifDisplay
import com.liasse.mobile.core.utils.launchCatching
import com.liasse.mobile.core.widgets.AppActionButton
import com.liasse.mobile.stats.MonthCardStyle
import com.liasse.mobile.stats.MonthCardUi
import com.liasse.mobile.stats.R
import kotlinx.coroutines.Job
import kotlin.math.roundToInt

private const val EXPORT_DENSITY = 2f
private const val EXPORT_WIDTH = 1080
private const val EXPORT_HEIGHT = 1920
private val PreviewMaxHeight = 440.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthCardSheet(
    card: MonthCardUi,
    @StringRes error: Int?,
    onToggleTitles: () -> Unit,
    onShareFailed: (Exception) -> Unit,
    onDismiss: () -> Unit,
) {
    val dimensions = AppTheme.dimensions
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val exportLayer = rememberGraphicsLayer()
    var shareJob by remember { mutableStateOf<Job?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = AppTheme.colors.surfaceVariant,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = dimensions.paddingBig,
                    end = dimensions.paddingBig,
                    bottom = dimensions.paddingBig,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(dimensions.paddingMedium),
        ) {
            Text(
                text = stringResource(R.string.stats_card_title),
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = DMSerifDisplay),
                color = AppTheme.colors.textPrimary,
            )
            MonthCardPreview(card = card, exportLayer = exportLayer)
            if (card.style == MonthCardStyle.SHELF) {
                HideTitlesRow(isHidden = card.areTitlesHidden, onToggle = onToggleTitles)
            }
            if (error != null) {
                Text(
                    text = stringResource(error),
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.colors.errorColor,
                )
            }
            AppActionButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(R.string.stats_card_share),
                icon = Icons.Outlined.Share,
                onClick = {
                    if (shareJob?.isActive != true) {
                        shareJob = scope.launchCatching(onError = onShareFailed) {
                            val bitmap = exportLayer.toImageBitmap().asAndroidBitmap()
                            val uri = MonthCardSharer.save(context, bitmap, card.month)
                            MonthCardSharer.share(context, uri)
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun MonthCardPreview(
    card: MonthCardUi,
    exportLayer: GraphicsLayer,
) {
    Box(
        modifier = Modifier
            .heightIn(max = PreviewMaxHeight)
            .clip(RoundedCornerShape(AppTheme.dimensions.cornerRadiusMedium)),
    ) {
        CompositionLocalProvider(LocalDensity provides Density(density = EXPORT_DENSITY, fontScale = 1f)) {
            MonthCard(
                card = card,
                modifier = Modifier
                    .scaleToFit(EXPORT_WIDTH, EXPORT_HEIGHT)
                    .drawWithContent {
                        exportLayer.record { this@drawWithContent.drawContent() }
                        drawLayer(exportLayer)
                    },
            )
        }
    }
}

@Composable
private fun HideTitlesRow(
    isHidden: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = AppTheme.dimensions.minTouchTarget)
            .toggleable(value = isHidden, role = Role.Switch, onValueChange = { onToggle() }),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.stats_card_hide_titles),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = AppTheme.colors.textPrimary,
        )
        Switch(checked = isHidden, onCheckedChange = null)
    }
}

private fun Modifier.scaleToFit(
    width: Int,
    height: Int,
): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(Constraints.fixed(width, height))
    val scale = minOf(
        constraints.maxWidth.toFloat() / width,
        constraints.maxHeight.toFloat() / height,
    )
    layout((width * scale).roundToInt(), (height * scale).roundToInt()) {
        placeable.placeWithLayer(0, 0) {
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0f, 0f)
        }
    }
}
