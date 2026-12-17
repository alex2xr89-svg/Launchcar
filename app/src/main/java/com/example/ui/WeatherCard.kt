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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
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
import com.example.launcher.WeatherData
import com.example.ui.theme.effectiveCardSurfaceColor
import kotlin.math.roundToInt

@Composable
fun WeatherCard(
    weather: WeatherData,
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
    onStartMove: () -> Unit,
    onDragMove: (Float, Float) -> Unit,
    onEndMove: () -> Unit,
    onStartResize: () -> Unit,
    onDragResize: (Float, Float) -> Unit,
    onEndResize: () -> Unit,
    onResetLayout: () -> Unit,
    onRefreshWeather: () -> Unit,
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
    val animWidthFrac by animateFloatAsState(targetValue = targetWidthFrac, animationSpec = animSpec, label = "weatherW")
    val animHeightFrac by animateFloatAsState(targetValue = targetHeightFrac, animationSpec = animSpec, label = "weatherH")
    val animPosXFrac by animateFloatAsState(targetValue = targetPosXFrac, animationSpec = animSpec, label = "weatherX")
    val animPosYFrac by animateFloatAsState(targetValue = targetPosYFrac, animationSpec = animSpec, label = "weatherY")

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

    val weatherIcon = when {
        weather.weatherCode in 50..99 -> Icons.Rounded.WaterDrop
        weather.weatherCode in 1..49 -> Icons.Outlined.Cloud
        weather.tempCelsius >= 18 -> Icons.Outlined.WbSunny
        else -> Icons.Outlined.Cloud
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
            .testTag("weather_card")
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
            val scale = minOf(maxWidth / 280.dp, maxHeight / 150.dp).coerceIn(0.65f, 2.4f)
            val padH = (14f * scale).dp
            val padV = (10f * scale).dp
            val topPad = if (isMaximized) maxOf(padV, 30.dp) else padV

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = padH, end = padH, top = topPad, bottom = padV),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header bar: weather badge + location + action controls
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
                                imageVector = weatherIcon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier
                                    .padding((5f * scale).dp)
                                    .size((14f * scale).dp)
                            )
                        }
                        Text(
                            text = weather.locationName,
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
                        horizontalArrangement = Arrangement.spacedBy((2f * scale).dp)
                    ) {
                        IconButton(
                            onClick = {
                                currentOnBringToFront()
                                onRefreshWeather()
                            },
                            modifier = Modifier
                                .size((28f * scale).dp.coerceAtLeast(26.dp))
                                .testTag("refresh_weather_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = stringResource(R.string.cd_refresh_weather),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size((15f * scale).dp)
                            )
                        }

                        val moveDesc = stringResource(R.string.card_move_cd)
                        Box(
                            modifier = Modifier
                                .size((28f * scale).dp.coerceAtLeast(26.dp))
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
                                .testTag("weather_move_handle"),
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
                                .size((28f * scale).dp.coerceAtLeast(26.dp))
                                .testTag("weather_maximize_button")
                        ) {
                            Icon(
                                imageVector = if (isMaximized) {
                                    Icons.Rounded.CloseFullscreen
                                } else {
                                    Icons.Rounded.OpenInFull
                                },
                                contentDescription = stringResource(
                                    if (isMaximized) R.string.player_restore_size else R.string.clock_maximize_cd
                                ),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size((15f * scale).dp)
                            )
                        }

                        IconButton(
                            onClick = onRemoveCard,
                            modifier = Modifier
                                .size((28f * scale).dp.coerceAtLeast(26.dp))
                                .testTag("weather_remove_button")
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

                // Center: Temperature, Condition & Hero Weather Icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${weather.tempCelsius}°C",
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontSize = (36f * scale).sp,
                                lineHeight = (38f * scale).sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            modifier = Modifier.testTag("weather_temp_text")
                        )
                        Text(
                            text = weather.condition,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = (13.5f * scale).sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("weather_condition_text")
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape((16f * scale).dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.size((52f * scale).dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = weatherIcon,
                                contentDescription = weather.condition,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size((28f * scale).dp)
                            )
                        }
                    }
                }

                // Footer: Humidity & Wind (leaving space on the right for the resize grip)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 26.dp),
                    horizontalArrangement = Arrangement.spacedBy((16f * scale).dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WaterDrop,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size((14f * scale).dp)
                        )
                        Text(
                            text = "${weather.humidity}%",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = (12.5f * scale).sp,
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Air,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size((14f * scale).dp)
                        )
                        Text(
                            text = "${weather.windSpeedKmh.roundToInt()} km/h",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = (12.5f * scale).sp,
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Transient drag / size badge or restore chip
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
                        .testTag("weather_restore_size_chip")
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
            val resizeDesc = stringResource(R.string.odometer_resize_cd)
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
                    .testTag("weather_resize_handle"),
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
