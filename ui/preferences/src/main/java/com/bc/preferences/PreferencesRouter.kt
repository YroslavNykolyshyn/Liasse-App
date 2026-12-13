package com.bc.preferences

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.net.toUri
import com.bc.preferences.auth.clearGoogleCredentialState
import com.bc.preferences.auth.requestGoogleIdToken
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

@Composable
fun PreferencesRouter(
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val openEmail = rememberOpenEmail()
    val openUri = rememberOpenUri()
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()

    // Credential Manager needs an Activity, so the Google UI is driven from here.
    fun signInWithGoogle() {
        val clientId = viewModel.googleWebClientId ?: return
        val host = activity ?: return
        viewModel.onAction(PreferencesUIAction.OnGoogleSignInClick)
        scope.launch {
            val result = try {
                val google = requestGoogleIdToken(host, clientId)
                PreferencesUIAction.OnGoogleTokenReceived(google.idToken, google.rawNonce)
            } catch (e: CancellationException) {
                viewModel.onAction(PreferencesUIAction.OnGoogleSignInCancelled)
                throw e
            } catch (e: GetCredentialCancellationException) {
                PreferencesUIAction.OnGoogleSignInCancelled
            } catch (e: NoCredentialException) {
                PreferencesUIAction.OnGoogleSignInFailed(R.string.account_error_no_google_account)
            } catch (e: GetCredentialException) {
                googleSignInFailed(e)
            } catch (e: GoogleIdTokenParsingException) {
                googleSignInFailed(e)
            } catch (e: IllegalStateException) {
                googleSignInFailed(e)
            }
            viewModel.onAction(result)
        }
    }

    fun signOut() {
        viewModel.onAction(PreferencesUIAction.OnSignOutClick)
        val host = activity ?: return
        scope.launch {
            try {
                clearGoogleCredentialState(host)
            } catch (e: ClearCredentialException) {
                Log.w(TAG, "Failed to clear credential state", e)
            }
        }
    }

    PreferencesScreen(
        uiState = state,
        onAction = { action ->
            when (action) {
                PreferencesUIAction.OnPrivacyPolicyClick -> openUri(PRIVACY_POLICY_URI)
                PreferencesUIAction.OnAboutClick -> openUri(ABOUT_URI)
                PreferencesUIAction.OnContactClick -> {
                    if (!openEmail(SUPPORT_EMAIL, "BookCritic - Feedback")) {
                        Toast.makeText(
                            context,
                            "No email app found. Write to $SUPPORT_EMAIL",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }
                PreferencesUIAction.OnGoogleSignInClick -> signInWithGoogle()
                PreferencesUIAction.OnSignOutClick -> signOut()
                else -> viewModel.onAction(action)
            }
        },
    )
}

private fun googleSignInFailed(e: Exception): PreferencesUIAction {
    Log.e(TAG, "Google sign-in failed", e)
    return PreferencesUIAction.OnGoogleSignInFailed(R.string.account_error_sign_in)
}

private fun Context.openEmail(
    email: String,
    subject: String,
    body: String? = null,
): Boolean {
    val uri = buildString {
        append("mailto:").append(Uri.encode(email, "@"))
        append("?subject=").append(Uri.encode(subject))
        if (body != null) append("&body=").append(Uri.encode(body))
    }.toUri()

    val intent = Intent(Intent.ACTION_SENDTO, uri)

    return try {
        startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}

@Composable
private fun rememberOpenEmail(): (email: String, subject: String) -> Boolean {
    val context = LocalContext.current
    return remember(context) {
        { email, subject -> context.openEmail(email, subject) }
    }
}

@Composable
private fun rememberOpenUri(): (String) -> Unit {
    val uriHandler = LocalUriHandler.current
    return remember(uriHandler) {
        { url -> uriHandler.openUri(url) }
    }
}

private const val TAG = "PreferencesRouter"
private const val SUPPORT_EMAIL = "yaroslav.nyko@email.com"
private const val PRIVACY_POLICY_URI = "https://yroslavnykolyshyn.github.io/liasse-legal/privacy/"
private const val ABOUT_URI = "https://yroslavnykolyshyn.github.io/liasse-legal/terms/"