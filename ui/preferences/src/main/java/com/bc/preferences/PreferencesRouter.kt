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
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.net.toUri

@Composable
fun PreferencesRouter(
    onNavigateToPrivacy: () -> Unit,
    onNavigateToAbout: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val openEmail = rememberOpenEmail()

    PreferencesScreen(
        uiState = state,
        onAction = { action ->
            when (action) {
                PreferencesUIAction.OnPrivacyPolicyClick -> onNavigateToPrivacy()
                PreferencesUIAction.OnAboutClick -> onNavigateToAbout()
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

private const val SUPPORT_EMAIL = "yaroslav.nyko@email.com"

fun Context.openEmail(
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
fun rememberOpenEmail(): (email: String, subject: String) -> Boolean {
    val context = LocalContext.current
    return remember(context) {
        { email, subject -> context.openEmail(email, subject) }
    }
}