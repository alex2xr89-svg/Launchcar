package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.launcher.AppEntry
import com.example.launcher.CompanionDeviceRole
import com.example.launcher.LauncherSettingsState
import com.example.launcher.RemoteBatterySnapshot
import com.example.launcher.WeatherData
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun AppIconBadge(
    app: AppEntry,
    showIcons: Boolean,
    loadIcon: suspend (AppEntry) -> ImageBitmap?,
    size: Dp = 36.dp,
    cornerRadius: Dp = 12.dp,
    modifier: Modifier = Modifier
) {
    if (!showIcons) {
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(cornerRadius))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = app.sectionLetter.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        return
    }

    var bitmap by remember(app.uniqueKey) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(app.uniqueKey, showIcons) {
        bitmap = loadIcon(app)
    }

    val loaded = bitmap
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = app.label,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(cornerRadius))
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(cornerRadius))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = app.sectionLetter.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PinnedAppTile(
    app: AppEntry,
    showIcons: Boolean,
    loadIcon: suspend (AppEntry) -> ImageBitmap?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.medium)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("pinned_app_${app.packageName}"),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconBadge(
                app = app,
                showIcons = showIcons,
                loadIcon = loadIcon,
                size = 34.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = app.label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CarPinnedAppCard(
    app: AppEntry,
    showIcons: Boolean,
    loadIcon: suspend (AppEntry) -> ImageBitmap?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    compactHeight: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (compactHeight) 82.dp else 98.dp)
            .clip(MaterialTheme.shapes.medium)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("car_pinned_app_${app.packageName}"),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = if (compactHeight) 10.dp else 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AppIconBadge(
                app = app,
                showIcons = showIcons,
                loadIcon = loadIcon,
                size = if (compactHeight) 40.dp else 48.dp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = app.label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CarDrawerAppTile(
    app: AppEntry,
    isPinned: Boolean,
    showIcons: Boolean,
    loadIcon: suspend (AppEntry) -> ImageBitmap?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
            .clip(MaterialTheme.shapes.medium)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("car_drawer_app_${app.packageName}"),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = 1.dp,
            color = if (isPinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.outline
        )
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                AppIconBadge(
                    app = app,
                    showIcons = showIcons,
                    loadIcon = loadIcon,
                    size = 46.dp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
            if (isPinned) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = stringResource(R.string.action_pin),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DrawerAppRow(
    app: AppEntry,
    isPinned: Boolean,
    showIcons: Boolean,
    loadIcon: suspend (AppEntry) -> ImageBitmap?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.small)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("drawer_app_${app.packageName}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showIcons) {
            AppIconBadge(
                app = app,
                showIcons = true,
                loadIcon = loadIcon,
                size = 38.dp
            )
            Spacer(modifier = Modifier.width(14.dp))
        } else {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        if (isPinned) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline
                    )
            )
            Spacer(modifier = Modifier.width(14.dp))
        }

        Text(
            text = app.label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (isPinned) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (isPinned) {
            Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = stringResource(R.string.action_pin),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppActionSheet(
    app: AppEntry,
    isPinned: Boolean,
    showIcons: Boolean,
    loadIcon: suspend (AppEntry) -> ImageBitmap?,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onHide: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                AppIconBadge(
                    app = app,
                    showIcons = showIcons,
                    loadIcon = loadIcon,
                    size = 44.dp
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Spacer(modifier = Modifier.height(8.dp))

            SheetActionItem(
                icon = if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                label = stringResource(if (isPinned) R.string.action_unpin else R.string.action_pin),
                testTag = "sheet_pin_action",
                onClick = {
                    onTogglePin()
                    onDismiss()
                }
            )
            SheetActionItem(
                icon = Icons.Outlined.VisibilityOff,
                label = stringResource(R.string.action_hide),
                testTag = "sheet_hide_action",
                onClick = {
                    onHide()
                    onDismiss()
                }
            )
            SheetActionItem(
                icon = Icons.Outlined.Info,
                label = stringResource(R.string.action_app_info),
                testTag = "sheet_info_action",
                onClick = {
                    onAppInfo()
                    onDismiss()
                }
            )
            if (!app.isSystemApp) {
                SheetActionItem(
                    icon = Icons.Outlined.DeleteOutline,
                    label = stringResource(R.string.action_uninstall),
                    testTag = "sheet_uninstall_action",
                    isDestructive = true,
                    onClick = {
                        onUninstall()
                        onDismiss()
                    }
                )
            }
        }
    }
}

@Composable
private fun SheetActionItem(
    icon: ImageVector,
    label: String,
    testTag: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = tint
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BottomTaskbar(
    taskbarApps: List<AppEntry>,
    recentPackages: Set<String>,
    showIcons: Boolean,
    currentPage: Int,
    clockText: String,
    unreadMessageCount: Int,
    phoneBattery: RemoteBatterySnapshot? = null,
    localBatteryPercent: Int = -1,
    localIsCharging: Boolean = false,
    companionRole: CompanionDeviceRole = CompanionDeviceRole.CAR_RECEIVER,
    weather: WeatherData = WeatherData(),
    isTransparencyBarOpen: Boolean = false,
    isTranslucentCardsActive: Boolean = false,
    isVoiceAssistantActive: Boolean = false,
    isVoiceWakeWordActive: Boolean = false,
    loadIcon: suspend (AppEntry) -> ImageBitmap?,
    onSelectHome: () -> Unit,
    onSelectDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenVoiceAssistant: () -> Unit = {},
    onRefreshWeather: () -> Unit = {},
    onOpenTransparency: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onAppLongClick: (AppEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("bottom_taskbar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
            androidx.compose.foundation.layout.BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                val isWide = maxWidth >= 600.dp

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    TaskbarNavButton(
                        selected = currentPage == 0,
                        showLabel = isWide,
                        label = stringResource(R.string.taskbar_home),
                        icon = if (currentPage == 0) androidx.compose.material.icons.Icons.Rounded.Home
                        else androidx.compose.material.icons.Icons.Outlined.Home,
                        testTag = "taskbar_home_button",
                        onClick = onSelectHome
                    )

                    TaskbarNavButton(
                        selected = currentPage == 1,
                        showLabel = isWide,
                        label = stringResource(R.string.taskbar_apps),
                        icon = if (currentPage == 1) androidx.compose.material.icons.Icons.Rounded.Apps
                        else androidx.compose.material.icons.Icons.Outlined.Apps,
                        testTag = "taskbar_apps_button",
                        onClick = onSelectDrawer
                    )

                    androidx.compose.material3.IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("taskbar_search_button")
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.taskbar_search),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box(contentAlignment = Alignment.TopEnd) {
                        androidx.compose.material3.IconButton(
                            onClick = onOpenVoiceAssistant,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("taskbar_voice_ai_button")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isVoiceAssistantActive) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.primary.copy(
                                                alpha = if (isVoiceWakeWordActive) 0.28f else 0.16f
                                            )
                                        }
                                    )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = stringResource(R.string.voice_ai_button_cd),
                                    tint = if (isVoiceAssistantActive) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (isVoiceWakeWordActive && !isVoiceAssistantActive) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp, end = 6.dp)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(20.dp)
                            .background(MaterialTheme.colorScheme.outline)
                    )

                    LazyRow(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("taskbar_apps_strip"),
                        horizontalArrangement = Arrangement.spacedBy(if (isWide) 6.dp else 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(
                            items = taskbarApps,
                            key = { it.uniqueKey }
                        ) { app ->
                            val isRecent = app.packageName in recentPackages
                            TaskbarAppItem(
                                app = app,
                                showLabel = isWide,
                                isRecent = isRecent,
                                showIcons = showIcons,
                                loadIcon = loadIcon,
                                onClick = { onLaunchApp(app) },
                                onLongClick = { onAppLongClick(app) }
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(20.dp)
                            .background(MaterialTheme.colorScheme.outline)
                    )

                    if (isWide && clockText.isNotEmpty()) {
                        Text(
                            text = clockText,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }

                    Box(contentAlignment = Alignment.TopEnd) {
                        androidx.compose.material3.IconButton(
                            onClick = onOpenMessages,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("taskbar_messages_button")
                        ) {
                            Icon(
                                imageVector = if (unreadMessageCount > 0) {
                                    Icons.Rounded.ChatBubble
                                } else {
                                    Icons.Outlined.ChatBubbleOutline
                                },
                                contentDescription = stringResource(R.string.taskbar_messages_cd),
                                tint = if (unreadMessageCount > 0) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (unreadMessageCount > 0) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = CircleShape,
                                modifier = Modifier.padding(top = 4.dp, end = 4.dp)
                            ) {
                                Text(
                                    text = unreadMessageCount.coerceAtMost(9).toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp)
                                )
                            }
                        }
                    }

                    // Phone battery status pill next to messages
                    val isTransmitter = companionRole == CompanionDeviceRole.PHONE_TRANSMITTER
                    val batteryPct = if (isTransmitter) {
                        localBatteryPercent
                    } else {
                        phoneBattery?.percent ?: -1
                    }
                    val batteryCharging = if (isTransmitter) {
                        localIsCharging
                    } else {
                        phoneBattery?.isCharging == true
                    }
                    val batteryTint = when {
                        batteryPct in 0..20 && !batteryCharging -> MaterialTheme.colorScheme.error
                        batteryCharging -> MaterialTheme.colorScheme.primary
                        batteryPct >= 0 -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        onClick = onOpenSettings,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("taskbar_battery_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (batteryCharging) {
                                    Icons.Outlined.BatteryChargingFull
                                } else {
                                    Icons.Outlined.PhoneAndroid
                                },
                                contentDescription = stringResource(R.string.taskbar_battery_cd),
                                tint = batteryTint,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (batteryPct >= 0) "$batteryPct%" else stringResource(R.string.battery_phone_short_waiting),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (batteryPct >= 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }

                    // Weather pill next to messages / battery
                    val weatherIcon = when (weather.weatherCode) {
                        in 51..67, in 80..99 -> Icons.Rounded.WaterDrop
                        in 1..48, in 71..77 -> Icons.Outlined.Cloud
                        else -> Icons.Outlined.WbSunny
                    }
                    Surface(
                        onClick = onRefreshWeather,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("taskbar_weather_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = weatherIcon,
                                contentDescription = stringResource(R.string.taskbar_weather_cd),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "${weather.tempCelsius}°C",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }

                    androidx.compose.material3.IconButton(
                        onClick = onOpenTransparency,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("taskbar_transparency_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Opacity,
                            contentDescription = stringResource(R.string.taskbar_transparency_cd),
                            tint = if (isTransparencyBarOpen || isTranslucentCardsActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    androidx.compose.material3.IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("taskbar_settings_button")
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Outlined.Tune,
                            contentDescription = stringResource(R.string.taskbar_settings),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskbarNavButton(
    selected: Boolean,
    showLabel: Boolean,
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (showLabel) 9.dp else 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp)
            )
            if (showLabel) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TaskbarAppItem(
    app: AppEntry,
    showLabel: Boolean,
    isRecent: Boolean,
    showIcons: Boolean,
    loadIcon: suspend (AppEntry) -> ImageBitmap?,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isRecent) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("taskbar_app_${app.packageName}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = if (showLabel) 7.dp else 6.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AppIconBadge(
                    app = app,
                    showIcons = showIcons,
                    loadIcon = loadIcon,
                    size = if (showLabel) 20.dp else 22.dp,
                    cornerRadius = 6.dp
                )
                if (showLabel) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(68.dp)
                    )
                }
            }
            if (isRecent) {
                Spacer(modifier = Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}

@Composable
fun CardTransparencyQuickBar(
    cardOpacity: Float,
    onOpacityChanged: (Float, Boolean) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val transparencyFraction = LauncherSettingsState.transparencyFraction(cardOpacity)
    val transparencyPct = LauncherSettingsState.transparencyPercent(cardOpacity)
    val presets = listOf(0.0f, 0.25f, 0.50f, 0.75f, 0.90f)

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 8.dp,
        modifier = modifier
            .padding(horizontal = 18.dp, vertical = 12.dp)
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .testTag("quick_transparency_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Opacity,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.card_transparency_quick_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "$transparencyPct%",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("quick_transparency_badge")
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("quick_transparency_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.back_cd),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Slider(
                value = transparencyFraction,
                onValueChange = { frac ->
                    onOpacityChanged(LauncherSettingsState.opacityFromTransparency(frac), false)
                },
                onValueChangeFinished = {
                    val snapped = (transparencyFraction * 20f).roundToInt() / 20f
                    onOpacityChanged(LauncherSettingsState.opacityFromTransparency(snapped), true)
                },
                valueRange = 0f..1f,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_transparency_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presets.forEach { presetFrac ->
                    val presetPct = (presetFrac * 100f).roundToInt()
                    val selected = abs(transparencyFraction - presetFrac) < 0.03f
                    Surface(
                        onClick = {
                            onOpacityChanged(LauncherSettingsState.opacityFromTransparency(presetFrac), true)
                        },
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("quick_transparency_chip_$presetPct")
                    ) {
                        Text(
                            text = "$presetPct%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}

fun Modifier.cardLongPressOptionsAndDrag(
    enabled: Boolean = true,
    onLongPressOptions: () -> Unit,
    onStartMove: () -> Unit,
    onDragMove: (Float, Float) -> Unit,
    onEndMove: () -> Unit
): Modifier = composed {
    if (!enabled) return@composed this
    val haptic = LocalHapticFeedback.current
    val currentOnLongPressOptions by rememberUpdatedState(onLongPressOptions)
    val currentOnStartMove by rememberUpdatedState(onStartMove)
    val currentOnDragMove by rememberUpdatedState(onDragMove)
    val currentOnEndMove by rememberUpdatedState(onEndMove)

    pointerInput(enabled) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val longPress = awaitLongPressOrCancellation(down.id)
            if (longPress != null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                currentOnLongPressOptions()
                var startedMove = false
                var dragAccumX = 0f
                var dragAccumY = 0f
                val touchSlop = viewConfiguration.touchSlop
                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        val dragChange = event.changes.firstOrNull { it.id == longPress.id }
                            ?: event.changes.firstOrNull()
                        if (dragChange == null || !dragChange.pressed) {
                            break
                        }
                        val delta = dragChange.positionChange()
                        if (!startedMove) {
                            dragAccumX += delta.x
                            dragAccumY += delta.y
                            if (hypot(dragAccumX.toDouble(), dragAccumY.toDouble()) > touchSlop) {
                                startedMove = true
                                currentOnStartMove()
                                currentOnDragMove(dragAccumX, dragAccumY)
                                dragChange.consume()
                            }
                        } else {
                            if (delta != Offset.Zero) {
                                currentOnDragMove(delta.x, delta.y)
                            }
                            dragChange.consume()
                        }
                    }
                } finally {
                    if (startedMove) {
                        currentOnEndMove()
                    }
                }
            }
        }
    }
}

@Composable
fun CardOptionsDoneChip(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = CircleShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = stringResource(R.string.card_options_done_cd),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = stringResource(R.string.card_options_done),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

