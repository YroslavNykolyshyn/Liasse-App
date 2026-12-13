package com.bc.preferences.auth

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

internal data class GoogleSignInResult(val idToken: String, val rawNonce: String)

/** Shows Google's account chooser. [context] must be an Activity. */
internal suspend fun requestGoogleIdToken(context: Context, webClientId: String): GoogleSignInResult {
    val rawNonce = newRawNonce()
    val option = GetSignInWithGoogleOption.Builder(webClientId)
        .setNonce(sha256Hex(rawNonce))
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(option)
        .build()

    val credential = CredentialManager.create(context).getCredential(context, request).credential
    check(
        credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL,
    ) { "Unexpected credential type: ${credential.type}" }

    return GoogleSignInResult(
        idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken,
        rawNonce = rawNonce,
    )
}

/** Lets the user pick a different account next time. */
internal suspend fun clearGoogleCredentialState(context: Context) {
    CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
}
