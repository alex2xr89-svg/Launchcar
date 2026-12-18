package com.example.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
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
import com.example.launcher.CarEqualizerRepository
import com.example.launcher.CarEqualizerUiState
import com.example.launcher.EqualizerPreset
import com.example.ui.theme.effectiveCardSurfaceColor
import kotlin.math.roundToInt

@Composable
fun EqualizerCard(
    eqState: CarEqualizerUiState,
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
    onToggleEnabled: () -> Unit,
    onSelectPreset: (EqualizerPreset) -> Unit,
    onCyclePreset: () -> Unit,
    onBandLevelChange: (Int, Int, Boolean) -> Unit,
    onBassBoostChange: (Int, Boolean) -> Unit,
    onResetFlat: () -> Unit,
    onStartMove: () -> Unit,
    onDragMove: (Float, Float) -> Unit,
    onEndMove: () -> Unit,
    onStartResize: () -> Unit,
    onDragResize: (Float, Float) -> Unit,
    onEndResize: () -> Unit,
    onResetLayout: () -> Unit,
    onRemoveCard: () -> Unit,
    onGestureLockChanged: (Boolean) -> Unit,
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
    val currentOnOpenOptions by rememberUpdatedState(onOpenOptions)
    val currentOnCloseOptions by rememberUpdatedState(onCloseOptions)

    val targetWidthFrac = if (isMaximized) 1f else layout.widthFraction
    val targetHeightFrac = if (isMaximized) 1f else layout.heightFraction
    val targetPosXFrac = if (isMaximized) 0f else layout.posXFraction
    val targetPosYFrac = if (isMaximized) 0f else layout.posYFraction

    val animSpec = spring<Float>(stiffness = Spring.StiffnessMediumLow)
    val animWidthFrac by animateFloatAsState(targetValue = targetWidthFrac, animationSpec = animSpec, label = "eqW")
    val animHeightFrac by animateFloatAsState(targetValue = targetHeightFrac, animationSpec = animSpec, label = "eqH")
    val animPosXFrac by animateFloatAsState(targetValue = targetPosXFrac, animationSpec = animSpec, label = "eqX")
    val animPosYFrac by animateFloatAsState(targetValue = targetPosYFrac, animationSpec = animSpec, label = "eqY")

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

    val currentPreset = EqualizerPreset.fromId(eqState.presetId)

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
            .testTag("audio_equalizer_card")
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val scale = minOf(maxWidth / 460.dp, maxHeight / 230.dp).coerceIn(0.65f, 1.4f)
            val padH = (16f * scale).dp
            val padV = (10f * scale).dp
            val topPad = if (isMaximized) maxOf(padV, 32.dp) else padV
            val showCurve = maxHeight >= 150.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = padH, end = padH, top = topPad, bottom = padV),
                verticalArrangement = Arrangement.spacedBy((6f * scale).dp)
            ) {
                // Header bar (double-tap to maximize, tap while maximized to restore)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(isMaximized) {
                            detectTapGestures(
                                onTap = {
                                    currentOnBringToFront()
                                    if (isMaximized) {
                                        currentOnToggleMaximize(false)
                                    }
                                },
                                onDoubleTap = {
                                    currentOnBringToFront()
                                    currentOnToggleMaximize(!isMaximized)
                                }
                            )
                        }
                        .testTag("eq_header_bar"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((7f * scale).dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = if (eqState.isEnabled) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = CircleShape
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = stringResource(R.string.eq_card_title),
                                tint = if (eqState.isEnabled) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier
                                    .padding((5f * scale).dp)
                                    .size((15f * scale).dp)
                            )
                        }

                        Text(
                            text = stringResource(R.string.eq_card_title),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = (13.5f * scale).sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (showOptions) {
                            // Preset cycle chip
                            val presetCd = stringResource(R.string.eq_preset_cycle_cd)
                            Surface(
                                onClick = {
                                    currentOnBringToFront()
                                    onCyclePreset()
                                },
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = CircleShape,
                                border = BorderStroke(
                                    1.dp,
                                    if (eqState.isEnabled) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                    } else {
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                    }
                                ),
                                modifier = Modifier
                                    .semantics { contentDescription = presetCd }
                                    .testTag("eq_preset_cycle_chip")
                            ) {
                                Text(
                                    text = presetLabel(currentPreset),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = (11f * scale).sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = if (eqState.isEnabled) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(
                                        horizontal = (8f * scale).dp,
                                        vertical = (3f * scale).dp
                                    )
                                )
                            }
                        } else {
                            Text(
                                text = presetLabel(currentPreset),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = (10.5f * scale).sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = if (eqState.isEnabled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (showOptions) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy((4f * scale).dp)
                        ) {
                            // DSP Power toggle pill
                            val powerCd = stringResource(R.string.eq_power_toggle_cd)
                            Surface(
                                onClick = {
                                    currentOnBringToFront()
                                    onToggleEnabled()
                                },
                                color = if (eqState.isEnabled) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                shape = CircleShape,
                                border = BorderStroke(
                                    1.dp,
                                    if (eqState.isEnabled) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                    } else {
                                        MaterialTheme.colorScheme.outline
                                    }
                                ),
                                modifier = Modifier
                                    .semantics { contentDescription = powerCd }
                                    .testTag("eq_power_toggle")
                            ) {
                                Row(
                                    modifier = Modifier.padding(
                                        horizontal = (8f * scale).dp,
                                        vertical = (4f * scale).dp
                                    ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PowerSettingsNew,
                                        contentDescription = null,
                                        tint = if (eqState.isEnabled) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size((12f * scale).dp)
                                    )
                                    Text(
                                        text = stringResource(
                                            if (eqState.isEnabled) R.string.eq_power_on else R.string.eq_power_off
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = (10.5f * scale).sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (eqState.isEnabled) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }

                            // Move handle
                            val moveDesc = stringResource(R.string.card_move_cd)
                            Box(
                                modifier = Modifier
                                    .size((30f * scale).dp.coerceAtLeast(28.dp))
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
                                    .testTag("eq_move_handle"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenWith,
                                    contentDescription = moveDesc,
                                    tint = if (isMoving) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size((16f * scale).dp)
                                )
                            }

                            // Maximize / restore button
                            IconButton(
                                onClick = {
                                    currentOnBringToFront()
                                    currentOnToggleMaximize(!isMaximized)
                                },
                                modifier = Modifier
                                    .size((30f * scale).dp.coerceAtLeast(28.dp))
                                    .testTag("eq_maximize_button")
                            ) {
                                Icon(
                                    imageVector = if (isMaximized) {
                                        Icons.Rounded.CloseFullscreen
                                    } else {
                                        Icons.Rounded.OpenInFull
                                    },
                                    contentDescription = stringResource(
                                        if (isMaximized) R.string.player_restore_size else R.string.eq_maximize_cd
                                    ),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size((16f * scale).dp)
                                )
                            }

                            IconButton(
                                onClick = onRemoveCard,
                                modifier = Modifier
                                    .size((30f * scale).dp.coerceAtLeast(28.dp))
                                    .testTag("eq_remove_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.card_remove_cd),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size((16f * scale).dp)
                                )
                            }

                            CardOptionsDoneChip(
                                onClick = { currentOnCloseOptions() },
                                modifier = Modifier.testTag("eq_options_done_button")
                            )
                        }
                    }
                }

                // Expanded preset bar when maximized and options open
                if (isMaximized && showOptions) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EqualizerPreset.SELECTABLE_PRESETS.forEach { preset ->
                            val selected = eqState.isEnabled && currentPreset == preset
                            Surface(
                                onClick = { onSelectPreset(preset) },
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                shape = CircleShape,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                                    }
                                ),
                                modifier = Modifier.testTag("eq_preset_chip_${preset.id}")
                            ) {
                                Text(
                                    text = presetLabel(preset),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Smooth graphic frequency-response curve preview
                if (showCurve) {
                    EqualizerResponseCurve(
                        bandLevelsMb = eqState.bandLevelsMb,
                        minLevelMb = eqState.minLevelMb,
                        maxLevelMb = eqState.maxLevelMb,
                        isEnabled = eqState.isEnabled,
                        isNeonAccent = isNeonAccent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isMaximized) 58.dp else (28f * scale).dp.coerceAtLeast(22.dp))
                    )
                }

                // Graphic vertical band faders
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy((6f * scale).dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isMaximized) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(vertical = 18.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = CarEqualizerRepository.formatDbLabel(eqState.maxLevelMb),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "0 dB",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = CarEqualizerRepository.formatDbLabel(eqState.minLevelMb),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    eqState.bandCenterFreqsHz.forEachIndexed { index, freqHz ->
                        val levelMb = eqState.bandLevelsMb.getOrElse(index) { 0 }
                        GraphicBandFader(
                            bandIndex = index,
                            frequencyHz = freqHz,
                            levelMb = levelMb,
                            minLevelMb = eqState.minLevelMb,
                            maxLevelMb = eqState.maxLevelMb,
                            isEnabled = eqState.isEnabled,
                            isNeonAccent = isNeonAccent,
                            scale = scale,
                            onGestureLockChanged = onGestureLockChanged,
                            onLevelChanged = { nextLevel, persist ->
                                currentOnBringToFront()
                                onBandLevelChange(index, nextLevel, persist)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }

                // Bottom Bass Boost + Reset strip (reserved right corner for resize handle)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = if (!isMaximized && (showOptions || isResizing)) 36.dp else 0.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((8f * scale).dp)
                ) {
                    BassBoostSlider(
                        bassBoostPercent = eqState.bassBoostPercent,
                        isEnabled = eqState.isEnabled,
                        scale = scale,
                        onGestureLockChanged = onGestureLockChanged,
                        onBassBoostChanged = { nextPct, persist ->
                            currentOnBringToFront()
                            onBassBoostChange(nextPct, persist)
                        },
                        modifier = Modifier.weight(1f)
                    )

                    if (showOptions) {
                        val resetCd = stringResource(R.string.eq_reset_cd)
                        Surface(
                            onClick = {
                                currentOnBringToFront()
                                onResetFlat()
                            },
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .size((32f * scale).dp.coerceAtLeast(30.dp))
                                .semantics { contentDescription = resetCd }
                                .testTag("eq_reset_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = resetCd,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size((16f * scale).dp)
                                )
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
                    onClick = { currentOnToggleMaximize(false) },
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                        .testTag("eq_restore_size_chip")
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
                // Bottom-right corner resize handle
                val resizeDesc = stringResource(R.string.eq_resize_cd)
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
                        .testTag("eq_resize_handle"),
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
private fun EqualizerResponseCurve(
    bandLevelsMb: List<Int>,
    minLevelMb: Int,
    maxLevelMb: Int,
    isEnabled: Boolean,
    isNeonAccent: Boolean,
    modifier: Modifier = Modifier
) {
    val activeColor = if (isEnabled) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    }
    val secondaryColor = if (isEnabled) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
    }
    val trackBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    val zeroLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(trackBg)
    ) {
        val w = size.width
        val h = size.height
        val padX = 16.dp.toPx().coerceAtMost(w * 0.12f)
        val padY = 6.dp.toPx().coerceAtMost(h * 0.2f)
        val usableW = (w - padX * 2f).coerceAtLeast(1f)
        val usableH = (h - padY * 2f).coerceAtLeast(1f)
        val range = (maxLevelMb - minLevelMb).coerceAtLeast(1).toFloat()
        val zeroNorm = ((0 - minLevelMb) / range).coerceIn(0f, 1f)
        val zeroY = padY + (1f - zeroNorm) * usableH

        drawLine(
            color = zeroLineColor,
            start = Offset(padX * 0.4f, zeroY),
            end = Offset(w - padX * 0.4f, zeroY),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
        )

        val count = bandLevelsMb.size
        if (count >= 2) {
            val pts = bandLevelsMb.mapIndexed { idx, mb ->
                val x = padX + (idx.toFloat() / (count - 1).toFloat()) * usableW
                val norm = ((mb - minLevelMb) / range).coerceIn(0f, 1f)
                val y = padY + (1f - norm) * usableH
                Offset(x, y)
            }

            val linePath = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                for (i in 0 until pts.size - 1) {
                    val p0 = pts[i]
                    val p1 = pts[i + 1]
                    val midX = (p0.x + p1.x) / 2f
                    cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(pts.last().x, h)
                lineTo(pts.first().x, h)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        activeColor.copy(alpha = if (isEnabled) 0.30f else 0.10f),
                        Color.Transparent
                    )
                )
            )

            if (isNeonAccent && isEnabled) {
                drawPath(
                    path = linePath,
                    color = activeColor.copy(alpha = 0.28f),
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            drawPath(
                path = linePath,
                color = activeColor,
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )

            pts.forEach { pt ->
                drawCircle(
                    color = secondaryColor,
                    radius = 3.2.dp.toPx(),
                    center = pt
                )
            }
        }
    }
}

@Composable
private fun GraphicBandFader(
    bandIndex: Int,
    frequencyHz: Int,
    levelMb: Int,
    minLevelMb: Int,
    maxLevelMb: Int,
    isEnabled: Boolean,
    isNeonAccent: Boolean,
    scale: Float,
    onGestureLockChanged: (Boolean) -> Unit,
    onLevelChanged: (Int, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val freqLabel = CarEqualizerRepository.formatFrequencyLabel(frequencyHz)
    val freqCompact = CarEqualizerRepository.formatFrequencyCompact(frequencyHz)
    val dbCompact = CarEqualizerRepository.formatDbCompact(levelMb)
    val cdText = stringResource(R.string.eq_band_cd, freqLabel)

    val currentMinMb by rememberUpdatedState(minLevelMb)
    val currentMaxMb by rememberUpdatedState(maxLevelMb)
    val currentLevelMb by rememberUpdatedState(levelMb)
    val currentOnLevelChanged by rememberUpdatedState(onLevelChanged)
    val currentOnGestureLock by rememberUpdatedState(onGestureLockChanged)

    var trackHeightPx by remember { mutableIntStateOf(1) }
    var activeDragY by remember { mutableFloatStateOf(0f) }

    val activeColor = if (isEnabled) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    }
    val thumbColor = if (isEnabled) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val trackBg = MaterialTheme.colorScheme.surfaceVariant
    val zeroTickColor = MaterialTheme.colorScheme.outline

    fun levelFromOffsetY(offsetY: Float): Int {
        val h = trackHeightPx.coerceAtLeast(1).toFloat()
        val normFromBottom = (1f - (offsetY / h)).coerceIn(0f, 1f)
        val raw = currentMinMb + normFromBottom * (currentMaxMb - currentMinMb)
        // Snap gently every 50 mB (0.5 dB) for clean car tuning
        val snapped = (raw / 50f).roundToInt() * 50
        return CarEqualizerRepository.clampBandLevel(snapped, currentMinMb, currentMaxMb)
    }

    Column(
        modifier = modifier
            .semantics { contentDescription = "$cdText: $dbCompact dB" }
            .testTag("eq_band_slider_$bandIndex"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = dbCompact,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = (10f * scale).sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = if (isEnabled && levelMb != 0) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .onSizeChanged { trackHeightPx = it.height.coerceAtLeast(1) }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { tapOffset ->
                            currentOnLevelChanged(levelFromOffsetY(tapOffset.y), true)
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { startOffset ->
                            currentOnGestureLock(true)
                            activeDragY = startOffset.y
                            currentOnLevelChanged(levelFromOffsetY(activeDragY), false)
                        },
                        onDragEnd = {
                            currentOnGestureLock(false)
                            currentOnLevelChanged(currentLevelMb, true)
                        },
                        onDragCancel = {
                            currentOnGestureLock(false)
                            currentOnLevelChanged(currentLevelMb, true)
                        },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            activeDragY = (activeDragY + dragAmount)
                                .coerceIn(0f, trackHeightPx.toFloat())
                            currentOnLevelChanged(levelFromOffsetY(activeDragY), false)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackW = 6.dp.toPx().coerceAtLeast(4f)
                val centerX = size.width / 2f
                val padV = 7.dp.toPx()
                val usableH = (size.height - padV * 2f).coerceAtLeast(8f)
                val range = (maxLevelMb - minLevelMb).coerceAtLeast(1).toFloat()

                // Full background groove
                drawRoundRect(
                    color = trackBg,
                    topLeft = Offset(centerX - trackW / 2f, padV),
                    size = Size(trackW, usableH),
                    cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
                )

                // 0 dB center notch
                val zeroNorm = ((0 - minLevelMb) / range).coerceIn(0f, 1f)
                val zeroY = padV + (1f - zeroNorm) * usableH
                drawLine(
                    color = zeroTickColor.copy(alpha = 0.65f),
                    start = Offset(centerX - trackW * 1.4f, zeroY),
                    end = Offset(centerX + trackW * 1.4f, zeroY),
                    strokeWidth = 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Active gain bar from 0 dB toward thumb
                val levelNorm = ((levelMb - minLevelMb) / range).coerceIn(0f, 1f)
                val thumbY = padV + (1f - levelNorm) * usableH
                val barTop = minOf(thumbY, zeroY)
                val barHeight = kotlin.math.abs(thumbY - zeroY).coerceAtLeast(2f)

                if (isNeonAccent && isEnabled) {
                    drawRoundRect(
                        color = activeColor.copy(alpha = 0.25f),
                        topLeft = Offset(centerX - trackW, barTop),
                        size = Size(trackW * 2f, barHeight),
                        cornerRadius = CornerRadius(trackW, trackW)
                    )
                }

                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(centerX - trackW / 2f, barTop),
                    size = Size(trackW, barHeight),
                    cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
                )

                // Fader thumb
                val thumbRadius = 6.5.dp.toPx().coerceIn(5f, 10.dp.toPx())
                drawCircle(
                    color = thumbColor,
                    radius = thumbRadius,
                    center = Offset(centerX, thumbY)
                )
            }
        }

        Text(
            text = freqCompact,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = (10f * scale).sp,
                fontWeight = FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun BassBoostSlider(
    bassBoostPercent: Int,
    isEnabled: Boolean,
    scale: Float,
    onGestureLockChanged: (Boolean) -> Unit,
    onBassBoostChanged: (Int, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentPercent by rememberUpdatedState(bassBoostPercent)
    val currentOnChanged by rememberUpdatedState(onBassBoostChanged)
    val currentOnGestureLock by rememberUpdatedState(onGestureLockChanged)
    val bassCd = stringResource(R.string.eq_bass_boost_cd)

    var barWidthPx by remember { mutableIntStateOf(1) }
    var dragX by remember { mutableFloatStateOf(0f) }

    val activeColor = if (isEnabled) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    }
    val trackBg = MaterialTheme.colorScheme.surfaceVariant
    val thumbColor = if (isEnabled) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    fun percentFromX(x: Float): Int {
        val w = barWidthPx.coerceAtLeast(1).toFloat()
        return ((x / w) * 100f).roundToInt().coerceIn(0, 100)
    }

    Row(
        modifier = modifier
            .semantics { contentDescription = "$bassCd: $bassBoostPercent%" }
            .testTag("eq_bass_boost_slider"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy((8f * scale).dp)
    ) {
        Text(
            text = stringResource(R.string.eq_bass_boost_label),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = (11f * scale).sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .height(26.dp)
                .onSizeChanged { barWidthPx = it.width.coerceAtLeast(1) }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { tap ->
                            currentOnChanged(percentFromX(tap.x), true)
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { start ->
                            currentOnGestureLock(true)
                            dragX = start.x
                            currentOnChanged(percentFromX(dragX), false)
                        },
                        onDragEnd = {
                            currentOnGestureLock(false)
                            currentOnChanged(currentPercent, true)
                        },
                        onDragCancel = {
                            currentOnGestureLock(false)
                            currentOnChanged(currentPercent, true)
                        },
                        onHorizontalDrag = { change, deltaX ->
                            change.consume()
                            dragX = (dragX + deltaX).coerceIn(0f, barWidthPx.toFloat())
                            currentOnChanged(percentFromX(dragX), false)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackH = 6.dp.toPx()
                val cy = size.height / 2f
                val padX = 6.dp.toPx()
                val usableW = (size.width - padX * 2f).coerceAtLeast(8f)
                val fillW = usableW * (bassBoostPercent / 100f).coerceIn(0f, 1f)

                drawRoundRect(
                    color = trackBg,
                    topLeft = Offset(padX, cy - trackH / 2f),
                    size = Size(usableW, trackH),
                    cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                )

                if (fillW > 1f) {
                    drawRoundRect(
                        color = activeColor,
                        topLeft = Offset(padX, cy - trackH / 2f),
                        size = Size(fillW, trackH),
                        cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                    )
                }

                drawCircle(
                    color = thumbColor,
                    radius = 5.5.dp.toPx(),
                    center = Offset(padX + fillW, cy)
                )
            }
        }

        Text(
            text = "$bassBoostPercent%",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = (10.5f * scale).sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = if (isEnabled && bassBoostPercent > 0) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1
        )
    }
}

@Composable
private fun presetLabel(preset: EqualizerPreset): String = when (preset) {
    EqualizerPreset.FLAT -> stringResource(R.string.eq_preset_flat)
    EqualizerPreset.BASS -> stringResource(R.string.eq_preset_bass)
    EqualizerPreset.VOCAL -> stringResource(R.string.eq_preset_vocal)
    EqualizerPreset.ROCK -> stringResource(R.string.eq_preset_rock)
    EqualizerPreset.POP -> stringResource(R.string.eq_preset_pop)
    EqualizerPreset.JAZZ -> stringResource(R.string.eq_preset_jazz)
    EqualizerPreset.ELECTRONIC -> stringResource(R.string.eq_preset_electronic)
    EqualizerPreset.CUSTOM -> stringResource(R.string.eq_preset_custom)
}
