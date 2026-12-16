package com.liasse.mobile.bookcritic.nav3.bottom_nav

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import com.liasse.mobile.core.navigation.Library
import com.liasse.mobile.core.theme.AppTheme.colors
import com.liasse.mobile.core.theme.MaterialAppTheme
import com.liasse.mobile.core.utils.LocalBottomBarInsets
import kotlin.math.abs

@Composable
fun BottomBarNavigation(
    selectedDestination: NavKey?,
    onDestinationClick: (NavKey) -> Unit,
) {
    val insets = LocalBottomBarInsets.current
    val density = LocalDensity.current

    // When the bar leaves composition (a screen without it), stop reserving space.
    DisposableEffect(insets) {
        onDispose { insets.reset() }
    }

    HorizontalFloatingToolbar(
        expanded = true,
        modifier = Modifier.onGloballyPositioned { coordinates ->
            val rootHeight = coordinates.findRootCoordinates().size.height
            val coveredPx = rootHeight - coordinates.positionInRoot().y
            insets.update(with(density) { coveredPx.toDp() })
        },
        colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
            toolbarContainerColor = colors.bottomBarBackground,
            toolbarContentColor = colors.secondary,
        ),
    ) {
        BottomBarItem.bottomBarItems.forEach { destination ->
            FloatingNavigationItem(
                selected = selectedDestination == destination.key,
                icon = destination.icon(),
                label = destination.label,
                onClick = { onDestinationClick(destination.key) },
            )
        }
    }
}

@Composable
private fun FloatingNavigationItem(
    selected: Boolean,
    icon: Painter,
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        selected = selected,
        shape = CircleShape,
        color = if (selected) colors.surfaceVariant else Color.Transparent,
    ) {
        Row(
            modifier = Modifier
                .height(FloatingToolbarDefaults.ContainerSize)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                painter = icon,
                contentDescription = label,
                tint = if (selected) colors.primary else colors.secondary,
            )

            AnimatedVisibility(
                visible = selected,
                enter = fadeIn() + expandHorizontally(),
                exit = fadeOut() + shrinkHorizontally(),
            ) {
                Row {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = label,
                        color = colors.primary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun BottomBarNavigationPreview() {
    MaterialAppTheme {
        BottomBarNavigation(
            selectedDestination = Library,
            onDestinationClick = {},
        )
    }
}