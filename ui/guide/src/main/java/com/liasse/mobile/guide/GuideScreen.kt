package com.liasse.mobile.guide

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.core.theme.AppTheme.colors
import com.liasse.mobile.core.theme.DMSerifDisplay
import com.liasse.mobile.core.theme.MaterialAppTheme
import com.liasse.mobile.core.widgets.AppActionButton
import com.liasse.mobile.core.widgets.AppReadingProgressSlider
import com.liasse.mobile.core.widgets.ButtonStyle
import kotlinx.coroutines.launch
import com.liasse.mobile.core.R as CoreR

@Composable
fun GuideScreen(
    onAction: (GuideUIAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val steps = GuideStep.entries
    val pagerState = rememberPagerState { steps.size }
    val scope = rememberCoroutineScope()
    val isLastStep = pagerState.currentPage == steps.lastIndex

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(vertical = AppTheme.dimensions.paddingMedium),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingMedium),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = AppTheme.dimensions.minTouchTarget)
                .padding(horizontal = AppTheme.dimensions.paddingMedium),
            contentAlignment = Alignment.CenterEnd,
        ) {
            if (!isLastStep) {
                TextButton(onClick = { onAction(GuideUIAction.OnClose) }) {
                    Text(
                        text = stringResource(R.string.guide_skip),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primary,
                    )
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) { page ->
            GuideStepContent(
                step = steps[page],
                onOpenDestination = { onAction(GuideUIAction.OnOpenDestination(it.destination)) },
            )
        }

        GuideProgress(current = pagerState.currentPage, total = steps.size)

        AppActionButton(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppTheme.dimensions.paddingBig),
            text = stringResource(if (isLastStep) R.string.guide_finish else R.string.guide_next),
            onClick = {
                if (isLastStep) {
                    onAction(GuideUIAction.OnClose)
                } else {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                }
            },
        )
    }
}

@Composable
private fun GuideStepContent(
    step: GuideStep,
    onOpenDestination: (GuideLink) -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppTheme.dimensions.paddingLarge),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingBig),
        ) {
            Box(
                modifier = Modifier
                    .size(AppTheme.dimensions.addBookIconBoxSize)
                    .clip(CircleShape)
                    .background(colors.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = step.icon(),
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(AppTheme.dimensions.iconSizeLarge),
                )
            }

            Text(
                text = stringResource(step.title),
                style = MaterialTheme.typography.headlineLarge.copy(fontFamily = DMSerifDisplay),
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
            )

            Text(
                text = stringResource(step.description),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )

            when (step) {
                GuideStep.BookInProgress -> ProgressSliderDemo()
                GuideStep.ReadingStats -> ReadingCalendarDemo()
                else -> Unit
            }

            step.link?.let { link ->
                AppActionButton(
                    text = stringResource(link.label),
                    style = ButtonStyle.White,
                    onClick = { onOpenDestination(link) },
                )
            }
        }
    }
}

@Composable
private fun ProgressSliderDemo() {
    val sliderState = rememberSliderState(
        value = DEMO_CURRENT_PAGE,
        trackRange = 0f..DEMO_TOTAL_PAGES.toFloat(),
    )

    AppReadingProgressSlider(
        state = sliderState,
        totalPages = DEMO_TOTAL_PAGES,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppTheme.dimensions.cornerRadiusExtraLarge))
            .background(colors.surfaceVariant)
            .padding(AppTheme.dimensions.paddingExtraMedium),
    )
}

@Composable
private fun GuideProgress(
    current: Int,
    total: Int,
) {
    val progress = stringResource(R.string.guide_progress, current + 1, total)

    Row(
        modifier = Modifier.semantics { contentDescription = progress },
        horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingSmall),
    ) {
        repeat(total) { index ->
            Box(
                modifier = Modifier
                    .size(AppTheme.dimensions.statusDotSize)
                    .clip(CircleShape)
                    .background(if (index == current) colors.primary else colors.accent),
            )
        }
    }
}

@Composable
private fun GuideStep.icon(): ImageVector = when (this) {
    GuideStep.Welcome -> Icons.AutoMirrored.Outlined.MenuBook
    GuideStep.BookInProgress -> Icons.Outlined.AutoStories
    GuideStep.BookToRead -> Icons.Outlined.BookmarkAdd
    GuideStep.LibraryBook -> ImageVector.vectorResource(CoreR.drawable.ic_library)
    GuideStep.ReadingStats -> Icons.Outlined.BarChart
    GuideStep.Appearance -> Icons.Outlined.Palette
    GuideStep.GoogleSignIn -> Icons.Outlined.CloudSync
    GuideStep.Game -> Icons.Outlined.SportsEsports
}

@Preview(showBackground = true)
@Composable
private fun GuideScreenPreview() {
    MaterialAppTheme {
        GuideScreen(onAction = {})
    }
}

private const val DEMO_CURRENT_PAGE = 96f
private const val DEMO_TOTAL_PAGES = 320L
