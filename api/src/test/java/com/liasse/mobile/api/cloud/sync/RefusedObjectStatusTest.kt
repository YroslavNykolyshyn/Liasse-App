package com.liasse.mobile.api.cloud.sync

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RefusedObjectStatusTest {
    @Test
    fun `client errors about the object are refusals`() {
        listOf(400, 404, 409, 413, 415).forEach { assertTrue("$it", isRefusedObjectStatus(it)) }
    }

    @Test
    fun `auth, server and network-like statuses are not refusals`() {
        listOf(200, 401, 403, 500, 503).forEach { assertFalse("$it", isRefusedObjectStatus(it)) }
    }
}
