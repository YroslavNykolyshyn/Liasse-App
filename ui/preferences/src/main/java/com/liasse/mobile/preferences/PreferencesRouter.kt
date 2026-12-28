package com.liasse.mobile.preferences

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.liasse.mobile.model.repository.auth.AuthState
import com.liasse.mobile.preferences.auth.clearGoogleCredentialState
import com.liasse.mobile.preferences.auth.requestGoogleIdToken
import com.liasse.mobile.preferences.goodreads.GoodreadsImportDialog
import com.liasse.mobile.preferences.goodreads.GoodreadsImportUIAction
import com.liasse.mobile.preferences.goodreads.GoodreadsImportViewModel
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

@Composable
fun PreferencesRouter(
    viewModel: SettingsViewModel = hiltViewModel(),
    goodreadsImportViewModel: GoodreadsImportViewModel = hiltViewModel(),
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

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        uri?.let { viewModel.onAction(PreferencesUIAction.OnProfilePhotoPicked(it)) }
    }

    val goodreadsImportState by goodreadsImportViewModel.uiState.collectAsStateWithLifecycle()
    val goodreadsFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { goodreadsImportViewModel.onAction(GoodreadsImportUIAction.OnFilePicked(it)) }
    }

    var wasSignedIn by remember { mutableStateOf(false) }
    LaunchedEffect(state.account.auth) {
        val auth = state.account.auth
        if (wasSignedIn && auth is AuthState.SignedOut) {
            activity?.let { host ->
                try {
                    clearGoogleCredentialState(host)
                } catch (e: ClearCredentialException) {
                    Log.w(TAG, "Failed to clear credential state", e)
                }
            }
        }
        if (auth !is AuthState.Loading) wasSignedIn = auth is AuthState.SignedIn
    }

    val feedbackSubject = stringResource(R.string.feedback_email_subject)
    val noEmailAppMessage = stringResource(R.string.no_email_app, SUPPORT_EMAIL)

    PreferencesScreen(
        uiState = state,
        onAction = { action ->
            when (action) {
                PreferencesUIAction.OnPrivacyPolicyClick -> openUri(PRIVACY_POLICY_URI)

                PreferencesUIAction.OnAboutClick -> openUri(ABOUT_URI)

                PreferencesUIAction.OnContactClick -> {
                    if (!openEmail(SUPPORT_EMAIL, feedbackSubject)) {
                        Toast.makeText(
                            context,
                            noEmailAppMessage,
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }

                PreferencesUIAction.OnGoodreadsImportClick ->
                    goodreadsImportViewModel.onAction(GoodreadsImportUIAction.OnOpen)

                PreferencesUIAction.OnGoogleSignInClick -> signInWithGoogle()

                PreferencesUIAction.OnFailedTaskRetry -> {
                    val retrySignIn = state.account.failedTask == AccountTask.SignIn
                    viewModel.onAction(action)
                    if (retrySignIn) signInWithGoogle()
                }

                PreferencesUIAction.OnEditAvatarClick -> photoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )

                else -> viewModel.onAction(action)
            }
        },
    )
    GoodreadsImportDialog(
        uiState = goodreadsImportState,
        onChooseFile = { goodreadsFilePicker.launch(CSV_MIME_TYPES) },
        onDismiss = { goodreadsImportViewModel.onAction(GoodreadsImportUIAction.OnDismiss) },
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
private val CSV_MIME_TYPES =
    arrayOf("text/*", "application/csv", "application/vnd.ms-excel", "application/octet-stream")
private const val SUPPORT_EMAIL = "yaroslav.nyko@email.com"
private const val PRIVACY_POLICY_URI = "https://yroslavnykolyshyn.github.io/liasse-legal/privacy/"
private const val ABOUT_URI = "https://yroslavnykolyshyn.github.io/liasse-legal/terms/"
