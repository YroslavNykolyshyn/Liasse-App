package com.bc.preferences

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.net.toUri

@Composable
fun PreferencesRouter(
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val openEmail = rememberOpenEmail()
    val openUri = rememberOpenUri()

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
                else -> viewModel.onAction(action)
            }
        },
    )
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

private const val SUPPORT_EMAIL = "yaroslav.nyko@email.com"
private const val PRIVACY_POLICY_URI = "https://yroslavnykolyshyn.github.io/liasse-legal/privacy/"
private const val ABOUT_URI = "https://yroslavnykolyshyn.github.io/liasse-legal/terms/"