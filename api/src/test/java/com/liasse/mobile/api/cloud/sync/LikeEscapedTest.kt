package com.liasse.mobile.api.cloud.sync

import org.junit.Assert.assertEquals
import org.junit.Test

class LikeEscapedTest {
    @Test
    fun `plain names stay as they are`() {
        assertEquals("Sci-Fi", likeEscaped("Sci-Fi"))
    }

    @Test
    fun `like wildcards and the escape character match only themselves`() {
        assertEquals("100\\% true", likeEscaped("100% true"))
        assertEquals("snake\\_case", likeEscaped("snake_case"))
        assertEquals("back\\\\slash", likeEscaped("back\\slash"))
    }
}
