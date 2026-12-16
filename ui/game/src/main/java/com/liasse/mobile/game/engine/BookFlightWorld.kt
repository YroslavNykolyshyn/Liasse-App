package com.liasse.mobile.game.engine

/**
 * A pair of book stacks with a gap between them. [x] is the left edge in scroll space;
 * subtract [BookFlightWorld.distance] to get the on-screen position.
 * [id] counts up from 0, so it equals the score needed to reach this obstacle.
 */
data class Obstacle(
    val id: Int,
    val x: Float,
    val gapTop: Float,
    val gapBottom: Float,
)

data class BookFlightWorld(
    /** Vertical centre of the book. */
    val bookY: Float = BookFlightConfig.WORLD_HEIGHT / 2f,
    val velocity: Float = 0f,
    /** How far the world has scrolled. */
    val distance: Float = 0f,
    val obstacles: List<Obstacle> = emptyList(),
    val score: Int = 0,
    /** Animation clock. */
    val time: Float = 0f,
    val lastFlapTime: Float = Float.NEGATIVE_INFINITY,
    val isCrashed: Boolean = false,
)
