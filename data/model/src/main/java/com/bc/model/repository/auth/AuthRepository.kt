package com.bc.model.repository.auth

import android.util.Log
import com.bc.api.cloud.CloudConfig
import dagger.Lazy
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

@Singleton
class AuthRepository @Inject constructor(
    private val config: CloudConfig,
    private val client: Lazy<SupabaseClient>,
) : IAuthRepository {

    private val auth: Auth get() = client.get().auth

    override val googleWebClientId: String?
        get() = config.googleWebClientId.takeIf { config.isConfigured }

    override val authState: Flow<AuthState> =
        if (!config.isConfigured) {
            flowOf(AuthState.Unavailable)
        } else {
            flow { emitAll(auth.sessionStatus.map { it.toAuthState() }) }
                .distinctUntilChanged()
                // A broken configuration must not take the settings screen down with it.
                .catch { e ->
                    Log.e(TAG, "Auth is unavailable", e)
                    emit(AuthState.Unavailable)
                }
        }

    override suspend fun signInWithGoogle(googleIdToken: String, rawNonce: String) {
        auth.signInWith(IDToken) {
            idToken = googleIdToken
            provider = Google
            nonce = rawNonce
        }
    }

    override suspend fun signOut() {
        try {
            auth.signOut()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Offline, for example. Still forget the session on this device.
            Log.w(TAG, "Remote sign-out failed", e)
            auth.clearSession()
        }
    }

    private fun SessionStatus.toAuthState(): AuthState = when (this) {
        is SessionStatus.Initializing -> AuthState.Loading
        is SessionStatus.NotAuthenticated -> AuthState.SignedOut
        // RefreshFailure keeps the stored session and retries, so the user stays signed in.
        is SessionStatus.Authenticated,
        is SessionStatus.RefreshFailure -> AuthState.SignedIn(auth.currentUserOrNull()?.email)
    }

    private companion object {
        const val TAG = "AuthRepository"
    }
}
