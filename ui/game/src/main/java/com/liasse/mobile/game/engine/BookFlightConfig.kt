package com.liasse.mobile.game.engine

/**
 * Gameplay tuning. Distances are in world units: the playfield is always [WORLD_HEIGHT]
 * units tall, so the game plays the same on every screen. Times are in seconds.
 */
object BookFlightConfig {
    const val WORLD_HEIGHT = 1000f

    // Book. The hitbox excludes the wings and is a little forgiving.
    const val BOOK_X = 140f
    const val BOOK_WIDTH = 64f
    const val BOOK_HEIGHT = 48f
    const val HITBOX_INSET = 4f

    // Physics. Positive velocity points down.
    const val GRAVITY = 2200f
    const val FLAP_VELOCITY = -620f
    const val MAX_FALL_VELOCITY = 900f

    /** Longest time simulated in one frame, so a stall cannot tunnel through a stack. */
    const val MAX_FRAME_SECONDS = 1f / 30f

    // Obstacles
    const val OBSTACLE_WIDTH = 130f
    const val OBSTACLE_SPACING = 420f
    const val FIRST_OBSTACLE_X = 650f
    const val GAP_MARGIN = 90f
    const val MAX_GAP_SHIFT = 220f

    // Difficulty
    const val START_GAP = 310f
    const val MIN_GAP = 230f
    const val GAP_SHRINK_PER_POINT = 4f
    const val START_SPEED = 230f
    const val MAX_SPEED = 340f
    const val SPEED_GAIN_PER_POINT = 4f
}
