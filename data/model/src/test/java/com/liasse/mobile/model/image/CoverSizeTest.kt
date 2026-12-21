package com.liasse.mobile.model.image

import org.junit.Assert.assertEquals
import org.junit.Test

class CoverSizeTest {
    @Test
    fun `a cover within the limit keeps its size`() {
        assertEquals(1600 to 900, coverSize(1600, 900))
        assertEquals(300 to 400, coverSize(300, 400))
    }

    @Test
    fun `a wide cover is scaled to the limit on its long side`() {
        assertEquals(1600 to 1200, coverSize(4000, 3000))
    }

    @Test
    fun `a tall cover is scaled to the limit on its long side`() {
        assertEquals(1067 to 1600, coverSize(3024, 4536))
    }

    @Test
    fun `a very thin cover keeps at least one pixel`() {
        assertEquals(1600 to 1, coverSize(100_000, 10))
    }
}
