package com.liasse.mobile.game.engine

import com.liasse.mobile.game.engine.BookFlightConfig as Config
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class BookFlightEngineTest {

    private val engine = BookFlightEngine(Random(seed = 1))

    @Test
    fun `gravity pulls the book down`() {
        val world = engine.step(BookFlightWorld(), FRAME, WIDTH)

        assertTrue(world.velocity > 0f)
        assertTrue(world.bookY > BookFlightWorld().bookY)
    }

    @Test
    fun `flap sends the book upwards`() {
        val world = engine.step(engine.flap(BookFlightWorld()), FRAME, WIDTH)

        assertTrue(world.velocity < 0f)
        assertTrue(world.bookY < BookFlightWorld().bookY)
    }

    @Test
    fun `fall speed is capped`() {
        val falling = BookFlightWorld(velocity = Config.MAX_FALL_VELOCITY)

        assertEquals(Config.MAX_FALL_VELOCITY, engine.step(falling, FRAME, WIDTH).velocity, DELTA)
    }

    @Test
    fun `a long frame is clamped`() {
        val stalled = engine.step(BookFlightWorld(), 5f, WIDTH)

        assertEquals(Config.MAX_FRAME_SECONDS, stalled.time, DELTA)
    }

    @Test
    fun `a crashed world no longer changes`() {
        val crashed = BookFlightWorld(isCrashed = true)

        assertSame(crashed, engine.step(crashed, FRAME, WIDTH))
        assertSame(crashed, engine.flap(crashed))
    }

    @Test
    fun `gaps stay on screen and within reach`() {
        var previous: Obstacle? = null
        repeat(1_000) {
            val next = engine.nextObstacle(previous)

            assertTrue(next.gapTop >= Config.GAP_MARGIN - DELTA)
            assertTrue(next.gapBottom <= Config.WORLD_HEIGHT - Config.GAP_MARGIN + DELTA)
            assertEquals(engine.gapFor(next.id), next.gapBottom - next.gapTop, DELTA)
            previous?.let {
                val shift = abs((next.gapTop + next.gapBottom) - (it.gapTop + it.gapBottom)) / 2f
                assertTrue(shift <= Config.MAX_GAP_SHIFT + DELTA)
                assertEquals(it.x + Config.OBSTACLE_SPACING, next.x, DELTA)
            }
            previous = next
        }
    }

    @Test
    fun `difficulty rises and then levels off`() {
        assertTrue(engine.speedFor(10) > engine.speedFor(0))
        assertTrue(engine.gapFor(10) < engine.gapFor(0))
        assertEquals(Config.MAX_SPEED, engine.speedFor(1_000), DELTA)
        assertEquals(Config.MIN_GAP, engine.gapFor(1_000), DELTA)
    }

    @Test
    fun `screen edges are solid`() {
        assertTrue(engine.collides(0f, emptyList(), 0f))
        assertTrue(engine.collides(Config.WORLD_HEIGHT, emptyList(), 0f))
        assertFalse(engine.collides(500f, emptyList(), 0f))
    }

    @Test
    fun `stacks are solid and the gap is not`() {
        val atBook = Obstacle(id = 0, x = Config.BOOK_X - 50f, gapTop = 400f, gapBottom = 600f)

        assertFalse(engine.collides(500f, listOf(atBook), 0f))
        assertTrue(engine.collides(410f, listOf(atBook), 0f))
        assertTrue(engine.collides(590f, listOf(atBook), 0f))
    }

    @Test
    fun `a stack that is not level with the book is ignored`() {
        val ahead = Obstacle(id = 0, x = 600f, gapTop = 400f, gapBottom = 600f)

        assertFalse(engine.collides(100f, listOf(ahead), 0f))
        assertTrue(engine.collides(100f, listOf(ahead), distance = 460f))
    }

    @Test
    fun `passing a stack scores exactly once`() {
        val obstacle = Obstacle(id = 0, x = 0f, gapTop = 200f, gapBottom = 800f)
        var world = BookFlightWorld(obstacles = listOf(obstacle))

        repeat(20) { world = engine.step(engine.flap(world).copy(bookY = 500f), FRAME, WIDTH) }

        assertEquals(1, world.score)
    }

    @Test
    fun `obstacles fill the screen and are removed once gone`() {
        var world = engine.step(BookFlightWorld(), FRAME, worldWidth = 2_000f)
        assertTrue(world.obstacles.last().x - world.distance >= 2_000f)

        world = engine.step(world.copy(distance = 1_000f, bookY = 500f), FRAME, WIDTH)

        assertTrue(world.obstacles.all { it.x + Config.OBSTACLE_WIDTH >= world.distance })
    }

    /** A simple autopilot gets far at top difficulty, so no generated layout is impossible. */
    @Test
    fun `generated courses can be flown`() {
        repeat(50) { seed ->
            val engine = BookFlightEngine(Random(seed))
            var world = BookFlightWorld()
            var frames = 0

            while (!world.isCrashed && world.score < TARGET_SCORE && frames < MAX_FRAMES) {
                val next = world.obstacles.firstOrNull { it.id == world.score }
                val floor = next?.gapBottom ?: (Config.WORLD_HEIGHT / 2f + 100f)
                if (world.bookY > floor - 50f && world.velocity > 0f) world = engine.flap(world)
                world = engine.step(world, FRAME, WIDTH)
                frames++
            }

            assertEquals("seed $seed", TARGET_SCORE, world.score)
        }
    }

    private companion object {
        const val FRAME = 1f / 60f
        const val WIDTH = 500f
        const val DELTA = 0.01f
        const val TARGET_SCORE = 100
        const val MAX_FRAMES = 60 * 600
    }
}
