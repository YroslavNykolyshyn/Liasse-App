package com.bc.preferences.auth

import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Google receives the SHA-256 hash and Supabase the raw value, which lets Supabase check
 * that the ID token was issued for this request.
 */
internal fun newRawNonce(random: SecureRandom = SecureRandom()): String =
    ByteArray(NONCE_BYTES).also(random::nextBytes).toHex()

internal fun sha256Hex(value: String): String =
    MessageDigest.getInstance("SHA-256").digest(value.toByteArray()).toHex()

private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

private const val NONCE_BYTES = 32
