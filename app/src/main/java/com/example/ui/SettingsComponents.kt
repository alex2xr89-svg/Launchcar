package com.example.ui

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhonelinkSetup
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.launcher.AppUpdateCheckState
import com.example.launcher.AppUpdateRepository
import com.example.launcher.DriverProfilesState
import com.example.launcher.LauncherUiState

internal enum class SettingsSubScreen(
    val key: String,
    val titleRes: Int,
    val subtitleRes: Int,
    val icon: ImageVector
) {
    PROFILES(
        key = "profiles",
        titleRes = R.string.settings_section_profiles,
        subtitleRes = R.string.settings_card_profiles_sub,
        icon = Icons.Outlined.ManageAccounts
    ),
    SYSTEM(
        key = "system",
        titleRes = R.string.settings_section_system,
        subtitleRes = R.string.settings_card_system_sub,
        icon = Icons.Outlined.Settings
    ),
    VOICE_AI(
        key = "voice_ai",
        titleRes = R.string.settings_section_voice_ai,
        subtitleRes = R.string.settings_card_voice_sub,
        icon = Icons.Outlined.RecordVoiceOver
    ),
    LINK(
        key = "link",
        titleRes = R.string.settings_section_link,
        subtitleRes = R.string.settings_card_link_sub,
        icon = Icons.Outlined.PhonelinkSetup
    ),
    CARDS(
        key = "cards",
        titleRes = R.string.settings_section_cards,
        subtitleRes = R.string.settings_card_cards_sub,
        icon = Icons.Outlined.DashboardCustomize
    ),
    EQUALIZER(
        key = "equalizer",
        titleRes = R.string.settings_card_equalizer_title,
        subtitleRes = R.string.settings_card_eq_sub,
        icon = Icons.Rounded.GraphicEq
    ),
    NOTIFICATIONS(
        key = "notifications",
        titleRes = R.string.notifications_card_title,
        subtitleRes = R.string.settings_card_notif_sub,
        icon = Icons.Outlined.NotificationsActive
    ),
    APPEARANCE(
        key = "appearance",
        titleRes = R.string.settings_section_appearance,
        subtitleRes = R.string.settings_card_appearance_sub,
        icon = Icons.Outlined.Palette
    ),
    APPS_DIAGNOSTICS(
        key = "apps_diagnostics",
        titleRes = R.string.settings_section_apps,
        subtitleRes = R.string.settings_card_apps_sub,
        icon = Icons.Outlined.Apps
    ),
    UPDATES(
        key = "updates",
        titleRes = R.string.settings_section_updates,
        subtitleRes = R.string.settings_card_updates_sub,
        icon = Icons.Outlined.SystemUpdate
    )
}

@Composable
internal fun SettingsMenuHub(
    uiState: LauncherUiState,
    appUpdateState: AppUpdateCheckState,
    driverProfilesState: DriverProfilesState = DriverProfilesState(),
    onSelectSubScreen: (SettingsSubScreen) -> Unit
) {
    val entries = SettingsSubScreen.entries
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= 600.dp) 2 else 1
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            entries.chunked(columns).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { item ->
                        val activeProfile = driverProfilesState.activeProfile
                        val badgeText = when (item) {
                            SettingsSubScreen.PROFILES -> activeProfile?.name
                            SettingsSubScreen.UPDATES -> when (appUpdateState) {
                                is AppUpdateCheckState.UpdateAvailable -> "v${appUpdateState.info.versionName}"
                                is AppUpdateCheckState.Checking -> "..."
                                else -> "v${BuildConfig.VERSION_NAME}"
                            }
                            SettingsSubScreen.NOTIFICATIONS -> if (uiState.chatNotifications.isNotEmpty()) {
                                uiState.chatNotifications.size.toString()
                            } else {
                                null
                            }
                            SettingsSubScreen.APPS_DIAGNOSTICS -> if (uiState.hiddenApps.isNotEmpty()) {
                                uiState.hiddenApps.size.toString()
                            } else {
                                null
                            }
                            else -> null
                        }
                        val liveSubtitle = when (item) {
                            SettingsSubScreen.PROFILES -> if (driverProfilesState.profiles.isNotEmpty()) {
                                "${driverProfilesState.profiles.size} usuario(s) · fotos, colores y diseño propios"
                            } else {
                                stringResource(item.subtitleRes)
                            }
                            SettingsSubScreen.LINK -> if (uiState.companionBridge.isAnyLinkConnected) {
                                "Conectado · ${uiState.companionBridge.connectedPeerName ?: "Velo Link"}"
                            } else {
                                stringResource(item.subtitleRes)
                            }
                            else -> stringResource(item.subtitleRes)
                        }
                        SettingsHubCard(
                            item = item,
                            subtitle = liveSubtitle,
                            badgeText = badgeText,
                            highlightBadge = item == SettingsSubScreen.UPDATES && appUpdateState is AppUpdateCheckState.UpdateAvailable,
                            onClick = { onSelectSubScreen(item) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(columns - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsHubCard(
    item: SettingsSubScreen,
    subtitle: String,
    badgeText: String?,
    highlightBadge: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hubShape = MaterialTheme.shapes.medium
    val hubOpacity = 0.62f
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        shape = hubShape,
        border = veloGlassBorderStroke(
            isNeonAccent = highlightBadge,
            cardOpacity = hubOpacity
        ),
        modifier = modifier
            .heightIn(min = 76.dp)
            .minimumInteractiveComponentSize()
            .veloGlassBackdrop(
                baseColor = MaterialTheme.colorScheme.surface,
                cardOpacity = hubOpacity,
                accentColor = MaterialTheme.colorScheme.primary,
                shape = hubShape,
                isNeonAccent = highlightBadge,
                cornerRadiusDp = 16.dp
            )
            .testTag("settings_menu_card_${item.key}")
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
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(item.titleRes),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!badgeText.isNullOrBlank()) {
                Surface(
                    color = if (highlightBadge) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (highlightBadge) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
internal fun UpdatesSubScreenContent(
    context: Context,
    configuredRepoSlug: String,
    appUpdateState: AppUpdateCheckState,
    onCheckForUpdates: (String?) -> Unit,
    onShowUpdateDialog: () -> Unit,
    onOpenUpdateDownload: (Context, String?) -> Unit,
    onOpenReleasesPage: (Context, String?) -> Unit,
    onSetUpdateRepoSlug: (String) -> Unit
) {
    var repoDraft by remember(configuredRepoSlug) { mutableStateOf(configuredRepoSlug) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SystemUpdate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.update_current_version_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(
                                R.string.update_current_version_value,
                                BuildConfig.VERSION_NAME,
                                BuildConfig.VERSION_CODE
                            ),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.update_repo_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = repoDraft,
                            onValueChange = { if (it.length <= 120) repoDraft = it },
                            singleLine = true,
                            placeholder = { Text(stringResource(R.string.update_repo_hint)) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_update_repo_input")
                        )
                        FilledTonalButton(
                            onClick = {
                                val normalized = AppUpdateRepository.normalizeRepoSlug(repoDraft)
                                repoDraft = normalized
                                onSetUpdateRepoSlug(normalized)
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("settings_update_repo_save")
                        ) {
                            Text(text = stringResource(R.string.voice_ai_name_save))
                        }
                    }

                    SimpleFlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalSpacing = 10.dp,
                        verticalSpacing = 10.dp
                    ) {
                        Button(
                            onClick = {
                                val normalized = AppUpdateRepository.normalizeRepoSlug(repoDraft)
                                repoDraft = normalized
                                onCheckForUpdates(normalized)
                            },
                            enabled = appUpdateState !is AppUpdateCheckState.Checking,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("settings_update_check_button")
                        ) {
                            if (appUpdateState is AppUpdateCheckState.Checking) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = stringResource(R.string.update_check_button))
                        }

                        if (appUpdateState !is AppUpdateCheckState.UpdateAvailable) {
                            FilledTonalButton(
                                onClick = {
                                    val normalized = AppUpdateRepository.normalizeRepoSlug(repoDraft)
                                    repoDraft = normalized
                                    onOpenUpdateDownload(context, normalized)
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_update_download_latest_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = stringResource(R.string.update_dialog_download))
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                val normalized = AppUpdateRepository.normalizeRepoSlug(repoDraft)
                                repoDraft = normalized
                                onOpenReleasesPage(context, normalized)
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("settings_update_open_releases_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.OpenInBrowser,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.update_open_releases_button))
                        }
                    }

                    when (appUpdateState) {
                        AppUpdateCheckState.Idle -> Unit
                        AppUpdateCheckState.Checking -> {
                            Text(
                                text = stringResource(R.string.update_checking),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("settings_update_status")
                            )
                        }
                        is AppUpdateCheckState.UpToDate -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.testTag("settings_update_status")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(
                                        R.string.update_up_to_date,
                                        appUpdateState.currentVersionName,
                                        appUpdateState.currentVersionCode
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        is AppUpdateCheckState.UpdateAvailable -> {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_update_status")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.update_available_summary,
                                            appUpdateState.info.versionName,
                                            appUpdateState.info.versionCode
                                        ),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    if (appUpdateState.info.releaseNotes.isNotBlank()) {
                                        Text(
                                            text = appUpdateState.info.releaseNotes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                val normalized = AppUpdateRepository.normalizeRepoSlug(repoDraft)
                                                repoDraft = normalized
                                                onOpenUpdateDownload(context, normalized)
                                            },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("settings_update_download_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Download,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(text = stringResource(R.string.update_dialog_download))
                                        }
                                        OutlinedButton(
                                            onClick = onShowUpdateDialog,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("settings_update_details_button")
                                        ) {
                                            Text(text = stringResource(R.string.update_dialog_title))
                                        }
                                    }
                                }
                            }
                        }
                        is AppUpdateCheckState.Error -> {
                            Text(
                                text = appUpdateState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.testTag("settings_update_status")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.update_compliance_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
