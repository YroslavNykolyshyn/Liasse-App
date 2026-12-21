package com.liasse.mobile.game

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.core.theme.LocalDarkTheme
import com.liasse.mobile.game.engine.BookFlightWorld
import com.liasse.mobile.game.engine.Obstacle
import kotlin.math.PI
import kotlin.math.sin
import com.liasse.mobile.game.engine.BookFlightConfig as Config

/** Game colours, all taken from the app theme. */
@Immutable
internal data class BookFlightPalette(
    val books: List<Color>,
    val cover: Color,
    val bookmark: Color,
    val paper: Color,
    val ink: Color,
    val shelf: Color,
)

@Composable
internal fun rememberBookFlightPalette(): BookFlightPalette {
    val colors = AppTheme.colors
    val darkTheme = LocalDarkTheme.current
    return remember(colors, darkTheme) {
        BookFlightPalette(
            books = listOf(
                colors.primary,
                colors.favoriteBackground,
                colors.secondary,
                colors.errorColor,
                colors.darkPrimary,
            ),
            cover = colors.primary,
            bookmark = colors.darkPrimary,
            paper = if (darkTheme) colors.textPrimary else colors.surface,
            ink = if (darkTheme) colors.background else colors.textPrimary,
            shelf = colors.border,
        )
    }
}

/**
 * Draws the playfield. [world] is read inside the draw pass only, so a new frame
 * invalidates drawing without recomposing.
 */
@Composable
internal fun BookFlightCanvas(
    world: () -> BookFlightWorld,
    showBook: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = rememberBookFlightPalette()
    val wing = remember { wingPath() }

    Canvas(modifier = modifier) {
        val current = world()
        val unit = size.height / Config.WORLD_HEIGHT
        val worldWidth = size.width / unit

        clipRect {
            scale(scale = unit, pivot = Offset.Zero) {
                drawShelves(current.distance, worldWidth, palette)
                drawFloatingPages(current.time, current.distance, worldWidth, palette)
                for (index in current.obstacles.indices) {
                    drawObstacle(current.obstacles[index], current.distance, palette)
                }
                if (showBook) drawFlyingBook(current, palette, wing)
            }
        }
    }
}

/** The book on its own, for the start card. */
@Composable
internal fun FlyingBookIllustration(
    world: () -> BookFlightWorld,
    modifier: Modifier = Modifier,
) {
    val palette = rememberBookFlightPalette()
    val wing = remember { wingPath() }

    Canvas(modifier = modifier) {
        val unit = size.height / ILLUSTRATION_HEIGHT
        val time = world().time
        translate(left = size.width / 2f, top = size.height / 2f) {
            scale(scale = unit, pivot = Offset.Zero) {
                translate(top = hover(time)) {
                    drawBook(wingAngle = idleWingAngle(time), palette = palette, wing = wing)
                }
            }
        }
    }
}

private fun DrawScope.drawFlyingBook(
    world: BookFlightWorld,
    palette: BookFlightPalette,
    wing: Path,
) {
    val sinceFlap = world.time - world.lastFlapTime
    val flapping = sinceFlap < FLAP_ANIMATION_SECONDS
    val wingAngle = if (flapping) {
        -FLAP_WING_ANGLE * sin(sinceFlap / FLAP_ANIMATION_SECONDS * 2f * PI.toFloat())
    } else {
        idleWingAngle(world.time)
    }
    val tilt = (world.velocity * TILT_PER_VELOCITY).coerceIn(MIN_TILT, MAX_TILT)
    // A quick squash on each tap makes the response feel immediate.
    val squash = if (flapping) 1f - SQUASH * (1f - sinceFlap / FLAP_ANIMATION_SECONDS) else 1f

    translate(left = Config.BOOK_X, top = world.bookY) {
        rotate(degrees = tilt, pivot = Offset.Zero) {
            scale(scaleX = 2f - squash, scaleY = squash, pivot = Offset.Zero) {
                drawBook(wingAngle, palette, wing)
            }
        }
    }
}

/** Draws the book centred on the origin. */
private fun DrawScope.drawBook(
    wingAngle: Float,
    palette: BookFlightPalette,
    wing: Path,
) {
    val halfWidth = Config.BOOK_WIDTH / 2f
    val halfHeight = Config.BOOK_HEIGHT / 2f
    val corner = CornerRadius(8f, 8f)
    val body = Size(Config.BOOK_WIDTH, Config.BOOK_HEIGHT)

    drawWing(wingAngle - FAR_WING_OFFSET, Offset(-4f, -12f), palette, wing)

    drawRoundRect(
        color = palette.ink.copy(alpha = SHADOW_ALPHA),
        topLeft = Offset(-halfWidth + SHADOW_OFFSET, -halfHeight + SHADOW_OFFSET),
        size = body,
        cornerRadius = corner,
    )
    drawRoundRect(palette.cover, Offset(-halfWidth, -halfHeight), body, corner)
    // Page edges along the bottom and the fore edge.
    drawRect(palette.paper, Offset(-halfWidth + 10f, halfHeight - 12f), Size(Config.BOOK_WIDTH - 12f, 8f))
    drawRect(palette.paper, Offset(halfWidth - 8f, -halfHeight + 5f), Size(5f, Config.BOOK_HEIGHT - 17f))
    // Spine
    drawRect(palette.ink.copy(alpha = 0.22f), Offset(-halfWidth + 7f, -halfHeight), Size(4f, Config.BOOK_HEIGHT))
    // Bookmark ribbon
    drawRect(palette.bookmark, Offset(-12f, halfHeight - 4f), Size(8f, 18f))
    // Face
    drawCircle(palette.paper, radius = 6f, center = Offset(4f, -6f))
    drawCircle(palette.paper, radius = 6f, center = Offset(19f, -6f))
    drawCircle(palette.ink, radius = 3f, center = Offset(5.5f, -6f))
    drawCircle(palette.ink, radius = 3f, center = Offset(20.5f, -6f))

    drawWing(wingAngle, Offset(-14f, -6f), palette, wing)
}

private fun DrawScope.drawWing(
    angle: Float,
    root: Offset,
    palette: BookFlightPalette,
    wing: Path,
) {
    translate(left = root.x, top = root.y) {
        rotate(degrees = angle, pivot = Offset.Zero) {
            drawPath(wing, palette.paper)
            drawLine(palette.shelf, Offset(-6f, -4f), Offset(-30f, -14f), strokeWidth = 2f)
        }
    }
}

/** A feathered wing pointing back from its root at the origin. */
private fun wingPath() = Path().apply {
    moveTo(0f, 0f)
    cubicTo(-10f, -30f, -36f, -34f, -48f, -22f)
    quadraticTo(-38f, -18f, -40f, -12f)
    quadraticTo(-30f, -10f, -30f, -3f)
    quadraticTo(-14f, 6f, 0f, 0f)
    close()
}

private fun DrawScope.drawObstacle(
    obstacle: Obstacle,
    distance: Float,
    palette: BookFlightPalette,
) {
    val x = obstacle.x - distance
    drawStack(x, fromY = obstacle.gapTop, direction = -1f, seed = obstacle.id * 2, palette = palette)
    drawStack(x, fromY = obstacle.gapBottom, direction = 1f, seed = obstacle.id * 2 + 1, palette = palette)
}

/**
 * Piles books from the gap edge towards the screen edge. The book at the gap is exactly
 * as wide as the hitbox; the others are inset slightly for a hand-stacked look.
 */
private fun DrawScope.drawStack(
    x: Float,
    fromY: Float,
    direction: Float,
    seed: Int,
    palette: BookFlightPalette,
) {
    var edge = fromY
    var index = 0
    while (edge > 0f && edge < Config.WORLD_HEIGHT) {
        val hash = scramble(seed * 31 + index)
        val thickness = MIN_BOOK_THICKNESS + hash % BOOK_THICKNESS_RANGE
        val inset = if (index == 0) 0f else (hash / 7 % MAX_BOOK_INSET).toFloat()
        val top = if (direction > 0f) edge else edge - thickness
        val width = Config.OBSTACLE_WIDTH - inset * 2f
        val color = palette.books[hash / 11 % palette.books.size]
        val corner = CornerRadius(6f, 6f)

        drawRoundRect(
            color = palette.ink.copy(alpha = SHADOW_ALPHA),
            topLeft = Offset(x + inset + SHADOW_OFFSET, top + SHADOW_OFFSET),
            size = Size(width, thickness.toFloat()),
            cornerRadius = corner,
        )
        drawRoundRect(color, Offset(x + inset, top), Size(width, thickness - 2f), corner)
        // Spine bands and a title label.
        val band = palette.paper.copy(alpha = 0.75f)
        drawRect(band, Offset(x + inset + 14f, top), Size(5f, thickness - 2f))
        drawRect(band, Offset(x + inset + width - 19f, top), Size(5f, thickness - 2f))
        drawRect(band, Offset(x + inset + width * 0.33f, top + thickness / 2f - 4f), Size(width * 0.34f, 6f))

        edge += direction * thickness
        index++
    }
}

/** Faint bookshelves that scroll slowly behind the stacks. */
private fun DrawScope.drawShelves(
    distance: Float,
    worldWidth: Float,
    palette: BookFlightPalette,
) {
    val color = palette.shelf.copy(alpha = 0.6f)
    val offset = (distance * SHELF_PARALLAX) % SHELF_BOOK_PITCH
    val skipped = (distance * SHELF_PARALLAX / SHELF_BOOK_PITCH).toInt()

    for (shelf in 1..SHELF_COUNT) {
        val y = Config.WORLD_HEIGHT * shelf / SHELF_COUNT - 10f
        drawRect(color, Offset(0f, y), Size(worldWidth, 8f))

        var index = 0
        var x = -offset
        while (x < worldWidth) {
            val hash = scramble((index + skipped) * 13 + shelf)
            // Leave some spaces empty.
            if (hash % 5 != 0) {
                val height = 50f + hash / 5 % 50
                drawRect(color.copy(alpha = 0.35f), Offset(x, y - height), Size(22f, height))
            }
            x += SHELF_BOOK_PITCH
            index++
        }
    }
}

private fun DrawScope.drawFloatingPages(
    time: Float,
    distance: Float,
    worldWidth: Float,
    palette: BookFlightPalette,
) {
    val span = worldWidth + PAGE_MARGIN * 2f
    for (index in 0 until PAGE_COUNT) {
        val drift = distance * 0.5f + time * 14f
        val x = span - (index * span / PAGE_COUNT + drift) % span - PAGE_MARGIN
        val y = 120f + scramble(index) % 700 + sin(time + index) * 18f

        translate(left = x, top = y) {
            rotate(degrees = sin(time * 0.7f + index) * 20f, pivot = Offset.Zero) {
                drawRect(palette.paper.copy(alpha = 0.7f), Offset(-13f, -17f), Size(26f, 34f))
                for (line in 0 until 4) {
                    drawRect(palette.shelf, Offset(-8f, -10f + line * 7f), Size(16f, 2f))
                }
            }
        }
    }
}

/** Cheap deterministic variety, so stacks look the same on every frame without storage. */
private fun scramble(value: Int): Int {
    var x = value * -0x61c88647
    x = x xor (x ushr 15)
    x *= -0x7a143595
    x = x xor (x ushr 13)
    return x and Int.MAX_VALUE
}

private fun hover(time: Float): Float = sin(time * 3f) * 6f

private fun idleWingAngle(time: Float): Float = sin(time * 6f) * 10f

private const val ILLUSTRATION_HEIGHT = 110f
private const val FLAP_ANIMATION_SECONDS = 0.28f
private const val FLAP_WING_ANGLE = 40f
private const val FAR_WING_OFFSET = 18f
private const val SQUASH = 0.14f
private const val TILT_PER_VELOCITY = 0.06f
private const val MIN_TILT = -25f
private const val MAX_TILT = 55f
private const val SHADOW_OFFSET = 6f
private const val SHADOW_ALPHA = 0.14f
private const val MIN_BOOK_THICKNESS = 34
private const val BOOK_THICKNESS_RANGE = 28
private const val MAX_BOOK_INSET = 9
private const val SHELF_COUNT = 4
private const val SHELF_BOOK_PITCH = 30f
private const val SHELF_PARALLAX = 0.2f
private const val PAGE_COUNT = 5
private const val PAGE_MARGIN = 40f
