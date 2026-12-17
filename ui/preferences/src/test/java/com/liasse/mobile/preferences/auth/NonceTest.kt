package com.liasse.mobile.preferences.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NonceTest {

    @Test
    fun `hash is lowercase hex SHA-256`() {
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            sha256Hex("abc"),
        )
    }

    @Test
    fun `each nonce is new and 32 bytes long`() {
        val first = newRawNonce()

        assertTrue(first.matches(Regex("[0-9a-f]{64}")))
        assertNotEquals(first, newRawNonce())
    }
}
