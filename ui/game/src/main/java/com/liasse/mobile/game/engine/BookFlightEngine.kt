package com.liasse.mobile.game.engine

import kotlin.random.Random
import com.liasse.mobile.game.engine.BookFlightConfig as Config

/** Physics, obstacle generation and collisions. Pure Kotlin, so it is unit testable. */
class BookFlightEngine(
    private val random: Random = Random.Default,
) {
    fun flap(world: BookFlightWorld): BookFlightWorld = if (world.isCrashed) {
        world
    } else {
        world.copy(velocity = Config.FLAP_VELOCITY, lastFlapTime = world.time)
    }

    /** Advances only the animation clock, for the hovering book before a run. */
    fun idle(
        world: BookFlightWorld,
        deltaSeconds: Float,
    ): BookFlightWorld = world.copy(time = world.time + deltaSeconds.coerceIn(0f, Config.MAX_FRAME_SECONDS))

    /**
     * Advances a run by one frame.
     *
     * @param worldWidth visible width in world units.
     */
    fun step(
        world: BookFlightWorld,
        deltaSeconds: Float,
        worldWidth: Float,
    ): BookFlightWorld {
        if (world.isCrashed) return world
        val dt = deltaSeconds.coerceIn(0f, Config.MAX_FRAME_SECONDS)

        val velocity = (world.velocity + Config.GRAVITY * dt).coerceAtMost(Config.MAX_FALL_VELOCITY)
        val bookY = world.bookY + velocity * dt
        val distance = world.distance + speedFor(world.score) * dt
        val obstacles = updateObstacles(world.obstacles, distance, worldWidth)

        return world.copy(
            bookY = bookY,
            velocity = velocity,
            distance = distance,
            obstacles = obstacles,
            score = if (hasPassedNext(obstacles, world.score, distance)) world.score + 1 else world.score,
            time = world.time + dt,
            isCrashed = collides(bookY, obstacles, distance),
        )
    }

    fun speedFor(score: Int): Float =
        (Config.START_SPEED + score * Config.SPEED_GAIN_PER_POINT).coerceAtMost(Config.MAX_SPEED)

    fun gapFor(score: Int): Float =
        (Config.START_GAP - score * Config.GAP_SHRINK_PER_POINT).coerceAtLeast(Config.MIN_GAP)

    /** True if the book's hitbox leaves the playfield or overlaps a stack. */
    fun collides(
        bookY: Float,
        obstacles: List<Obstacle>,
        distance: Float,
    ): Boolean {
        val halfWidth = Config.BOOK_WIDTH / 2f - Config.HITBOX_INSET
        val halfHeight = Config.BOOK_HEIGHT / 2f - Config.HITBOX_INSET
        val top = bookY - halfHeight
        val bottom = bookY + halfHeight
        if (top <= 0f || bottom >= Config.WORLD_HEIGHT) return true

        val left = Config.BOOK_X - halfWidth
        val right = Config.BOOK_X + halfWidth
        for (index in obstacles.indices) {
            val obstacle = obstacles[index]
            val obstacleLeft = obstacle.x - distance
            val overlapsColumn = right > obstacleLeft && left < obstacleLeft + Config.OBSTACLE_WIDTH
            if (overlapsColumn && (top < obstacle.gapTop || bottom > obstacle.gapBottom)) return true
        }
        return false
    }

    fun nextObstacle(previous: Obstacle?): Obstacle {
        val id = previous?.let { it.id + 1 } ?: 0
        val gap = gapFor(id)
        val previousCenter = previous?.let { (it.gapTop + it.gapBottom) / 2f }
            ?: (Config.WORLD_HEIGHT / 2f)

        // Keep the gap on screen and within reach of the previous one.
        val lowest = Config.GAP_MARGIN + gap / 2f
        val highest = Config.WORLD_HEIGHT - Config.GAP_MARGIN - gap / 2f
        val from = (previousCenter - Config.MAX_GAP_SHIFT).coerceIn(lowest, highest)
        val to = (previousCenter + Config.MAX_GAP_SHIFT).coerceIn(lowest, highest)
        val center = from + random.nextFloat() * (to - from)

        return Obstacle(
            id = id,
            x = previous?.let { it.x + Config.OBSTACLE_SPACING } ?: Config.FIRST_OBSTACLE_X,
            gapTop = center - gap / 2f,
            gapBottom = center + gap / 2f,
        )
    }

    /** Returns the same list instance on frames where nothing is added or removed. */
    private fun updateObstacles(
        current: List<Obstacle>,
        distance: Float,
        worldWidth: Float,
    ): List<Obstacle> {
        val last = current.lastOrNull()
        val needsSpawn = last == null || last.x - distance < worldWidth
        val first = current.firstOrNull()
        val needsPrune = first != null && first.x + Config.OBSTACLE_WIDTH < distance
        if (!needsSpawn && !needsPrune) return current

        val updated = current.filterTo(ArrayList()) { it.x + Config.OBSTACLE_WIDTH >= distance }
        var newest = last
        while (newest == null || newest.x - distance < worldWidth) {
            newest = nextObstacle(newest)
            updated.add(newest)
        }
        return updated
    }

    private fun hasPassedNext(
        obstacles: List<Obstacle>,
        score: Int,
        distance: Float,
    ): Boolean {
        val bookLeft = Config.BOOK_X - Config.BOOK_WIDTH / 2f + Config.HITBOX_INSET
        for (index in obstacles.indices) {
            val obstacle = obstacles[index]
            if (obstacle.id == score) {
                return obstacle.x + Config.OBSTACLE_WIDTH - distance <= bookLeft
            }
        }
        return false
    }
}
