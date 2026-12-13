package com.bc.model.repository.auth

import kotlinx.coroutines.flow.Flow

sealed interface AuthState {
    /** The build has no cloud configuration, so accounts are not offered. */
    data object Unavailable : AuthState
    data object Loading : AuthState
    data object SignedOut : AuthState
    data class SignedIn(val email: String?) : AuthState
}

interface IAuthRepository {
    val authState: Flow<AuthState>

    /** OAuth web client id to request a Google ID token for; null when unavailable. */
    val googleWebClientId: String?

    /** @param rawNonce the unhashed nonce whose hash was given to Google. */
    suspend fun signInWithGoogle(googleIdToken: String, rawNonce: String)

    suspend fun signOut()
}
