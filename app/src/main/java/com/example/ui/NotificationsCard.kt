package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import com.example.R
import com.example.launcher.CarChatNotification
import com.example.launcher.ChatAppType
import com.example.ui.theme.effectiveCardSurfaceColor
import com.example.ui.theme.effectiveInnerSurfaceColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

fun chatAppBadgeColor(app: ChatAppType): Color = when (app) {
    ChatAppType.WHATSAPP -> Color(0xFF25D366)
    ChatAppType.MESSENGER -> Color(0xFF0084FF)
    ChatAppType.FACEBOOK -> Color(0xFF1877F2)
    ChatAppType.FACEBOOK_LITE -> Color(0xFF3B5998)
}

@Composable
fun NotificationsCard(
    notifications: List<CarChatNotification>,
    hasLocalNotificationAccess: Boolean,
    isBridgeConnected: Boolean,
    layout: NormalizedCardLayout,
    isMoving: Boolean,
    isResizing: Boolean,
    isNeonAccent: Boolean,
    isMaximized: Boolean,
    showOptions: Boolean,
    availWidthPx: Float,
    availHeightPx: Float,
    minWidthPx: Float,
    minHeightPx: Float,
    onToggleMaximize: (Boolean) -> Unit,
    onBringToFront: () -> Unit,
    onOpenOptions: () -> Unit,
    onCloseOptions: () -> Unit,
    onGrantNotificationAccess: () -> Unit,
    onClearAll: () -> Unit,
    onOpenInbox: () -> Unit,
    onOpenChatApp: (ChatAppType) -> Boolean,
    onRefreshNotifications: () -> Unit = {},
    onStartMove: () -> Unit,
    onDragMove: (Float, Float) -> Unit,
    onEndMove: () -> Unit,
    onStartResize: () -> Unit,
    onDragResize: (Float, Float) -> Unit,
    onEndResize: () -> Unit,
    onResetLayout: () -> Unit,
    onRemoveCard: () -> Unit,
    cardOpacity: Float = 1f,
    isDropBlocked: Boolean = false,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    val currentOnStartMove by rememberUpdatedState(onStartMove)
    val currentOnDragMove by rememberUpdatedState(onDragMove)
    val currentOnEndMove by rememberUpdatedState(onEndMove)
    val currentOnStartResize by rememberUpdatedState(onStartResize)
    val currentOnDragResize by rememberUpdatedState(onDragResize)
    val currentOnEndResize by rememberUpdatedState(onEndResize)
    val currentOnResetLayout by rememberUpdatedState(onResetLayout)
    val currentOnToggleMaximize by rememberUpdatedState(onToggleMaximize)
    val currentOnBringToFront by rememberUpdatedState(onBringToFront)
    val currentOnOpenOptions by rememberUpdatedState(onOpenOptions)
    val currentOnCloseOptions by rememberUpdatedState(onCloseOptions)

    var selectedFilter by remember { mutableStateOf<ChatAppType?>(null) }
    val filteredNotifications = remember(notifications, selectedFilter) {
        if (selectedFilter == null) notifications
        else notifications.filter { it.app == selectedFilter }
    }

    val targetWidthFrac = if (isMaximized) 1f else layout.widthFraction
    val targetHeightFrac = if (isMaximized) 1f else layout.heightFraction
    val targetPosXFrac = if (isMaximized) 0f else layout.posXFraction
    val targetPosYFrac = if (isMaximized) 0f else layout.posYFraction

    val animSpec = spring<Float>(stiffness = Spring.StiffnessMediumLow)
    val animWidthFrac by animateFloatAsState(targetValue = targetWidthFrac, animationSpec = animSpec, label = "notifW")
    val animHeightFrac by animateFloatAsState(targetValue = targetHeightFrac, animationSpec = animSpec, label = "notifH")
    val animPosXFrac by animateFloatAsState(targetValue = targetPosXFrac, animationSpec = animSpec, label = "notifX")
    val animPosYFrac by animateFloatAsState(targetValue = targetPosYFrac, animationSpec = animSpec, label = "notifY")

    val activeWidthFrac = if (isMoving || isResizing) targetWidthFrac else animWidthFrac
    val activeHeightFrac = if (isMoving || isResizing) targetHeightFrac else animHeightFrac
    val activePosXFrac = if (isMoving || isResizing) targetPosXFrac else animPosXFrac
    val activePosYFrac = if (isMoving || isResizing) targetPosYFrac else animPosYFrac

    val cardWidthPx = (availWidthPx * activeWidthFrac).coerceIn(minWidthPx, availWidthPx)
    val cardHeightPx = (availHeightPx * activeHeightFrac).coerceIn(minHeightPx, availHeightPx)
    val cardWidth: Dp = with(density) { cardWidthPx.toDp() }
    val cardHeight: Dp = with(density) { cardHeightPx.toDp() }

    val maxFreeXPx = (availWidthPx - cardWidthPx).coerceAtLeast(0f)
    val maxFreeYPx = (availHeightPx - cardHeightPx).coerceAtLeast(0f)
    val offsetXPx = (maxFreeXPx * activePosXFrac).roundToInt()
    val offsetYPx = (maxFreeYPx * activePosYFrac).roundToInt()

    val activeBorderColor = when {
        isMoving && isDropBlocked -> MaterialTheme.colorScheme.error
        isMoving -> MaterialTheme.colorScheme.secondary
        isResizing -> MaterialTheme.colorScheme.primary
        isNeonAccent -> MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
        else -> MaterialTheme.colorScheme.outline
    }

    Surface(
        color = effectiveCardSurfaceColor(
            baseColor = MaterialTheme.colorScheme.surface,
            cardOpacity = cardOpacity,
            isMaximized = isMaximized
        ),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(
            width = if (isMoving || isResizing) 2.dp else if (isNeonAccent) 1.5.dp else 1.dp,
            color = activeBorderColor
        ),
        modifier = modifier
            .offset { IntOffset(offsetXPx, offsetYPx) }
            .size(width = cardWidth, height = cardHeight)
            .cardLongPressOptionsAndDrag(
                onLongPressOptions = {
                    currentOnBringToFront()
                    currentOnOpenOptions()
                },
                onStartMove = { currentOnStartMove() },
                onDragMove = { dx, dy -> currentOnDragMove(dx, dy) },
                onEndMove = { currentOnEndMove() }
            )
            .testTag("notifications_card")
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val scale = minOf(maxWidth / 280.dp, maxHeight / 170.dp).coerceIn(0.65f, 2.0f)
            val padH = (12f * scale).dp
            val padV = (10f * scale).dp
            val topPad = if (isMaximized) maxOf(padV, 30.dp) else padV

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = padH, end = padH, top = topPad, bottom = padV),
                verticalArrangement = Arrangement.spacedBy((6f * scale).dp)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(isMaximized) {
                            detectTapGestures(
                                onTap = {
                                    currentOnBringToFront()
                                    if (isMaximized) currentOnToggleMaximize(false)
                                },
                                onDoubleTap = {
                                    currentOnBringToFront()
                                    currentOnToggleMaximize(!isMaximized)
                                }
                            )
                        }
                        .testTag("notifications_header_bar"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((6f * scale).dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape
                        ) {
                            Icon(
                                imageVector = if (hasLocalNotificationAccess || isBridgeConnected) {
                                    Icons.Outlined.NotificationsActive
                                } else {
                                    Icons.Outlined.NotificationsOff
                                },
                                contentDescription = stringResource(R.string.notifications_card_title),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier
                                    .padding((5f * scale).dp)
                                    .size((14f * scale).dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = stringResource(R.string.notifications_card_title),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = (13f * scale).sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (notifications.isNotEmpty()) {
                                    stringResource(R.string.notifications_count_format, notifications.size)
                                } else if (!hasLocalNotificationAccess && !isBridgeConnected) {
                                    stringResource(R.string.notifications_grant_button)
                                } else {
                                    stringResource(R.string.notifications_filter_all)
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = (10f * scale).sp
                                ),
                                color = if (!hasLocalNotificationAccess && !isBridgeConnected && notifications.isEmpty()) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (showOptions) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            val iconSize = (15f * scale).dp.coerceAtLeast(14.dp)
                            val btnSize = (30f * scale).dp.coerceAtLeast(28.dp)
                            val moveDesc = stringResource(R.string.card_move_cd)

                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(btnSize)
                                    .semantics { contentDescription = moveDesc }
                                    .pointerInput(Unit) {
                                        detectDragGestures(
                                            onDragStart = { currentOnStartMove() },
                                            onDragEnd = { currentOnEndMove() },
                                            onDragCancel = { currentOnEndMove() },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                currentOnDragMove(dragAmount.x, dragAmount.y)
                                            }
                                        )
                                    }
                                    .testTag("notifications_move_handle"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenWith,
                                    contentDescription = moveDesc,
                                    tint = if (isMoving) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(iconSize)
                                )
                            }

                            if (notifications.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        currentOnBringToFront()
                                        onClearAll()
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(btnSize)
                                        .testTag("notifications_clear_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteSweep,
                                        contentDescription = stringResource(R.string.notifications_clear_cd),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(iconSize)
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    currentOnBringToFront()
                                    currentOnToggleMaximize(!isMaximized)
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(btnSize)
                                    .testTag("notifications_maximize_button")
                            ) {
                                Icon(
                                    imageVector = if (isMaximized) {
                                        Icons.Rounded.CloseFullscreen
                                    } else {
                                        Icons.Rounded.OpenInFull
                                    },
                                    contentDescription = stringResource(
                                        if (isMaximized) R.string.player_restore_size else R.string.notifications_maximize_cd
                                    ),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(iconSize)
                                )
                            }

                            IconButton(
                                onClick = onRemoveCard,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(btnSize)
                                    .testTag("notifications_remove_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.card_remove_cd),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(iconSize)
                                )
                            }

                            CardOptionsDoneChip(
                                onClick = { currentOnCloseOptions() },
                                modifier = Modifier.testTag("notifications_options_done_button")
                            )
                        }
                    } else if (hasLocalNotificationAccess) {
                        IconButton(
                            onClick = {
                                currentOnBringToFront()
                                onRefreshNotifications()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size((32f * scale).dp.coerceAtLeast(30.dp))
                                .testTag("notifications_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.notifications_refresh_cd),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size((16f * scale).dp.coerceAtLeast(15.dp))
                            )
                        }
                    }
                }

                // Linked social / chat app filter chips only appear while options are open
                if (showOptions) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppFilterChip(
                            label = stringResource(R.string.notifications_filter_all),
                            dotColor = MaterialTheme.colorScheme.primary,
                            count = notifications.size,
                            selected = selectedFilter == null,
                            testTag = "notifications_filter_all",
                            onClick = {
                                currentOnBringToFront()
                                selectedFilter = null
                            }
                        )
                        ChatAppType.entries.forEach { appType ->
                            val count = notifications.count { it.app == appType }
                            AppFilterChip(
                                label = if (appType == ChatAppType.FACEBOOK_LITE) "FB Lite" else appType.displayName,
                                dotColor = chatAppBadgeColor(appType),
                                count = count,
                                selected = selectedFilter == appType,
                                testTag = "notifications_filter_${appType.key}",
                                onClick = {
                                    currentOnBringToFront()
                                    selectedFilter = if (selectedFilter == appType) null else appType
                                }
                            )
                        }
                    }
                }

                // Main Notification Feed / Permission CTA
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(
                            end = if (!isMaximized && (showOptions || isResizing)) 14.dp else 0.dp,
                            bottom = if (!isMaximized && (showOptions || isResizing)) 8.dp else 0.dp
                        )
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            effectiveInnerSurfaceColor(
                                baseColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                cardOpacity = cardOpacity,
                                minAlpha = 0.14f
                            )
                        )
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (!hasLocalNotificationAccess && filteredNotifications.isNotEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        currentOnBringToFront()
                                        onGrantNotificationAccess()
                                    }
                                    .testTag("notifications_inline_grant_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.NotificationsActive,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.notifications_grant_title),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        if (filteredNotifications.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size((22f * scale).dp.coerceAtLeast(18.dp))
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (!hasLocalNotificationAccess && !isBridgeConnected) {
                                        stringResource(R.string.notifications_grant_title)
                                    } else {
                                        stringResource(R.string.notifications_empty_desc)
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = (11f * scale).sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!hasLocalNotificationAccess) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    FilledTonalButton(
                                        onClick = {
                                            currentOnBringToFront()
                                            onGrantNotificationAccess()
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("notifications_grant_access_button")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.notifications_grant_button),
                                            fontSize = 11.5.sp
                                        )
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(filteredNotifications, key = { it.id }) { item ->
                                    val badgeColor = chatAppBadgeColor(item.app)
                                    Surface(
                                        color = effectiveInnerSurfaceColor(
                                            baseColor = MaterialTheme.colorScheme.surface,
                                            cardOpacity = cardOpacity,
                                            minAlpha = 0.22f
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .clickable {
                                                currentOnBringToFront()
                                                if (!onOpenChatApp(item.app)) {
                                                    onOpenInbox()
                                                }
                                            }
                                            .testTag("notification_card_item_${item.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(top = 4.dp)
                                                    .size(9.dp)
                                                    .clip(CircleShape)
                                                    .background(badgeColor)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = "${item.app.displayName} · ${item.sender}",
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontSize = (11.5f * scale).sp
                                                        ),
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = timeFmt.format(Date(item.timestampMs)),
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = (10f * scale).sp
                                                        ),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Text(
                                                    text = item.message,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontSize = (11f * scale).sp
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = if (isMaximized) 4 else 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Live Move / Resize / Restore badge
            if (isMoving || isResizing) {
                Surface(
                    color = when {
                        isMoving && isDropBlocked -> MaterialTheme.colorScheme.error
                        isMoving -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.primary
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isMoving) {
                            Icon(
                                imageVector = Icons.Rounded.OpenWith,
                                contentDescription = null,
                                tint = if (isDropBlocked) MaterialTheme.colorScheme.onError
                                else MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = when {
                                isMoving && isDropBlocked -> stringResource(R.string.card_move_blocked_badge)
                                isMoving -> stringResource(R.string.player_moving_badge)
                                else -> "${cardWidth.value.toInt()} × ${cardHeight.value.toInt()}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                isMoving && isDropBlocked -> MaterialTheme.colorScheme.onError
                                isMoving -> MaterialTheme.colorScheme.onSecondary
                                else -> MaterialTheme.colorScheme.onPrimary
                            }
                        )
                    }
                }
            } else if (isMaximized && showOptions) {
                Surface(
                    onClick = { onToggleMaximize(false) },
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                        .testTag("notifications_restore_size_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloseFullscreen,
                            contentDescription = stringResource(R.string.player_restore_size),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = stringResource(R.string.player_restore_size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (showOptions || isResizing) {
                // Corner Resize Grip
                val resizeDesc = stringResource(R.string.notifications_resize_cd)
                val gripColor = if (isResizing) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(48.dp)
                        .semantics { contentDescription = resizeDesc }
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    currentOnBringToFront()
                                    currentOnToggleMaximize(false)
                                    currentOnResetLayout()
                                }
                            )
                        }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { currentOnStartResize() },
                                onDragEnd = { currentOnEndResize() },
                                onDragCancel = { currentOnEndResize() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    currentOnDragResize(dragAmount.x, dragAmount.y)
                                }
                            )
                        }
                        .testTag("notifications_resize_handle"),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    Canvas(
                        modifier = Modifier
                            .padding(10.dp)
                            .size(16.dp)
                    ) {
                        val strokePx = 2.2.dp.toPx()
                        drawLine(
                            color = gripColor,
                            start = Offset(size.width * 0.2f, size.height),
                            end = Offset(size.width, size.height * 0.2f),
                            strokeWidth = strokePx,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = gripColor,
                            start = Offset(size.width * 0.6f, size.height),
                            end = Offset(size.width, size.height * 0.6f),
                            strokeWidth = strokePx,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppFilterChip(
    label: String,
    dotColor: Color,
    count: Int,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) dotColor.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
        shape = CircleShape,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) dotColor else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = if (count > 0) "$label ($count)" else label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
