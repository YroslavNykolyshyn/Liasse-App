package com.liasse.mobile.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.core.theme.DMSerifDisplay
import com.liasse.mobile.core.widgets.AppActionButton
import com.liasse.mobile.game.engine.BookFlightConfig
import com.liasse.mobile.game.engine.BookFlightWorld

@Composable
fun BookFlightScreen(
    uiState: BookFlightState,
    world: () -> BookFlightWorld,
    onFrame: (deltaSeconds: Float, worldWidth: Float) -> Unit,
    onAction: (BookFlightAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    FrameLoop(
        isRunning = uiState.phase != FlightPhase.GAME_OVER && !uiState.isPaused,
        canvasSize = { canvasSize },
        onFrame = onFrame,
    )
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        onAction(BookFlightAction.OnScreenPaused)
    }

    val isPlaying = uiState.phase == FlightPhase.PLAYING

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppTheme.colors.background),
    ) {
        BookFlightCanvas(
            world = world,
            showBook = uiState.phase != FlightPhase.READY,
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { canvasSize = it }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        // React on touch down, not on release.
                        awaitFirstDown().consume()
                        onAction(BookFlightAction.OnTap)
                    }
                },
        )

        if (isPlaying) {
            PlayingOverlay(uiState, Modifier.align(Alignment.TopCenter))
        } else {
            BackButton(
                onClick = { onAction(BookFlightAction.OnBackClicked) },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(AppTheme.dimensions.paddingMedium),
            )
        }

        OverlayVisibility(
            visible = uiState.phase == FlightPhase.READY,
            modifier = Modifier.align(Alignment.Center),
        ) {
            ReadyCard(uiState, world, onStart = { onAction(BookFlightAction.OnStartClicked) })
        }
        OverlayVisibility(
            visible = uiState.phase == FlightPhase.GAME_OVER,
            modifier = Modifier.align(Alignment.Center),
        ) {
            GameOverCard(uiState, onRestart = { onAction(BookFlightAction.OnStartClicked) })
        }
    }
}

/** Ticks once per display frame, only while the screen is resumed and something moves. */
@Composable
private fun FrameLoop(
    isRunning: Boolean,
    canvasSize: () -> IntSize,
    onFrame: (deltaSeconds: Float, worldWidth: Float) -> Unit,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnFrame by rememberUpdatedState(onFrame)

    LaunchedEffect(isRunning, lifecycleOwner) {
        if (!isRunning) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var previous = withFrameNanos { it }
            while (true) {
                withFrameNanos { now ->
                    val size = canvasSize()
                    if (size.height > 0) {
                        val worldWidth = size.width * BookFlightConfig.WORLD_HEIGHT / size.height
                        currentOnFrame((now - previous) / NANOS_PER_SECOND, worldWidth)
                    }
                    previous = now
                }
            }
        }
    }
}

@Composable
private fun PlayingOverlay(
    uiState: BookFlightState,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors

    Column(
        modifier = modifier.padding(top = AppTheme.dimensions.paddingBig),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingSmall),
    ) {
        // The pill keeps the score legible when a stack passes behind it.
        Column(
            modifier = Modifier
                .background(colors.surface.copy(alpha = 0.9f), RoundedCornerShape(percent = 50))
                .padding(horizontal = AppTheme.dimensions.paddingBig, vertical = AppTheme.dimensions.paddingTiny),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = uiState.score.toString(),
                style = MaterialTheme.typography.displaySmall.copy(fontFamily = DMSerifDisplay),
                color = colors.textPrimary,
            )
            Text(
                text = stringResource(R.string.book_flight_best, uiState.bestScore),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
            )
        }
        if (uiState.isPaused) {
            Text(
                text = stringResource(R.string.book_flight_paused),
                modifier = Modifier
                    .background(colors.surface, RoundedCornerShape(AppTheme.dimensions.cornerRadiusSmall))
                    .padding(
                        horizontal = AppTheme.dimensions.paddingMedium,
                        vertical = AppTheme.dimensions.paddingSmall,
                    ),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
        }
    }
}

@Composable
private fun OverlayVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn() + scaleIn(initialScale = 0.92f),
        exit = fadeOut(),
    ) {
        content()
    }
}

@Composable
private fun ReadyCard(
    uiState: BookFlightState,
    world: () -> BookFlightWorld,
    onStart: () -> Unit,
) {
    GameCard {
        Title(stringResource(R.string.book_flight_title))
        FlyingBookIllustration(
            world = world,
            modifier = Modifier
                .fillMaxWidth()
                .height(AppTheme.dimensions.gameIllustrationHeight),
        )
        Body(stringResource(R.string.book_flight_instruction))
        Body(stringResource(R.string.book_flight_best, uiState.bestScore))
        AppActionButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(R.string.book_flight_start),
            onClick = onStart,
        )
    }
}

@Composable
private fun GameOverCard(
    uiState: BookFlightState,
    onRestart: () -> Unit,
) {
    val colors = AppTheme.colors

    GameCard {
        Title(stringResource(R.string.book_flight_game_over))
        Text(
            text = uiState.score.toString(),
            style = MaterialTheme.typography.displayLarge.copy(fontFamily = DMSerifDisplay),
            color = colors.primary,
        )
        Body(stringResource(R.string.book_flight_best, uiState.bestScore))
        if (uiState.isNewRecord) {
            Text(
                text = stringResource(R.string.book_flight_new_record),
                style = MaterialTheme.typography.titleMedium,
                color = colors.favoriteBackground,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Body(stringResource(R.string.book_flight_message))
        AppActionButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(R.string.book_flight_restart),
            onClick = onRestart,
        )
    }
}

@Composable
private fun GameCard(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(AppTheme.dimensions.cornerRadiusLarge)

    Column(
        modifier = Modifier
            .padding(AppTheme.dimensions.paddingLarge)
            .widthIn(max = AppTheme.dimensions.gameCardMaxWidth)
            .shadow(AppTheme.dimensions.elevationMedium, shape)
            .background(AppTheme.colors.surface, shape)
            .border(AppTheme.dimensions.dividerSize, AppTheme.colors.border, shape)
            .verticalScroll(rememberScrollState())
            .padding(AppTheme.dimensions.paddingBig),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingExtraSmall),
    ) {
        content()
    }
}

@Composable
private fun Title(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineLarge.copy(fontFamily = DMSerifDisplay),
        color = AppTheme.colors.textPrimary,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun Body(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = AppTheme.colors.textSecondary,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun BackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(AppTheme.dimensions.minTouchTarget)
            .background(AppTheme.colors.surface, CircleShape)
            .border(AppTheme.dimensions.dividerSize, AppTheme.colors.border, CircleShape),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = stringResource(R.string.book_flight_back),
            tint = AppTheme.colors.primary,
        )
    }
}

private const val NANOS_PER_SECOND = 1_000_000_000f
