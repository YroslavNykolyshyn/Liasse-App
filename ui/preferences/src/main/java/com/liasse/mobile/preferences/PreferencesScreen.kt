package com.liasse.mobile.preferences

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.core.utils.bottomBarPadding
import com.liasse.mobile.core.widgets.AppActionButton
import com.liasse.mobile.core.widgets.ButtonStyle
import com.liasse.mobile.model.repository.auth.AuthState
import com.liasse.mobile.model.repository.settings.AccentColor
import com.liasse.mobile.model.repository.settings.ThemeMode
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
            .padding(horizontal = AppTheme.dimensions.paddingMedium, vertical = AppTheme.dimensions.paddingMedium),
        verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingSmall),
    ) {
        ProfileCard(
            account = uiState.account,
            profilePhotoPath = uiState.profilePhotoPath,
            onAction = onAction,
            onSecretTap = { onAction(PreferencesUIAction.OnEasterEggFound) },
        )
        AppearanceCard(
            expanded = appearanceExpanded,
            onToggle = { appearanceExpanded = !appearanceExpanded },
            uiState = uiState,
            onAction = onAction,
        )
        if (uiState.account.auth != AuthState.Unavailable) {
            AiFeaturesItem(
                isEnabled = uiState.isAiEnabled,
                onEnabledChange = { onAction(PreferencesUIAction.OnAiEnabledChanged(it)) },
            )
        }
        SettingsNavItem(
            icon = Icons.Outlined.FileDownload,
            title = stringResource(R.string.goodreads_import),
            description = stringResource(R.string.goodreads_import_description),
            trailingIcon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            onClick = { onAction(PreferencesUIAction.OnGoodreadsImportClick) },
        )
        SettingsNavItem(
            icon = Icons.AutoMirrored.Outlined.HelpOutline,
            title = stringResource(R.string.preferences_guide),
            description = stringResource(R.string.preferences_guide_description),
            trailingIcon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            onClick = { onAction(PreferencesUIAction.OnGuideClick) },
        )
        SettingsNavItem(
            icon = Icons.Outlined.ChatBubbleOutline,
            title = stringResource(R.string.preferences_contact),
            description = stringResource(R.string.preferences_contact_description),
            onClick = { onAction(PreferencesUIAction.OnContactClick) },
        )
        SettingsNavItem(
            icon = Icons.Outlined.Shield,
            title = stringResource(R.string.preferences_privacy),
            description = stringResource(R.string.preferences_privacy_description),
            onClick = { onAction(PreferencesUIAction.OnPrivacyPolicyClick) },
        )
        SettingsNavItem(
            icon = Icons.Outlined.Info,
            title = stringResource(R.string.preferences_terms),
            description = stringResource(R.string.preferences_terms_description),
            onClick = { onAction(PreferencesUIAction.OnAboutClick) },
        )
        if (uiState.account.auth is AuthState.SignedIn) {
            TextButton(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                enabled = !uiState.account.isBusy,
                onClick = { onAction(PreferencesUIAction.OnDeleteAccountClick) },
            ) {
                Text(
                    text = stringResource(R.string.account_delete),
                    color = AppTheme.colors.errorColor,
                )
            }
        }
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
    trailingIcon: ImageVector = Icons.AutoMirrored.Filled.OpenInNew,
) {
    val colors = AppTheme.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppTheme.dimensions.cornerRadiusMedium))
            .background(colors.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = AppTheme.dimensions.paddingMedium, vertical = AppTheme.dimensions.paddingRegular),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingMedium),
    ) {
        SettingsIconBox(icon)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingTinyExtra),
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
            imageVector = trailingIcon,
            contentDescription = null,
            tint = colors.textSecondary,
        )
    }
}

@Composable
private fun AiFeaturesItem(
    isEnabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppTheme.dimensions.cornerRadiusMedium))
            .background(colors.surfaceVariant)
            .toggleable(value = isEnabled, role = Role.Switch, onValueChange = onEnabledChange)
            .padding(horizontal = AppTheme.dimensions.paddingMedium, vertical = AppTheme.dimensions.paddingRegular),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingMedium),
    ) {
        SettingsIconBox(Icons.Outlined.PhotoCamera)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingTinyExtra),
        ) {
            Text(
                text = stringResource(R.string.preferences_ai),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.preferences_ai_description),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }

        Switch(
            checked = isEnabled,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onPrimary,
                checkedTrackColor = colors.primary,
            ),
        )
    }
}

@Composable
private fun SettingsIconBox(icon: ImageVector) {
    val colors = AppTheme.colors
    Box(
        modifier = Modifier
            .size(AppTheme.dimensions.settingsIconBoxSize)
            .clip(RoundedCornerShape(AppTheme.dimensions.cornerRadiusSmall))
            .background(colors.primary),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.onPrimary,
            modifier = Modifier.size(AppTheme.dimensions.iconSizeRegular),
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
    val expandedState = stringResource(if (expanded) R.string.state_expanded else R.string.state_collapsed)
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
            .clip(RoundedCornerShape(AppTheme.dimensions.cornerRadiusMedium))
            .background(colors.surfaceVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerColor)
                .clickable(onClick = onToggle)
                .semantics { stateDescription = expandedState }
                .padding(horizontal = AppTheme.dimensions.paddingMedium, vertical = AppTheme.dimensions.paddingRegular),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingMedium),
        ) {
            SettingsIconBox(Icons.Outlined.Palette)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingTinyExtra),
            ) {
                Text(
                    text = stringResource(R.string.preferences_appearance),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.preferences_appearance_description),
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
                    .padding(
                        horizontal = AppTheme.dimensions.paddingExtraMedium,
                        vertical = AppTheme.dimensions.paddingMedium,
                    ),
                verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingMedium),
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
private fun ProfileAvatar(
    name: String?,
    photo: String?,
    onEditClick: () -> Unit,
) {
    val colors = AppTheme.colors
    val changePhotoDescription = stringResource(R.string.change_photo)

    Box(modifier = Modifier.size(AppTheme.dimensions.avatarContainerSize)) {
        Box(
            modifier = Modifier
                .size(AppTheme.dimensions.avatarSize)
                .align(Alignment.Center)
                .clip(CircleShape)
                .background(colors.primary),
            contentAlignment = Alignment.Center,
        ) {
            val initial = name?.firstOrNull()?.uppercaseChar()
            if (initial != null) {
                Text(
                    text = initial.toString(),
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.onPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.AccountCircle,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(AppTheme.dimensions.iconSizeMedium),
                )
            }
            if (photo != null) {
                AsyncImage(
                    model = photo,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
        }

        Box(
            modifier = Modifier
                .size(AppTheme.dimensions.avatarEditButtonSize)
                .align(Alignment.BottomEnd)
                .clip(CircleShape)
                .background(colors.surface)
                .border(AppTheme.dimensions.dividerSize, colors.textSecondary.copy(alpha = 0.3f), CircleShape)
                .clickable(onClick = onEditClick)
                .semantics { contentDescription = changePhotoDescription },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Edit,
                contentDescription = null,
                tint = colors.textPrimary,
                modifier = Modifier.size(AppTheme.dimensions.iconSizeMini),
            )
        }
    }
}

@Composable
private fun SignInStatus(signedIn: Boolean) {
    val colors = AppTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingCompact),
    ) {
        Box(
            modifier = Modifier
                .size(AppTheme.dimensions.statusDotSize)
                .clip(CircleShape)
                .background(if (signedIn) colors.primary else colors.textSecondary),
        )
        Text(
            text = stringResource(
                if (signedIn) R.string.profile_status_signed_in else R.string.profile_status_signed_out,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun ProfileCard(
    account: AccountUiState,
    profilePhotoPath: String?,
    onAction: (PreferencesUIAction) -> Unit,
    onSecretTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val auth = account.auth
    val signedIn = auth as? AuthState.SignedIn
    val displayName = signedIn?.name ?: signedIn?.email

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppTheme.dimensions.cornerRadiusMedium))
            .background(colors.surfaceVariant)
            .padding(horizontal = AppTheme.dimensions.paddingMedium, vertical = AppTheme.dimensions.paddingExtraMedium),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingNarrow),
    ) {
        ProfileAvatar(
            name = displayName,
            photo = profilePhotoPath ?: signedIn?.avatarUrl,
            onEditClick = { onAction(PreferencesUIAction.OnEditAvatarClick) },
        )

        Text(
            modifier = Modifier.repeatedTaps(onSecretTap),
            text = displayName ?: stringResource(R.string.profile_name_guest),
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        SignInStatus(signedIn = signedIn != null)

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

        if (account.isDeleteDialogVisible) {
            DeleteAccountDialog(
                onConfirm = { onAction(PreferencesUIAction.OnDeleteAccountConfirmed) },
                onDismiss = { onAction(PreferencesUIAction.OnDeleteAccountDismissed) },
            )
        }

        if (account.isReplaceDialogVisible) {
            ReplaceLocalDataDialog(
                onConfirm = { onAction(PreferencesUIAction.OnReplaceLocalDataConfirmed) },
                onDismiss = { onAction(PreferencesUIAction.OnReplaceLocalDataDismissed) },
            )
        }

        account.failedTask?.let { task ->
            AccountTaskFailedDialog(
                message = task.errorMessage,
                onRetry = { onAction(PreferencesUIAction.OnFailedTaskRetry) },
                onDismiss = { onAction(PreferencesUIAction.OnFailedTaskDismissed) },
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
                color = colors.primary,
            )

            signedIn != null -> Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingSmall),
            ) {
                if (account.sync.otherAccountData) {
                    AppActionButton(
                        modifier = Modifier.fillMaxWidth(),
                        text = stringResource(R.string.account_replace_local_data),
                        onClick = { onAction(PreferencesUIAction.OnReplaceLocalDataClick) },
                    )
                }
                AppActionButton(
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResource(R.string.account_sign_out),
                    style = ButtonStyle.White,
                    onClick = { onAction(PreferencesUIAction.OnSignOutClick) },
                )
            }

            auth == AuthState.Unavailable -> Unit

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
private fun AccountTaskFailedDialog(
    @StringRes message: Int,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.account_error_title)) },
        text = { Text(stringResource(message)) },
        confirmButton = {
            TextButton(onClick = onRetry) { Text(stringResource(R.string.account_try_again)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.account_cancel)) }
        },
    )
}

private val AccountTask.errorMessage: Int
    get() = when (this) {
        AccountTask.SignIn -> R.string.account_error_sign_in
        AccountTask.SignOut, AccountTask.SignOutDiscardingChanges -> R.string.account_error_sign_out
        AccountTask.DeleteAccount -> R.string.account_error_delete
        AccountTask.ReplaceLocalData -> R.string.account_error_replace_local_data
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
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingExtraSmall)) {
        SectionTitle(stringResource(R.string.preferences_theme))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingNarrow),
        ) {
            ThemeMode.entries.forEach { mode ->
                ThemeChip(
                    modifier = Modifier.weight(1f),
                    label = stringResource(mode.label),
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
            .height(AppTheme.dimensions.minTouchTarget)
            .clip(shape)
            .background(
                if (selected) colors.surfaceVariant else colors.surfaceVariant.copy(alpha = 0.5f),
            )
            .then(
                if (selected) {
                    Modifier.border(
                        AppTheme.dimensions.borderWidthMedium,
                        colors.primary,
                        shape,
                    )
                } else {
                    Modifier
                },
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = AppTheme.dimensions.paddingSmall),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(AppTheme.dimensions.iconSizeSmall),
        )
        Spacer(Modifier.width(AppTheme.dimensions.paddingSmall))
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
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingExtraSmall)) {
        SectionTitle(stringResource(R.string.preferences_accent_color))
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingExtraSmall)) {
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
    val accentLabel = stringResource(accent.label)
    val ringColor by animateColorAsState(
        targetValue = if (selected) accent.color else Color.Transparent,
        label = "swatchRing",
    )

    Box(
        modifier = Modifier
            .size(AppTheme.dimensions.minTouchTarget)
            .clip(CircleShape)
            .semantics { contentDescription = accentLabel }
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .border(AppTheme.dimensions.borderWidthThick, ringColor, CircleShape)
            .padding(AppTheme.dimensions.paddingMini),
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
        trackRange = FontScaleRange,
    )

    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingSmall)) {
        SectionTitle(stringResource(R.string.preferences_font_size))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingExtraSmall),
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
                    activeTickColor = colors.surface,
                    inactiveTickColor = colors.textSecondary,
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

@get:StringRes
private val ThemeMode.label: Int
    get() = when (this) {
        ThemeMode.SYSTEM -> R.string.theme_system
        ThemeMode.LIGHT -> R.string.theme_light
        ThemeMode.DARK -> R.string.theme_dark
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

@get:StringRes
private val AccentColor.label: Int
    get() = when (this) {
        AccentColor.BROWN -> R.string.accent_brown
        AccentColor.BLUE -> R.string.accent_blue
        AccentColor.GREEN -> R.string.accent_green
        AccentColor.PINK -> R.string.accent_pink
        AccentColor.PURPLE -> R.string.accent_purple
    }

private val FontScaleRange = 0.8f..1.2f

private const val EASTER_EGG_TAP_COUNT = 5
private const val EASTER_EGG_TAP_WINDOW_MILLIS = 800L
