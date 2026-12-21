package com.liasse.mobile.model.repository.auth

import android.util.Log
import com.liasse.mobile.api.cloud.CloudConfig
import dagger.Lazy
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.functions.functions
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds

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
                .catch { e ->
                    Log.e(TAG, "Auth is unavailable", e)
                    emit(AuthState.Unavailable)
                }
        }

    override suspend fun signInWithGoogle(
        googleIdToken: String,
        rawNonce: String,
    ) {
        auth.signInWith(IDToken) {
            idToken = googleIdToken
            provider = Google
            nonce = rawNonce
        }
    }

    override suspend fun signOut() {
        val failure = try {
            withTimeout(SIGN_OUT_TIMEOUT) { auth.signOut() }
            null
        } catch (e: TimeoutCancellationException) {
            e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e
        }
        if (failure != null) {
            Log.w(TAG, "Remote sign-out failed", failure)
            auth.clearSession()
        }
    }

    override suspend fun deleteAccount() {
        client.get().functions.invoke(DELETE_ACCOUNT_FUNCTION)
        auth.clearSession()
    }

    private fun SessionStatus.toAuthState(): AuthState = when (this) {
        is SessionStatus.Initializing -> AuthState.Loading

        is SessionStatus.NotAuthenticated -> AuthState.SignedOut

        is SessionStatus.Authenticated,
        is SessionStatus.RefreshFailure,
        -> signedIn()
    }

    private fun signedIn(): AuthState.SignedIn {
        val user = auth.currentUserOrNull()
        val metadata = user?.userMetadata
        return AuthState.SignedIn(
            email = user?.email,
            name = metadata.text("full_name") ?: metadata.text("name"),
            avatarUrl = metadata.text("avatar_url") ?: metadata.text("picture"),
        )
    }

    private fun JsonObject?.text(key: String): String? =
        (this?.get(key) as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

    private companion object {
        const val TAG = "AuthRepository"
        const val DELETE_ACCOUNT_FUNCTION = "delete-account"
        val SIGN_OUT_TIMEOUT = 10.seconds
    }
}
