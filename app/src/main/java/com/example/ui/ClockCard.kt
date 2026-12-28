package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Schedule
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
import androidx.compose.ui.graphics.Color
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
import com.example.ui.theme.effectiveCardSurfaceColor
import com.example.ui.theme.effectiveInnerSurfaceColor
import kotlin.math.roundToInt

@Composable
fun ClockCard(
    clockText: String,
    dateText: String,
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
    onOpenOptions: () -> Unit,
    onCloseOptions: () -> Unit,
    onBringToFront: () -> Unit,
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
    val animWidthFrac by animateFloatAsState(targetValue = targetWidthFrac, animationSpec = animSpec, label = "clockW")
    val animHeightFrac by animateFloatAsState(targetValue = targetHeightFrac, animationSpec = animSpec, label = "clockH")
    val animPosXFrac by animateFloatAsState(targetValue = targetPosXFrac, animationSpec = animSpec, label = "clockX")
    val animPosYFrac by animateFloatAsState(targetValue = targetPosYFrac, animationSpec = animSpec, label = "clockY")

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

    val cardShape = RoundedCornerShape(22.dp)
    Surface(
        color = Color.Transparent,
        shape = cardShape,
        border = veloGlassBorderStroke(
            isNeonAccent = isNeonAccent,
            isMoving = isMoving,
            isResizing = isResizing,
            isDropBlocked = isDropBlocked,
            cardOpacity = cardOpacity
        ),
        modifier = modifier
            .offset { IntOffset(offsetXPx, offsetYPx) }
            .size(width = cardWidth, height = cardHeight)
            .veloGlassBackdrop(
                baseColor = MaterialTheme.colorScheme.surface,
                cardOpacity = cardOpacity,
                accentColor = MaterialTheme.colorScheme.primary,
                shape = cardShape,
                isMaximized = isMaximized,
                isNeonAccent = isNeonAccent,
                cornerRadiusDp = 22.dp
            )
            .cardLongPressOptionsAndDrag(
                onLongPressOptions = {
                    currentOnBringToFront()
                    onOpenOptions()
                },
                onStartMove = onStartMove,
                onDragMove = onDragMove,
                onEndMove = onEndMove
            )
            .testTag("system_clock_card")
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val scale = minOf(maxWidth / 280.dp, maxHeight / 140.dp).coerceIn(0.6f, 3.5f)

            // Huge time display filling card dimensions perfectly
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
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
                    }
                    .testTag("clock_card_content")
            ) {
                Text(
                    text = clockText.ifEmpty { "12:00" },
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = (72f * scale).sp,
                        lineHeight = (74f * scale).sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("clock_card_time_text")
                )

                if (dateText.isNotBlank()) {
                    Spacer(modifier = Modifier.size((4f * scale).dp))
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = (16f * scale).sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("clock_card_date_text")
                    )
                }
            }

            // Options chrome only shown after long-pressing this card
            AnimatedVisibility(
                visible = showOptions && !isMoving && !isResizing,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxSize()
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    val moveDesc = stringResource(R.string.card_move_cd)
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 8.dp, top = 6.dp)
                            .size(32.dp)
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
                            .testTag("clock_move_handle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenWith,
                            contentDescription = moveDesc,
                            tint = if (isMoving) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 8.dp, top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)
                    ) {
                        CardOptionsDoneChip(
                            onClick = onCloseOptions,
                            modifier = Modifier.testTag("clock_options_done_button")
                        )

                        val removeDesc = stringResource(R.string.card_remove_cd)
                        Surface(
                            onClick = {
                                onCloseOptions()
                                onRemoveCard()
                            },
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .size(28.dp)
                                .semantics { contentDescription = removeDesc }
                                .testTag("clock_remove_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = removeDesc,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Transient drag / size badge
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
            } else if (isMaximized && showOptions) {
                Surface(
                    onClick = { currentOnToggleMaximize(false) },
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                        .testTag("clock_restore_size_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(5.dp)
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

            // Bottom-right corner resize grip (only while long-press options or resize active)
            if (showOptions || isResizing) {
                val resizeDesc = stringResource(R.string.clock_resize_cd)
                val gripColor = if (isResizing) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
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
                        .testTag("clock_resize_handle"),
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
