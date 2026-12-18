package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Splitscreen
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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
import com.example.launcher.AndroidAutoLaunchMode
import com.example.launcher.AndroidAutoUiState
import com.example.launcher.AppEntry
import com.example.ui.theme.effectiveCardSurfaceColor
import com.example.ui.theme.effectiveInnerSurfaceColor
import kotlin.math.roundToInt

@Composable
fun AndroidAutoCard(
    androidAutoState: AndroidAutoUiState,
    installedApps: List<AppEntry>,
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
    onLaunchAndroidAuto: (String?) -> Unit,
    onSelectPackage: (String) -> Unit,
    onSelectLaunchMode: (AndroidAutoLaunchMode) -> Unit,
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

    var showReceiverPicker by remember { mutableStateOf(false) }

    val targetWidthFrac = if (isMaximized) 1f else layout.widthFraction
    val targetHeightFrac = if (isMaximized) 1f else layout.heightFraction
    val targetPosXFrac = if (isMaximized) 0f else layout.posXFraction
    val targetPosYFrac = if (isMaximized) 0f else layout.posYFraction

    val animSpec = spring<Float>(stiffness = Spring.StiffnessMediumLow)
    val animWidthFrac by animateFloatAsState(targetValue = targetWidthFrac, animationSpec = animSpec, label = "aaW")
    val animHeightFrac by animateFloatAsState(targetValue = targetHeightFrac, animationSpec = animSpec, label = "aaH")
    val animPosXFrac by animateFloatAsState(targetValue = targetPosXFrac, animationSpec = animSpec, label = "aaX")
    val animPosYFrac by animateFloatAsState(targetValue = targetPosYFrac, animationSpec = animSpec, label = "aaY")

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

    val activeReceiver = androidAutoState.activeReceiver
    val isSplitMode = androidAutoState.launchMode == AndroidAutoLaunchMode.SPLIT_SCREEN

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
                    onOpenOptions()
                },
                onStartMove = onStartMove,
                onDragMove = onDragMove,
                onEndMove = onEndMove
            )
            .testTag("android_auto_card")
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
            val boxMaxWidth = maxWidth
            val boxMaxHeight = maxHeight
            val scale = minOf(boxMaxWidth / 250.dp, boxMaxHeight / 150.dp).coerceIn(0.62f, 2.2f)
            val padH = (11f * scale).dp
            val padV = (8f * scale).dp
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
                                imageVector = Icons.Outlined.DirectionsCar,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier
                                    .padding((5f * scale).dp)
                                    .size((14f * scale).dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.android_auto_card_title),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = (13f * scale).sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    AnimatedVisibility(
                        visible = showOptions && !isMoving && !isResizing,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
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
                                    .testTag("android_auto_move_handle"),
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
                                    .testTag("android_auto_maximize_button")
                            ) {
                                Icon(
                                    imageVector = if (isMaximized) {
                                        Icons.Rounded.CloseFullscreen
                                    } else {
                                        Icons.Rounded.OpenInFull
                                    },
                                    contentDescription = stringResource(
                                        if (isMaximized) R.string.player_restore_size else R.string.android_auto_maximize_cd
                                    ),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size((15f * scale).dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    onCloseOptions()
                                    onRemoveCard()
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size((28f * scale).dp.coerceAtLeast(24.dp))
                                    .testTag("android_auto_remove_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.card_remove_cd),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size((15f * scale).dp)
                                )
                            }

                            CardOptionsDoneChip(
                                onClick = onCloseOptions,
                                modifier = Modifier.testTag("android_auto_options_done_button")
                            )
                        }
                    }
                }

                // Body: projection badge + active receiver info + primary CTA
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy((7f * scale).dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((10f * scale).dp)
                    ) {
                        val badgeColor = if (activeReceiver != null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Surface(
                            color = effectiveInnerSurfaceColor(
                                baseColor = MaterialTheme.colorScheme.primaryContainer,
                                cardOpacity = cardOpacity,
                                minAlpha = 0.28f
                            ),
                            shape = CircleShape,
                            modifier = Modifier.size((40f * scale).dp.coerceAtLeast(32.dp))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.size((22f * scale).dp)) {
                                    val w = size.width
                                    val h = size.height
                                    val outer = Path().apply {
                                        moveTo(w * 0.5f, h * 0.08f)
                                        lineTo(w * 0.92f, h * 0.88f)
                                        lineTo(w * 0.5f, h * 0.70f)
                                        lineTo(w * 0.08f, h * 0.88f)
                                        close()
                                    }
                                    drawPath(
                                        path = outer,
                                        color = badgeColor,
                                        style = Stroke(
                                            width = 2.4.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = activeReceiver?.label
                                    ?: stringResource(R.string.android_auto_no_receiver),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = (14.5f * scale).sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("android_auto_receiver_label")
                            )
                            if (boxMaxHeight >= 132.dp || isMaximized) {
                                Text(
                                    text = if (activeReceiver != null) {
                                        stringResource(R.string.android_auto_ready_format, activeReceiver.label)
                                    } else {
                                        stringResource(R.string.android_auto_no_receiver_desc)
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = (11f * scale).sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = if (isMaximized) 2 else 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            currentOnBringToFront()
                            if (activeReceiver != null) {
                                onLaunchAndroidAuto(activeReceiver.packageName)
                            } else {
                                showReceiverPicker = true
                            }
                        },
                        shape = RoundedCornerShape((14f * scale).dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (activeReceiver != null) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                            contentColor = if (activeReceiver != null) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            }
                        ),
                        contentPadding = PaddingValues(
                            horizontal = (12f * scale).dp,
                            vertical = (8f * scale).dp
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("android_auto_launch_button")
                    ) {
                        Icon(
                            imageVector = if (activeReceiver != null) {
                                Icons.Rounded.PlayArrow
                            } else {
                                Icons.Outlined.Apps
                            },
                            contentDescription = null,
                            modifier = Modifier.size((18f * scale).dp)
                        )
                        Spacer(modifier = Modifier.width((6f * scale).dp))
                        Text(
                            text = if (activeReceiver != null) {
                                stringResource(R.string.android_auto_launch_button)
                            } else {
                                stringResource(R.string.android_auto_choose_app)
                            },
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = (12.5f * scale).sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Footer controls: Launch mode chip + Change receiver chip (only after long-press)
                AnimatedVisibility(
                    visible = showOptions && !isMoving && !isResizing,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 30.dp),
                        horizontalArrangement = Arrangement.spacedBy((6f * scale).dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = {
                                val nextMode = if (isSplitMode) {
                                    AndroidAutoLaunchMode.FULLSCREEN
                                } else {
                                    AndroidAutoLaunchMode.SPLIT_SCREEN
                                }
                                onSelectLaunchMode(nextMode)
                            },
                            color = effectiveInnerSurfaceColor(
                                baseColor = if (isSplitMode) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                cardOpacity = cardOpacity,
                                minAlpha = 0.25f
                            ),
                            shape = CircleShape,
                            border = BorderStroke(
                                1.dp,
                                if (isSplitMode) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .weight(1f, fill = false)
                                .testTag("android_auto_mode_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    horizontal = (8f * scale).dp,
                                    vertical = (5f * scale).dp
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSplitMode) {
                                        Icons.Outlined.Splitscreen
                                    } else {
                                        Icons.Outlined.Fullscreen
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size((13f * scale).dp)
                                )
                                Text(
                                    text = stringResource(
                                        if (isSplitMode) R.string.android_auto_mode_split
                                        else R.string.android_auto_mode_fullscreen
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = (10.5f * scale).sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            onClick = { showReceiverPicker = true },
                            color = effectiveInnerSurfaceColor(
                                baseColor = MaterialTheme.colorScheme.surfaceVariant,
                                cardOpacity = cardOpacity,
                                minAlpha = 0.25f
                            ),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .weight(1f, fill = false)
                                .testTag("android_auto_picker_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    horizontal = (8f * scale).dp,
                                    vertical = (5f * scale).dp
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Apps,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size((13f * scale).dp)
                                )
                                Text(
                                    text = stringResource(R.string.android_auto_change_app),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = (10.5f * scale).sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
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
            } else if (isMaximized && showOptions) {
                Surface(
                    onClick = { currentOnToggleMaximize(false) },
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                        .testTag("android_auto_restore_size_chip")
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

            // Bottom-right corner resize grip (only visible while long-press options or resize active)
            if (showOptions || isResizing) {
                val resizeDesc = stringResource(R.string.android_auto_resize_cd)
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
                        .testTag("android_auto_resize_handle"),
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

    if (showReceiverPicker) {
        AndroidAutoReceiverPickerDialog(
            androidAutoState = androidAutoState,
            installedApps = installedApps,
            onSelectPackage = { pkg ->
                onSelectPackage(pkg)
                showReceiverPicker = false
            },
            onDismiss = { showReceiverPicker = false }
        )
    }
}

@Composable
private fun AndroidAutoReceiverPickerDialog(
    androidAutoState: AndroidAutoUiState,
    installedApps: List<AppEntry>,
    onSelectPackage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var filterQuery by remember { mutableStateOf("") }
    val normalizedFilter = remember(filterQuery) { AppEntry.normalizeText(filterQuery) }
    val detectedPkgs = remember(androidAutoState.detectedReceivers) {
        androidAutoState.detectedReceivers.map { it.packageName }.toSet()
    }
    val filteredInstalledApps = remember(installedApps, normalizedFilter, detectedPkgs) {
        installedApps
            .filter { it.packageName !in detectedPkgs }
            .filter {
                normalizedFilter.isEmpty() ||
                    it.normalizedLabel.contains(normalizedFilter) ||
                    it.packageName.lowercase().contains(normalizedFilter)
            }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.android_auto_picker_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (filterQuery.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.search_placeholder),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BasicTextField(
                                value = filterQuery,
                                onValueChange = { filterQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("android_auto_picker_search")
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item {
                        val isAutoSelected = androidAutoState.preferredPackage.isBlank()
                        Surface(
                            color = if (isAutoSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { onSelectPackage("") }
                                .testTag("android_auto_picker_auto")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.android_auto_auto_detect),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.android_auto_auto_detect_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isAutoSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (androidAutoState.detectedReceivers.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.android_auto_detected_section),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(androidAutoState.detectedReceivers, key = { "det_${it.packageName}" }) { receiver ->
                            ReceiverPickerRow(
                                label = receiver.label,
                                packageName = receiver.packageName,
                                selected = androidAutoState.preferredPackage == receiver.packageName ||
                                    (androidAutoState.preferredPackage.isBlank() &&
                                        androidAutoState.activeReceiver?.packageName == receiver.packageName),
                                onClick = { onSelectPackage(receiver.packageName) }
                            )
                        }
                    }

                    if (filteredInstalledApps.isNotEmpty()) {
                        item {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                text = stringResource(R.string.android_auto_all_apps_section),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        items(filteredInstalledApps, key = { "app_${it.packageName}" }) { app ->
                            ReceiverPickerRow(
                                label = app.label,
                                packageName = app.packageName,
                                selected = androidAutoState.preferredPackage == app.packageName,
                                onClick = { onSelectPackage(app.packageName) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.back_cd))
            }
        }
    )
}

@Composable
private fun ReceiverPickerRow(
    label: String,
    packageName: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = packageName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
