package com.bc.preferences

import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bc.core.theme.AppTheme
import com.bc.core.theme.DMSerifDisplay
import com.bc.core.utils.bottomBarPadding
import com.bc.core.widgets.AppActionButton
import com.bc.core.widgets.ButtonStyle
import com.bc.model.repository.auth.AuthState
import com.bc.model.repository.sync.SyncStatus
import com.bc.model.repository.settings.AccentColor
import com.bc.model.repository.settings.ThemeMode
import kotlin.math.roundToInt

@Composable
fun PreferencesScreen(
    uiState: PreferencesUiState,
    onAction: (PreferencesUIAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var appearanceExpanded by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .bottomBarPadding()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SettingsHeader(
            onSecretTap = { onAction(PreferencesUIAction.OnEasterEggFound) },
        )

        Spacer(Modifier.height(4.dp))

        if (uiState.account.auth != AuthState.Unavailable) {
            AccountCard(account = uiState.account, onAction = onAction)
        }
        AppearanceCard(
            expanded = appearanceExpanded,
            onToggle = { appearanceExpanded = !appearanceExpanded },
            uiState = uiState,
            onAction = onAction,
        )
        SettingsNavItem(
            icon = Icons.Outlined.ChatBubbleOutline,
            title = "Contact",
            description = "Send feedback or report an issue.",
            onClick = { onAction(PreferencesUIAction.OnContactClick) },
        )
        SettingsNavItem(
            icon = Icons.Outlined.Shield,
            title = "Privacy Policy",
            description = "Learn how your data is handled.",
            onClick = { onAction(PreferencesUIAction.OnPrivacyPolicyClick) },
        )
        SettingsNavItem(
            icon = Icons.Outlined.Info,
            title = "Terms of Use",
            description = "Please review the terms of use.",
            onClick = { onAction(PreferencesUIAction.OnAboutClick) },
        )
    }
}

@Composable
private fun SettingsHeader(
    onSecretTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 112.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(AppTheme.colors.surfaceVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.55f)
                .align(Alignment.CenterStart)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "Make it yours",
                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = DMSerifDisplay),
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Customize the app to match your reading style.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }

        Image(
            painter = painterResource(R.drawable.book_education_food_svgrepo_com),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .height(98.dp)
                .padding(end = 34.dp)
                .repeatedTaps(onSecretTap),
            contentScale = ContentScale.Fit,
        )
    }
}

/**
 * Calls [onTriggered] after several quick taps. A raw pointer handler keeps the
 * hidden entry free of ripple and of click semantics.
 */
@Composable
private fun Modifier.repeatedTaps(onTriggered: () -> Unit): Modifier {
    val currentOnTriggered by rememberUpdatedState(onTriggered)
    var taps by remember { mutableIntStateOf(0) }
    var lastTapMillis by remember { mutableLongStateOf(0L) }

    return pointerInput(Unit) {
        detectTapGestures {
            val now = System.currentTimeMillis()
            taps = if (now - lastTapMillis <= EASTER_EGG_TAP_WINDOW_MILLIS) taps + 1 else 1
            lastTapMillis = now
            if (taps == EASTER_EGG_TAP_COUNT) {
                taps = 0
                currentOnTriggered()
            }
        }
    }
}

@Composable
private fun SettingsNavItem(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SettingsIconBox(icon)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = null,
            tint = colors.textSecondary,
        )
    }
}

@Composable
private fun SettingsIconBox(icon: ImageVector) {
    val colors = AppTheme.colors
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.primary),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.onPrimary,
            modifier = Modifier.size(28.dp),
        )
    }
}

@Composable
private fun AppearanceCard(
    expanded: Boolean,
    onToggle: () -> Unit,
    uiState: PreferencesUiState,
    onAction: (PreferencesUIAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val headerColor by animateColorAsState(
        targetValue = colors.surfaceVariant,
        label = "appearanceHeaderColor",
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        label = "appearanceChevron",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surfaceVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerColor)
                .clickable(onClick = onToggle)
                .semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SettingsIconBox(Icons.Outlined.Palette)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Appearance",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Customize the look and feel.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.rotate(chevronRotation),
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ThemeSection(
                    selected = uiState.themeMode,
                    onSelect = { onAction(PreferencesUIAction.OnThemeModeChanged(it)) },
                )

                HorizontalDivider(color = colors.border.copy(alpha = 0.5f))

                AccentSection(
                    selected = uiState.accentColor,
                    onSelect = { onAction(PreferencesUIAction.OnAccentColorChanged(it)) },
                )

                HorizontalDivider(color = colors.border.copy(alpha = 0.5f))

                FontSizeSection(
                    fontScale = uiState.fontScale,
                    onFontScaleChanged = { onAction(PreferencesUIAction.OnFontScaleChanged(it)) },
                )
            }
        }
    }
}

@Composable
private fun AccountAvatar(initial: Char?) {
    val colors = AppTheme.colors
    Box(
        modifier = Modifier
            .size(80.dp)
            .clip(CircleShape)
            .background(colors.primary),
        contentAlignment = Alignment.Center,
    ) {
        if (initial != null) {
            Text(
                text = initial.toString(),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.onPrimary,
                fontWeight = FontWeight.SemiBold,
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.AccountCircle,
                contentDescription = null,
                tint = colors.onPrimary,
                modifier = Modifier.size(40.dp),
            )
        }
    }
}

@Composable
private fun ConnectedStatus(paused: Boolean) {
    val colors = AppTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (paused) colors.errorColor else colors.primary),
        )
        Text(
            text = stringResource(if (paused) R.string.account_paused else R.string.account_connected),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun AccountCard(
    account: AccountUiState,
    onAction: (PreferencesUIAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val auth = account.auth

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surfaceVariant)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (auth is AuthState.SignedIn) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AccountAvatar(initial = auth.email?.firstOrNull()?.uppercaseChar())
                Text(
                    text = auth.email ?: stringResource(R.string.account_signed_in_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                ConnectedStatus(paused = account.sync.otherAccountData)
                Text(
                    text = syncStatusText(account.sync),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SettingsIconBox(Icons.Outlined.AccountCircle)

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.account_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.account_signed_out),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }
            }
        }

        if (account.isSignOutDialogVisible) {
            SignOutDialog(
                onConfirm = { onAction(PreferencesUIAction.OnSignOutConfirmed) },
                onDismiss = { onAction(PreferencesUIAction.OnSignOutDismissed) },
            )
        }

        account.unsyncedChanges?.let { count ->
            SignOutWithUnsyncedChangesDialog(
                count = count,
                onConfirm = { onAction(PreferencesUIAction.OnUnsyncedSignOutConfirmed) },
                onDismiss = { onAction(PreferencesUIAction.OnUnsyncedSignOutDismissed) },
            )
        }

        if (account.isReplaceDialogVisible) {
            ReplaceLocalDataDialog(
                onConfirm = { onAction(PreferencesUIAction.OnReplaceLocalDataConfirmed) },
                onDismiss = { onAction(PreferencesUIAction.OnReplaceLocalDataDismissed) },
            )
        }

        if (account.isDeleteDialogVisible) {
            DeleteAccountDialog(
                onConfirm = { onAction(PreferencesUIAction.OnDeleteAccountConfirmed) },
                onDismiss = { onAction(PreferencesUIAction.OnDeleteAccountDismissed) },
            )
        }

        account.errorMessage?.let { message ->
            Text(
                text = stringResource(message),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.errorColor,
            )
        }

        when {
            account.isBusy || auth == AuthState.Loading -> CircularProgressIndicator(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                color = colors.primary,
            )
            auth is AuthState.SignedIn -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (account.sync.otherAccountData) {
                    AppActionButton(
                        modifier = Modifier.fillMaxWidth(),
                        text = stringResource(R.string.account_replace_local_data),
                        onClick = { onAction(PreferencesUIAction.OnReplaceLocalDataClick) },
                    )
                } else if (!account.sync.isSyncing) {
                    AppActionButton(
                        modifier = Modifier.fillMaxWidth(),
                        text = stringResource(R.string.account_sync_now),
                        onClick = { onAction(PreferencesUIAction.OnSyncNowClick) },
                    )
                }
                AppActionButton(
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResource(R.string.account_sign_out),
                    style = ButtonStyle.White,
                    onClick = { onAction(PreferencesUIAction.OnSignOutClick) },
                )
                TextButton(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    onClick = { onAction(PreferencesUIAction.OnDeleteAccountClick) },
                ) {
                    Text(
                        text = stringResource(R.string.account_delete),
                        color = colors.errorColor,
                    )
                }
            }
            else -> AppActionButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(R.string.account_sign_in),
                onClick = { onAction(PreferencesUIAction.OnGoogleSignInClick) },
            )
        }
    }
}

@Composable
private fun SignOutDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.account_sign_out_title)) },
        text = { Text(stringResource(R.string.account_sign_out_message)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.account_sign_out),
                    color = AppTheme.colors.errorColor,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.account_cancel)) }
        },
    )
}

@Composable
private fun SignOutWithUnsyncedChangesDialog(
    count: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.account_sign_out_unsynced_title)) },
        text = {
            Text(pluralStringResource(R.plurals.account_sign_out_unsynced_message, count, count))
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.account_sign_out_unsynced_confirm),
                    color = AppTheme.colors.errorColor,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.account_cancel)) }
        },
    )
}

@Composable
private fun DeleteAccountDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.account_delete_title)) },
        text = { Text(stringResource(R.string.account_delete_message)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.account_delete_confirm),
                    color = AppTheme.colors.errorColor,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.account_cancel)) }
        },
    )
}

@Composable
private fun ReplaceLocalDataDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.account_replace_local_data_title)) },
        text = { Text(stringResource(R.string.account_replace_local_data_message)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.account_replace_local_data_confirm),
                    color = AppTheme.colors.errorColor,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.account_cancel)) }
        },
    )
}

@Composable
private fun syncStatusText(sync: SyncStatus): String {
    val lastSyncedAt = sync.lastSyncedAt
    return when {
        sync.otherAccountData -> stringResource(R.string.account_sync_other_account)
        sync.isSyncing -> stringResource(R.string.account_sync_syncing)
        lastSyncedAt == null -> stringResource(R.string.account_sync_never)
        else -> stringResource(
            R.string.account_sync_last,
            DateUtils.getRelativeTimeSpanString(
                lastSyncedAt,
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS,
            ),
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = AppTheme.colors.textPrimary,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun ThemeSection(
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("Theme")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ThemeMode.entries.forEach { mode ->
                ThemeChip(
                    modifier = Modifier.weight(1f),
                    label = mode.label,
                    icon = mode.icon,
                    selected = mode == selected,
                    onClick = { onSelect(mode) },
                )
            }
        }
    }
}

@Composable
private fun ThemeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(percent = 50)

    Row(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .background(
                if (selected) colors.surfaceVariant else colors.surfaceVariant.copy(alpha = 0.5f),
            )
            .then(
                if (selected) Modifier.border(1.5.dp, colors.primary, shape) else Modifier,
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = colors.textPrimary,
            maxLines = 1,
        )
    }
}

@Composable
private fun AccentSection(
    selected: AccentColor,
    onSelect: (AccentColor) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("Accent color")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AccentColor.entries.forEach { accent ->
                AccentSwatch(
                    accent = accent,
                    selected = accent == selected,
                    onClick = { onSelect(accent) },
                )
            }
        }
    }
}

@Composable
private fun AccentSwatch(
    accent: AccentColor,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val ringColor by animateColorAsState(
        targetValue = if (selected) accent.color else Color.Transparent,
        label = "swatchRing",
    )

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .semantics { contentDescription = accent.label }
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .border(2.dp, ringColor, CircleShape)
            .padding(5.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(accent.color),
        )
    }
}

@Composable
private fun FontSizeSection(
    fontScale: Float,
    onFontScaleChanged: (Float) -> Unit,
) {
    val colors = AppTheme.colors

    val sliderState = rememberSliderState(
        value = fontScale,
        steps = 3,
        trackRange = FontScaleRange
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle("Font size")

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "A",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )

            Slider(
                state = sliderState,
                onValueChange = { sliderState.value = it },
                modifier = Modifier.weight(1f),
                onValueChangeFinished = {
                    onFontScaleChanged((sliderState.value * 100).roundToInt() / 100f)
                },
                colors = SliderDefaults.colors(
                    thumbColor = colors.primary,
                    activeTrackColor = colors.primary,
                    inactiveTrackColor = colors.border,
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent,
                ),
            )

            Text(
                text = "A",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
            )
        }
    }
}

private val ThemeMode.label: String
    get() = when (this) {
        ThemeMode.SYSTEM -> "System"
        ThemeMode.LIGHT -> "Light"
        ThemeMode.DARK -> "Dark"
    }

private val ThemeMode.icon: ImageVector
    get() = when (this) {
        ThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
        ThemeMode.LIGHT -> Icons.Default.LightMode
        ThemeMode.DARK -> Icons.Default.DarkMode
    }

private val AccentColor.color: Color
    get() = when (this) {
        AccentColor.BROWN -> Color(0xFF7A4B32)
        AccentColor.BLUE -> Color(0xFF6F8EAD)
        AccentColor.GREEN -> Color(0xFF6FA57F)
        AccentColor.PINK -> Color(0xFFB95C84)
        AccentColor.PURPLE -> Color(0xFF9B6BC9)
    }

private val AccentColor.label: String
    get() = name.lowercase().replaceFirstChar { it.uppercase() }

private val FontScaleRange = 0.8f..1.2f

private const val EASTER_EGG_TAP_COUNT = 5
private const val EASTER_EGG_TAP_WINDOW_MILLIS = 800L
