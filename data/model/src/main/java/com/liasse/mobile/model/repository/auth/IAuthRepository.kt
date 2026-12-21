package com.liasse.mobile.model.repository.auth

import kotlinx.coroutines.flow.Flow

sealed interface AuthState {
    data object Unavailable : AuthState

    data object Loading : AuthState

    data object SignedOut : AuthState

    data class SignedIn(
        val email: String?,
        val name: String? = null,
        val avatarUrl: String? = null,
    ) : AuthState
}

interface IAuthRepository {
    val authState: Flow<AuthState>

    val googleWebClientId: String?

    suspend fun signInWithGoogle(
        googleIdToken: String,
        rawNonce: String,
    )

    suspend fun signOut()

    suspend fun deleteAccount()
}
