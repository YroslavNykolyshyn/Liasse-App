package com.liasse.mobile.core.widgets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import com.liasse.mobile.core.R
import com.liasse.mobile.core.theme.AppTheme
import com.liasse.mobile.core.theme.DMSerifDisplay
import com.liasse.mobile.core.utils.localizedName
import com.liasse.mobile.model.BookGenre
import com.liasse.mobile.model.BookGenres

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookGenreBottomSheet(
    genres: List<BookGenre>,
    selectedGenreId: String?,
    onGenreSelected: (String?) -> Unit,
    onAddCustomGenre: (String) -> Unit,
    onDeleteCustomGenre: (String) -> Unit,
    onDismiss: () -> Unit,
    isSaving: Boolean = false,
    isDeleting: Boolean = false,
) {
    var draftGenreId by rememberSaveable(selectedGenreId) {
        mutableStateOf(selectedGenreId)
    }

    var isAddingCustomGenre by rememberSaveable {
        mutableStateOf(false)
    }

    var customGenreInput by rememberSaveable {
        mutableStateOf("")
    }

    var genreToDeleteId by remember {
        mutableStateOf<String?>(null)
    }

    val predefinedGenres = BookGenres.predefined

    val customGenres = remember(genres, predefinedGenres) {
        genres.filterNot { genre ->
            predefinedGenres.any { it.id == genre.id }
        }
    }

    val genreToDelete = customGenres.firstOrNull {
        it.id == genreToDeleteId
    }

    val isBusy = isSaving || isDeleting

    val normalizedName = customGenreInput.trim()

    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Expanded,
        enabledValues = setOf(
            SheetValue.Hidden,
            SheetValue.Expanded,
        ),
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AppTheme.colors.surface,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = AppTheme.colors.border,
            )
        },
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding(),
            contentPadding = PaddingValues(
                start = AppTheme.dimensions.paddingExtraMedium,
                end = AppTheme.dimensions.paddingExtraMedium,
                bottom = AppTheme.dimensions.paddingBig,
            ),
            verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingMedium),
        ) {
            // Header
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingTiny),
                ) {
                    Text(
                        text = stringResource(R.string.genre_sheet_title),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = DMSerifDisplay,
                        ),
                        color = AppTheme.colors.textPrimary,
                    )

                    Text(
                        text = stringResource(R.string.genre_sheet_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Predefined genres
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingNarrow),
                ) {
                    Text(
                        text = stringResource(R.string.genre_sheet_predefined),
                        style = MaterialTheme.typography.titleSmall,
                        color = AppTheme.colors.textPrimary,
                    )

                    FlowRow(
                        modifier = Modifier.selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingSmall),
                        verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingSmall),
                    ) {
                        GenreTile(
                            label = stringResource(R.string.genre_none),
                            selected = draftGenreId == null,
                            enabled = !isBusy,
                            onClick = {
                                draftGenreId = null
                            },
                        )

                        predefinedGenres.forEach { genre ->
                            val selected = draftGenreId == genre.id

                            GenreTile(
                                label = genre.localizedName(),
                                selected = selected,
                                enabled = !isBusy,
                                onClick = {
                                    draftGenreId = genre.id
                                },
                            )
                        }
                    }
                }
            }

            // Custom genres
            if (customGenres.isNotEmpty()) {
                item {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingNarrow),
                    ) {
                        Text(
                            text = stringResource(R.string.genre_sheet_custom),
                            style = MaterialTheme.typography.titleSmall,
                            color = AppTheme.colors.textPrimary,
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingSmall),
                            verticalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingSmall),
                        ) {
                            customGenres.forEach { genre ->
                                CustomGenreTile(
                                    label = genre.localizedName(),
                                    selected = draftGenreId == genre.id,
                                    enabled = !isBusy,
                                    onClick = {
                                        draftGenreId = genre.id
                                    },
                                    onDelete = {
                                        genreToDeleteId = genre.id
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Add custom genre
            item {
                if (isAddingCustomGenre) {
                    CustomGenreField(
                        value = customGenreInput,
                        onValueChange = {
                            customGenreInput = it
                        },
                        onConfirm = {
                            val name = customGenreInput.trim()

                            val alreadyExists = genres.any {
                                it.name.equals(
                                    normalizedName,
                                    ignoreCase = true,
                                )
                            }

                            if (name.isNotEmpty() && !alreadyExists && !isBusy) {
                                onAddCustomGenre(name)
                                customGenreInput = ""
                                isAddingCustomGenre = false
                            }
                        },
                        onCancel = {
                            customGenreInput = ""
                            isAddingCustomGenre = false
                        },
                    )
                } else {
                    OutlinedButton(
                        onClick = {
                            isAddingCustomGenre = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isBusy,
                        shape = RoundedCornerShape(AppTheme.dimensions.cornerRadiusExtraSmall),
                        border = BorderStroke(
                            AppTheme.dimensions.dividerSize,
                            AppTheme.colors.border,
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = AppTheme.colors.primary,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                        )

                        Spacer(Modifier.width(AppTheme.dimensions.paddingSmall))

                        Text(stringResource(R.string.genre_add_custom))
                    }
                }
            }

            // Save
            item {
                Button(
                    onClick = {
                        onGenreSelected(draftGenreId)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isBusy &&
                        draftGenreId != selectedGenreId,
                    shape = RoundedCornerShape(AppTheme.dimensions.cornerRadiusButton),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppTheme.colors.primary,
                    ),
                ) {
                    Text(stringResource(R.string.genre_save))
                }
            }

            if (isSaving || isDeleting) {
                item {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = AppTheme.colors.primary,
                    )
                }
            }
        }
    }

    // Delete confirmation
    genreToDelete?.let { genre ->
        AlertDialog(
            onDismissRequest = {
                if (!isDeleting) {
                    genreToDeleteId = null
                }
            },
            containerColor = AppTheme.colors.surface,
            title = {
                Text(stringResource(R.string.genre_delete_title))
            },
            text = {
                Text(
                    stringResource(R.string.genre_delete_message, genre.localizedName()),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !isDeleting,
                    onClick = {
                        onDeleteCustomGenre(genre.id)

                        if (draftGenreId == genre.id) {
                            draftGenreId = null
                        }

                        genreToDeleteId = null
                    },
                ) {
                    Text(
                        stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isDeleting,
                    onClick = {
                        genreToDeleteId = null
                    },
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
fun GenreTile(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    outlined: Boolean = false,
    leadingIcon: ImageVector? = null,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(AppTheme.dimensions.cornerRadiusExtraSmall)
    val background = when {
        selected -> AppTheme.colors.primary
        else -> Color.Transparent
    }
    val textColor = when {
        selected -> Color.White
        else -> AppTheme.colors.primary
    }
    val borderColor = when {
        selected -> Color.Transparent
        outlined -> colors.outline
        else -> AppTheme.colors.primary
    }

    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.4f)
            .clip(shape)
            .background(background)
            .border(AppTheme.dimensions.dividerSize, borderColor, shape)
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.Checkbox,
                onClick = onClick,
            )
            .padding(horizontal = AppTheme.dimensions.paddingRegular, vertical = AppTheme.dimensions.paddingNarrow),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingCompact),
    ) {
        when {
            selected -> Icon(
                Icons.Default.Check,
                contentDescription = null,
                modifier = Modifier.size(AppTheme.dimensions.iconSizeMini),
                tint = Color.White,
            )

            leadingIcon != null -> Icon(
                leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(AppTheme.dimensions.iconSizeMini),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = textColor,
        )
    }
}

@Composable
fun CustomGenreField(
    value: String,
    onValueChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester),
            singleLine = true,
            label = { Text(stringResource(R.string.genre_custom_label)) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onConfirm() }),
            trailingIcon = {
                IconButton(onClick = onConfirm, enabled = value.isNotBlank()) {
                    Icon(Icons.Default.Check, contentDescription = stringResource(R.string.genre_add))
                }
            },
        )
        IconButton(onClick = onCancel) {
            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_cancel))
        }
    }
}

@Composable
fun CustomGenreTile(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(AppTheme.dimensions.cornerRadiusExtraSmall)

    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.4f)
            .clip(shape)
            .background(
                if (selected) {
                    AppTheme.colors.primary
                } else {
                    Color.Transparent
                },
            )
            .border(
                width = AppTheme.dimensions.dividerSize,
                color = if (selected) {
                    Color.Transparent
                } else {
                    AppTheme.colors.primary
                },
                shape = shape,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .selectable(
                    selected = selected,
                    enabled = enabled,
                    role = Role.RadioButton,
                    onClick = onClick,
                )
                .padding(
                    start = AppTheme.dimensions.paddingRegular,
                    top = AppTheme.dimensions.paddingNarrow,
                    bottom = AppTheme.dimensions.paddingNarrow,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.dimensions.paddingCompact),
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(AppTheme.dimensions.iconSizeMini),
                    tint = Color.White,
                )
            }

            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) {
                    Color.White
                } else {
                    AppTheme.colors.primary
                },
            )
        }

        IconButton(
            onClick = onDelete,
            enabled = enabled,
            modifier = Modifier.size(AppTheme.dimensions.iconButtonSizeSmall),
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(R.string.genre_delete_description, label),
                modifier = Modifier.size(AppTheme.dimensions.iconSizeMini),
                tint = if (selected) {
                    Color.White
                } else {
                    MaterialTheme.colorScheme.error
                },
            )
        }
    }
}
