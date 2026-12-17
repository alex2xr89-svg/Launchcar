package com.example.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.launcher.CompanionBridgeUiState
import com.example.launcher.CompanionDeviceRole
import com.example.launcher.RemoteBatterySnapshot
import com.example.ui.theme.effectiveCardSurfaceColor
import com.example.ui.theme.effectiveInnerSurfaceColor
import kotlin.math.roundToInt

@Composable
fun PhoneBatteryCard(
    remoteBattery: RemoteBatterySnapshot?,
    localBatteryPercent: Int,
    localIsCharging: Boolean,
    companionRole: CompanionDeviceRole,
    bridgeState: CompanionBridgeUiState,
    layout: NormalizedCardLayout,
    isMoving: Boolean,
    isResizing: Boolean,
    isNeonAccent: Boolean,
    isMaximized: Boolean,
    availWidthPx: Float,
    availHeightPx: Float,
    minWidthPx: Float,
    minHeightPx: Float,
    onToggleMaximize: (Boolean) -> Unit,
    onBringToFront: () -> Unit,
    onOpenWifiLinkSettings: () -> Unit,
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
    val haptic = LocalHapticFeedback.current

    val currentOnStartMove by rememberUpdatedState(onStartMove)
    val currentOnDragMove by rememberUpdatedState(onDragMove)
    val currentOnEndMove by rememberUpdatedState(onEndMove)
    val currentOnStartResize by rememberUpdatedState(onStartResize)
    val currentOnDragResize by rememberUpdatedState(onDragResize)
    val currentOnEndResize by rememberUpdatedState(onEndResize)
    val currentOnResetLayout by rememberUpdatedState(onResetLayout)
    val currentOnToggleMaximize by rememberUpdatedState(onToggleMaximize)
    val currentOnBringToFront by rememberUpdatedState(onBringToFront)

    val targetWidthFrac = if (isMaximized) 1f else layout.widthFraction
    val targetHeightFrac = if (isMaximized) 1f else layout.heightFraction
    val targetPosXFrac = if (isMaximized) 0f else layout.posXFraction
    val targetPosYFrac = if (isMaximized) 0f else layout.posYFraction

    val animSpec = spring<Float>(stiffness = Spring.StiffnessMediumLow)
    val animWidthFrac by animateFloatAsState(targetValue = targetWidthFrac, animationSpec = animSpec, label = "phoneBatW")
    val animHeightFrac by animateFloatAsState(targetValue = targetHeightFrac, animationSpec = animSpec, label = "phoneBatH")
    val animPosXFrac by animateFloatAsState(targetValue = targetPosXFrac, animationSpec = animSpec, label = "phoneBatX")
    val animPosYFrac by animateFloatAsState(targetValue = targetPosYFrac, animationSpec = animSpec, label = "phoneBatY")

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

    val isPhoneTransmitter = companionRole == CompanionDeviceRole.PHONE_TRANSMITTER
    val effectivePercent = when {
        isPhoneTransmitter -> localBatteryPercent.coerceIn(0, 100)
        remoteBattery != null -> remoteBattery.percent.coerceIn(0, 100)
        else -> -1
    }
    val effectiveCharging = when {
        isPhoneTransmitter -> localIsCharging
        remoteBattery != null -> remoteBattery.isCharging
        else -> false
    }

    val animatedFraction by animateFloatAsState(
        targetValue = if (effectivePercent >= 0) effectivePercent / 100f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "phoneBatteryArc"
    )

    val chargeColor = when {
        effectivePercent < 0 -> MaterialTheme.colorScheme.onSurfaceVariant
        effectiveCharging -> MaterialTheme.colorScheme.primary
        effectivePercent <= 20 -> MaterialTheme.colorScheme.error
        effectivePercent <= 45 -> MaterialTheme.colorScheme.tertiary
        else -> Color(0xFF2ECC71)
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
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        currentOnStartMove()
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onDragEnd = { currentOnEndMove() },
                    onDragCancel = { currentOnEndMove() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        currentOnDragMove(dragAmount.x, dragAmount.y)
                    }
                )
            }
            .testTag("phone_battery_card")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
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
                },
            contentAlignment = Alignment.TopStart
        ) {
            val boxMaxHeight = maxHeight
            val scale = minOf(maxWidth / 280.dp, maxHeight / 150.dp).coerceIn(0.65f, 2.3f)
            val padH = (12f * scale).dp
            val padV = (9f * scale).dp
            val topPad = if (isMaximized) maxOf(padV, 30.dp) else padV

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = padH, end = padH, top = topPad, bottom = padV),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                                imageVector = if (effectiveCharging) {
                                    Icons.Outlined.BatteryChargingFull
                                } else {
                                    Icons.Outlined.PhoneAndroid
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier
                                    .padding((5f * scale).dp)
                                    .size((14f * scale).dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.phone_battery_card_title),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = (13f * scale).sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((1f * scale).dp)
                    ) {
                        val moveDesc = stringResource(R.string.card_move_cd)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size((28f * scale).dp.coerceAtLeast(24.dp))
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
                                .testTag("phone_battery_move_handle"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenWith,
                                contentDescription = moveDesc,
                                tint = if (isMoving) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size((15f * scale).dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                currentOnBringToFront()
                                currentOnToggleMaximize(!isMaximized)
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size((28f * scale).dp.coerceAtLeast(24.dp))
                                .testTag("phone_battery_maximize_button")
                        ) {
                            Icon(
                                imageVector = if (isMaximized) {
                                    Icons.Rounded.CloseFullscreen
                                } else {
                                    Icons.Rounded.OpenInFull
                                },
                                contentDescription = stringResource(
                                    if (isMaximized) R.string.player_restore_size else R.string.phone_battery_maximize_cd
                                ),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size((15f * scale).dp)
                            )
                        }

                        IconButton(
                            onClick = onRemoveCard,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size((28f * scale).dp.coerceAtLeast(24.dp))
                                .testTag("phone_battery_remove_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.card_remove_cd),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size((15f * scale).dp)
                            )
                        }
                    }
                }

                // Body
                if (effectivePercent >= 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy((2f * scale).dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy((4f * scale).dp)
                            ) {
                                Text(
                                    text = "$effectivePercent%",
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontSize = (34f * scale).sp,
                                        lineHeight = (36f * scale).sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = chargeColor,
                                    maxLines = 1,
                                    modifier = Modifier.testTag("phone_battery_percent_text")
                                )
                                if (effectiveCharging) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = stringResource(R.string.phone_battery_charging_generic),
                                        tint = chargeColor,
                                        modifier = Modifier.size((22f * scale).dp)
                                    )
                                }
                            }

                            val sourceLabel = when {
                                isPhoneTransmitter -> stringResource(
                                    R.string.phone_battery_local_transmitter,
                                    effectivePercent
                                )
                                effectiveCharging -> when (remoteBattery?.pluggedSource) {
                                    "ac" -> stringResource(R.string.phone_battery_charging_ac)
                                    "usb" -> stringResource(R.string.phone_battery_charging_usb)
                                    "wireless" -> stringResource(R.string.phone_battery_charging_wireless)
                                    else -> stringResource(R.string.phone_battery_charging_generic)
                                }
                                effectivePercent >= 95 -> stringResource(R.string.phone_battery_level_full)
                                effectivePercent <= 20 -> stringResource(R.string.phone_battery_level_low)
                                else -> stringResource(R.string.phone_battery_discharging)
                            }
                            Text(
                                text = sourceLabel,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = (12.5f * scale).sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("phone_battery_status_text")
                            )
                        }

                        // Circular battery ring gauge
                        val trackColor = MaterialTheme.colorScheme.surfaceVariant
                        val gaugeSize = (54f * scale).dp.coerceAtLeast(40.dp)
                        Box(
                            modifier = Modifier.size(gaugeSize),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokePx = (6f * scale).dp.toPx()
                                val inset = strokePx / 2f
                                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                                drawArc(
                                    color = trackColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = chargeColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f * animatedFraction.coerceIn(0f, 1f),
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.PhoneAndroid,
                                contentDescription = null,
                                tint = chargeColor,
                                modifier = Modifier.size((20f * scale).dp)
                            )
                        }
                    }

                    // Footer: Wi-Fi connection status + temperature
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 28.dp),
                        horizontalArrangement = Arrangement.spacedBy((8f * scale).dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isWifiLive = if (isPhoneTransmitter) {
                            bridgeState.isWifiConnected
                        } else {
                            remoteBattery?.viaWifi == true && bridgeState.isWifiConnected
                        }
                        Surface(
                            color = effectiveInnerSurfaceColor(
                                baseColor = if (isWifiLive) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                cardOpacity = cardOpacity,
                                minAlpha = 0.25f
                            ),
                            shape = CircleShape
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = (7f * scale).dp, vertical = (3f * scale).dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isWifiLive) Icons.Outlined.Wifi else Icons.Outlined.WifiOff,
                                    contentDescription = null,
                                    tint = if (isWifiLive) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size((12f * scale).dp)
                                )
                                Text(
                                    text = when {
                                        isWifiLive -> stringResource(R.string.phone_battery_wifi_badge)
                                        remoteBattery?.viaBluetooth == true -> stringResource(R.string.phone_battery_bt_badge)
                                        else -> stringResource(R.string.phone_battery_waiting_wifi)
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = (10.5f * scale).sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = if (isWifiLive) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        val temp = remoteBattery?.temperatureC ?: 0f
                        if (!isPhoneTransmitter && temp > 1f) {
                            Text(
                                text = stringResource(R.string.phone_battery_temp_format, temp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = (11f * scale).sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                } else {
                    // Waiting for Wi-Fi connection from phone
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 18.dp),
                        verticalArrangement = Arrangement.spacedBy((6f * scale).dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy((8f * scale).dp)
                        ) {
                            Icon(
                                imageVector = if (bridgeState.isWifiConnected) {
                                    Icons.Outlined.Wifi
                                } else {
                                    Icons.Outlined.WifiOff
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size((22f * scale).dp)
                            )
                            Text(
                                text = stringResource(R.string.phone_battery_waiting_wifi),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = (13.5f * scale).sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (boxMaxHeight >= 112.dp) {
                            Text(
                                text = stringResource(R.string.phone_battery_waiting_desc),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = (11f * scale).sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        FilledTonalButton(
                            onClick = onOpenWifiLinkSettings,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("phone_battery_open_settings")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Wifi,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.phone_battery_link_action),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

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
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            } else if (isMaximized) {
                Surface(
                    onClick = { currentOnToggleMaximize(false) },
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                        .testTag("phone_battery_restore_size_chip")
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

            // Bottom-right corner resize grip
            val resizeDesc = stringResource(R.string.phone_battery_resize_cd)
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
                    .testTag("phone_battery_resize_handle"),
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
