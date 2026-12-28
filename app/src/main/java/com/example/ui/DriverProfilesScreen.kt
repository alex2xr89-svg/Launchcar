package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.launcher.DriverProfile
import com.example.launcher.DriverProfileRepository
import com.example.launcher.DriverProfilesState
import com.example.launcher.LauncherSettingsState

@Composable
internal fun DriverProfilesSubScreenContent(
    profilesState: DriverProfilesState,
    onSwitchProfile: (String) -> Unit,
    onCreateProfile: (name: String, avatarColorHex: Long, copyCurrentSettings: Boolean) -> Unit,
    onUpdateProfile: (profileId: String, newName: String, avatarColorHex: Long) -> Unit,
    onDeleteProfile: (String) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<DriverProfile?>(null) }
    var deletingProfile by remember { mutableStateOf<DriverProfile?>(null) }

    val canCreateMore = profilesState.profiles.size < DriverProfileRepository.MAX_PROFILES
    val canDelete = profilesState.profiles.size > 1

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        val headerShape = RoundedCornerShape(18.dp)
        Surface(
            color = Color.Transparent,
            shape = headerShape,
            border = veloGlassBorderStroke(cardOpacity = 0.62f),
            modifier = Modifier
                .fillMaxWidth()
                .veloGlassBackdrop(
                    baseColor = MaterialTheme.colorScheme.surface,
                    cardOpacity = 0.62f,
                    accentColor = MaterialTheme.colorScheme.primary,
                    shape = headerShape,
                    cornerRadiusDp = 18.dp
                )
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.profiles_intro_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.profiles_intro_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = { showCreateDialog = true },
                    enabled = canCreateMore,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("profiles_create_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.profiles_new_button))
                }
            }
        }

        profilesState.profiles.forEach { profile ->
            val isActive = profile.id == profilesState.activeProfile?.id
            DriverProfileCard(
                profile = profile,
                isActive = isActive,
                canDelete = canDelete,
                onSelect = { onSwitchProfile(profile.id) },
                onEdit = { editingProfile = profile },
                onDelete = { deletingProfile = profile }
            )
        }
    }

    if (showCreateDialog) {
        val nextColor = DriverProfileRepository.PROFILE_COLORS[
            profilesState.profiles.size % DriverProfileRepository.PROFILE_COLORS.size
        ]
        DriverProfileEditorDialog(
            title = stringResource(R.string.profiles_create_dialog_title),
            confirmLabel = stringResource(R.string.profiles_create_confirm),
            initialName = "Conductor ${profilesState.profiles.size + 1}",
            initialColorHex = nextColor,
            showCopySwitch = true,
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, color, copyCurrent ->
                onCreateProfile(name, color, copyCurrent)
                showCreateDialog = false
            }
        )
    }

    editingProfile?.let { profile ->
        DriverProfileEditorDialog(
            title = stringResource(R.string.profiles_edit_dialog_title),
            confirmLabel = stringResource(R.string.voice_ai_name_save),
            initialName = profile.name,
            initialColorHex = profile.avatarColorHex,
            showCopySwitch = false,
            onDismiss = { editingProfile = null },
            onConfirm = { name, color, _ ->
                onUpdateProfile(profile.id, name, color)
                editingProfile = null
            }
        )
    }

    deletingProfile?.let { profile ->
        AlertDialog(
            onDismissRequest = { deletingProfile = null },
            title = {
                Text(text = stringResource(R.string.profiles_delete_dialog_title))
            },
            text = {
                Text(
                    text = stringResource(R.string.profiles_delete_dialog_body, profile.name)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProfile(profile.id)
                        deletingProfile = null
                    },
                    modifier = Modifier.testTag("profiles_delete_confirm_button")
                ) {
                    Text(text = stringResource(R.string.profiles_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingProfile = null }) {
                    Text(text = stringResource(R.string.profiles_cancel))
                }
            }
        )
    }
}

@Composable
private fun DriverProfileCard(
    profile: DriverProfile,
    isActive: Boolean,
    canDelete: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val avatarColor = Color(profile.avatarColorHex)
    val cardShape = RoundedCornerShape(18.dp)
    val transparencyPct = LauncherSettingsState.transparencyPercent(profile.snapshot.cardOpacity)

    Surface(
        onClick = onSelect,
        color = Color.Transparent,
        shape = cardShape,
        border = veloGlassBorderStroke(
            accentColor = if (isActive) avatarColor else MaterialTheme.colorScheme.primary,
            isNeonAccent = isActive,
            cardOpacity = 0.62f
        ),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .veloGlassBackdrop(
                baseColor = MaterialTheme.colorScheme.surface,
                cardOpacity = 0.62f,
                accentColor = if (isActive) avatarColor else MaterialTheme.colorScheme.primary,
                shape = cardShape,
                isNeonAccent = isActive,
                cornerRadiusDp = 18.dp
            )
            .testTag("profile_card_${profile.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(avatarColor.copy(alpha = if (isActive) 0.28f else 0.16f))
                    .border(
                        width = if (isActive) 2.dp else 1.dp,
                        color = avatarColor,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = profile.initials,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = avatarColor
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = profile.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isActive) {
                        Surface(
                            color = avatarColor.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, avatarColor.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = avatarColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = stringResource(R.string.profiles_active_badge),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = avatarColor
                                )
                            }
                        }
                    }
                }
                val accentLabel = profile.snapshot.accentStyle.storageKey
                    .replace('_', ' ')
                    .split(' ')
                    .joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }
                Text(
                    text = stringResource(
                        R.string.profiles_summary_line,
                        profile.snapshot.visibleCardCount,
                        profile.snapshot.photoCount,
                        transparencyPct,
                        accentLabel
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("profile_edit_${profile.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = stringResource(R.string.profiles_edit_desc, profile.name),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (canDelete) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("profile_delete_${profile.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.profiles_delete_desc, profile.name),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun DriverProfileEditorDialog(
    title: String,
    confirmLabel: String,
    initialName: String,
    initialColorHex: Long,
    showCopySwitch: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (name: String, colorHex: Long, copyCurrent: Boolean) -> Unit
) {
    var nameDraft by remember(initialName) { mutableStateOf(initialName) }
    var selectedColor by remember(initialColorHex) { mutableLongStateOf(initialColorHex) }
    var copyCurrent by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = {
                        if (it.length <= DriverProfileRepository.MAX_PROFILE_NAME_LENGTH) {
                            nameDraft = it
                        }
                    },
                    singleLine = true,
                    label = { Text(text = stringResource(R.string.profiles_name_label)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profiles_name_input")
                )

                Text(
                    text = stringResource(R.string.profiles_color_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                SimpleFlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalSpacing = 10.dp,
                    verticalSpacing = 10.dp
                ) {
                    DriverProfileRepository.PROFILE_COLORS.forEachIndexed { idx, hex ->
                        val color = Color(hex)
                        val isSelected = selectedColor == hex
                        val cd = stringResource(R.string.profiles_color_option_desc, idx + 1)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(color.copy(alpha = if (isSelected) 0.95f else 0.65f))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = hex }
                                .semantics { contentDescription = cd },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (showCopySwitch) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { copyCurrent = !copyCurrent },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = stringResource(R.string.profiles_copy_current_label),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.profiles_copy_current_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = copyCurrent,
                            onCheckedChange = { copyCurrent = it },
                            modifier = Modifier.testTag("profiles_copy_current_switch")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(nameDraft, selectedColor, copyCurrent) },
                modifier = Modifier.testTag("profiles_editor_confirm_button")
            ) {
                Text(text = confirmLabel)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.profiles_cancel))
            }
        }
    )
}
