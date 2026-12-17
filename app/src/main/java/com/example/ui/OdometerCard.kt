package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.launcher.OdometerDisplayMode
import com.example.launcher.OdometerUiState
import com.example.ui.theme.effectiveCardSurfaceColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val DIAL_MAX_KMH = 200f
private const val DIAL_START_ANGLE = 155f
private const val DIAL_SWEEP_ANGLE = 230f
private const val DIAL_BOTTOM_FACTOR = 0.56f
private const val DIAL_TOTAL_HEIGHT_FACTOR = 1.0f + DIAL_BOTTOM_FACTOR

@Composable
fun OdometerCard(
    odometerState: OdometerUiState,
    displayMode: OdometerDisplayMode,
    layout: NormalizedCardLayout,
    isMoving: Boolean,
    isResizing: Boolean,
    isNeonAccent: Boolean,
    isMaximized: Boolean,
    availWidthPx: Float,
    availHeightPx: Float,
    minWidthPx: Float,
    minHeightPx: Float,
    onChangeDisplayMode: (OdometerDisplayMode) -> Unit,
    onToggleMaximize: (Boolean) -> Unit,
    onBringToFront: () -> Unit,
    onRequestGpsPermission: () -> Unit,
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
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    val currentOnStartMove by androidx.compose.runtime.rememberUpdatedState(onStartMove)
    val currentOnDragMove by androidx.compose.runtime.rememberUpdatedState(onDragMove)
    val currentOnEndMove by androidx.compose.runtime.rememberUpdatedState(onEndMove)
    val currentOnStartResize by androidx.compose.runtime.rememberUpdatedState(onStartResize)
    val currentOnDragResize by androidx.compose.runtime.rememberUpdatedState(onDragResize)
    val currentOnEndResize by androidx.compose.runtime.rememberUpdatedState(onEndResize)
    val currentOnResetLayout by androidx.compose.runtime.rememberUpdatedState(onResetLayout)
    val currentOnToggleMaximize by androidx.compose.runtime.rememberUpdatedState(onToggleMaximize)
    val currentOnBringToFront by androidx.compose.runtime.rememberUpdatedState(onBringToFront)

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            onRequestGpsPermission()
        }
    }

    val targetWidthFrac = if (isMaximized) 1f else layout.widthFraction
    val targetHeightFrac = if (isMaximized) 1f else layout.heightFraction
    val targetPosXFrac = if (isMaximized) 0f else layout.posXFraction
    val targetPosYFrac = if (isMaximized) 0f else layout.posYFraction

    val animSpec = spring<Float>(stiffness = Spring.StiffnessMediumLow)
    val animWidthFrac by animateFloatAsState(targetValue = targetWidthFrac, animationSpec = animSpec, label = "odoW")
    val animHeightFrac by animateFloatAsState(targetValue = targetHeightFrac, animationSpec = animSpec, label = "odoH")
    val animPosXFrac by animateFloatAsState(targetValue = targetPosXFrac, animationSpec = animSpec, label = "odoX")
    val animPosYFrac by animateFloatAsState(targetValue = targetPosYFrac, animationSpec = animSpec, label = "odoY")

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

    val animatedSpeedKmh by animateFloatAsState(
        targetValue = odometerState.speedKmh.coerceIn(0f, DIAL_MAX_KMH),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "odoSpeed"
    )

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
            .pointerInput(isMaximized, odometerState.hasLocationPermission) {
                detectTapGestures(
                    onTap = {
                        currentOnBringToFront()
                        if (isMaximized) {
                            currentOnToggleMaximize(false)
                        } else if (!odometerState.hasLocationPermission) {
                            val hasFine = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            val hasCoarse = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasFine || hasCoarse) {
                                onRequestGpsPermission()
                            } else {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    )
                                )
                            }
                        }
                    },
                    onDoubleTap = {
                        currentOnBringToFront()
                        currentOnToggleMaximize(!isMaximized)
                    }
                )
            }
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
            .testTag("gps_odometer_card")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val contentModifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (isMaximized) 22.dp else 10.dp,
                    end = if (isMaximized) 22.dp else 10.dp,
                    top = if (isMaximized) 42.dp else 28.dp,
                    bottom = if (isMaximized) 16.dp else 8.dp
                )

            if (displayMode == OdometerDisplayMode.DIGITAL) {
                DigitalSpeedometerDisplay(
                    displayedSpeedKmh = animatedSpeedKmh,
                    rawSpeedKmh = odometerState.speedKmh,
                    isNeonAccent = isNeonAccent,
                    modifier = contentModifier
                )
            } else {
                SpeedometerGauge(
                    displayedSpeedKmh = animatedSpeedKmh,
                    rawSpeedKmh = odometerState.speedKmh,
                    isNeonAccent = isNeonAccent,
                    modifier = contentModifier
                )
            }

            // Minimalist text-only Analog / Digital mode pill (top-left)
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                shape = CircleShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 10.dp, top = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isAnalog = displayMode == OdometerDisplayMode.ANALOG
                    Surface(
                        onClick = {
                            currentOnBringToFront()
                            onChangeDisplayMode(OdometerDisplayMode.ANALOG)
                        },
                        color = if (isAnalog) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                        shape = CircleShape,
                        modifier = Modifier.testTag("odometer_mode_analog")
                    ) {
                        Text(
                            text = stringResource(R.string.odometer_mode_analog),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = if (isAnalog) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isAnalog) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Surface(
                        onClick = {
                            currentOnBringToFront()
                            onChangeDisplayMode(OdometerDisplayMode.DIGITAL)
                        },
                        color = if (!isAnalog) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                        shape = CircleShape,
                        modifier = Modifier.testTag("odometer_mode_digital")
                    ) {
                        Text(
                            text = stringResource(R.string.odometer_mode_digital),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = if (!isAnalog) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (!isAnalog) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Remove card button (top-right)
            val removeDesc = stringResource(R.string.card_remove_cd)
            Surface(
                onClick = onRemoveCard,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                shape = CircleShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 10.dp, top = 8.dp)
                    .size(28.dp)
                    .semantics { contentDescription = removeDesc }
                    .testTag("odometer_remove_button")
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

            // Transient size / move indicator only while dragging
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
                        .padding(top = 8.dp)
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
            }

            // Corner Resize Grip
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
                    .testTag("odometer_resize_handle"),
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

@Composable
private fun SpeedometerGauge(
    displayedSpeedKmh: Float,
    rawSpeedKmh: Float,
    isNeonAccent: Boolean,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant
    val labelTextArgb = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val padPx = with(density) { 4.dp.toPx() }

        val usableW = (widthPx - padPx * 2f).coerceAtLeast(24f)
        val usableH = (heightPx - padPx * 2f).coerceAtLeast(24f)
        val outerBoundRadiusPx = minOf(usableW / 2f, usableH / DIAL_TOTAL_HEIGHT_FACTOR)
        val outerBoundRadiusDp = with(density) { outerBoundRadiusPx.toDp() }
        val dialScale = (outerBoundRadiusDp / 90.dp).coerceIn(0.65f, 3.0f)
        val showTickLabels = outerBoundRadiusDp >= 78.dp

        val centerYPx = (heightPx - outerBoundRadiusPx * DIAL_TOTAL_HEIGHT_FACTOR) / 2f + outerBoundRadiusPx
        val textCenterOffsetPx = (centerYPx - (heightPx / 2f) - outerBoundRadiusPx * 0.05f).roundToInt()

        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = (outerBoundRadiusPx * 0.11f).coerceIn(5.dp.toPx(), 24.dp.toPx())
            val arcRadius = (outerBoundRadiusPx - strokePx * 0.65f).coerceAtLeast(16f)
            val arcDiameter = arcRadius * 2f
            val center = Offset(size.width / 2f, centerYPx)
            val topLeft = Offset(center.x - arcRadius, center.y - arcRadius)
            val arcSize = Size(arcDiameter, arcDiameter)

            // Background track arc
            drawArc(
                color = trackColor,
                startAngle = DIAL_START_ANGLE,
                sweepAngle = DIAL_SWEEP_ANGLE,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Active speed arc (+ glow when Neon accent is enabled)
            val progress = (displayedSpeedKmh / DIAL_MAX_KMH).coerceIn(0f, 1f)
            val activeSweep = DIAL_SWEEP_ANGLE * progress
            if (activeSweep > 0.5f) {
                if (isNeonAccent) {
                    drawArc(
                        color = primaryColor.copy(alpha = 0.25f),
                        startAngle = DIAL_START_ANGLE,
                        sweepAngle = activeSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx * 1.65f, cap = StrokeCap.Round)
                    )
                }
                drawArc(
                    color = primaryColor,
                    startAngle = DIAL_START_ANGLE,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }

            // Major (every 20) & minor (every 10) ticks around the dial
            val labelPaint = if (showTickLabels) {
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = labelTextArgb
                    textSize = (outerBoundRadiusPx * 0.125f).coerceIn(9.sp.toPx(), 24.sp.toPx())
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
            } else {
                null
            }

            for (step in 0..20) {
                val speedMark = step * 10
                val isMajor = step % 2 == 0
                val angleDeg = DIAL_START_ANGLE + (speedMark / DIAL_MAX_KMH) * DIAL_SWEEP_ANGLE
                val angleRad = angleDeg * (PI / 180.0)
                val cosA = cos(angleRad).toFloat()
                val sinA = sin(angleRad).toFloat()

                val outerTickR = arcRadius - strokePx * 0.72f
                val tickLength = outerBoundRadiusPx * (if (isMajor) 0.105f else 0.058f)
                val innerTickR = outerTickR - tickLength
                drawLine(
                    color = if (speedMark <= displayedSpeedKmh) primaryColor else tickColor.copy(alpha = 0.55f),
                    start = Offset(center.x + innerTickR * cosA, center.y + innerTickR * sinA),
                    end = Offset(center.x + outerTickR * cosA, center.y + outerTickR * sinA),
                    strokeWidth = (outerBoundRadiusPx * (if (isMajor) 0.028f else 0.015f))
                        .coerceIn(1.2.dp.toPx(), 5.dp.toPx()),
                    cap = StrokeCap.Round
                )

                if (labelPaint != null && speedMark % 40 == 0) {
                    val textR = innerTickR - outerBoundRadiusPx * 0.125f
                    drawContext.canvas.nativeCanvas.drawText(
                        speedMark.toString(),
                        center.x + textR * cosA,
                        center.y + textR * sinA + labelPaint.textSize * 0.35f,
                        labelPaint
                    )
                }
            }

            // Peripheral speed needle on the outer ring so center numbers stay crystal clear
            val needleAngleDeg = DIAL_START_ANGLE + activeSweep
            val needleRad = needleAngleDeg * (PI / 180.0)
            val needleStartR = arcRadius * 0.62f
            val needleEndR = arcRadius + strokePx * 0.25f
            drawLine(
                color = secondaryColor,
                start = Offset(
                    center.x + needleStartR * cos(needleRad).toFloat(),
                    center.y + needleStartR * sin(needleRad).toFloat()
                ),
                end = Offset(
                    center.x + needleEndR * cos(needleRad).toFloat(),
                    center.y + needleEndR * sin(needleRad).toFloat()
                ),
                strokeWidth = (outerBoundRadiusPx * 0.036f).coerceIn(2.5.dp.toPx(), 7.dp.toPx()),
                cap = StrokeCap.Round
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.offset { IntOffset(0, textCenterOffsetPx) }
        ) {
            Text(
                text = rawSpeedKmh.roundToInt().toString(),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = (46f * dialScale).sp,
                    lineHeight = (48f * dialScale).sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("odometer_speed_value")
            )
            Text(
                text = stringResource(R.string.odometer_unit_kmh),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = (14.5f * dialScale).sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun DigitalSpeedometerDisplay(
    displayedSpeedKmh: Float,
    rawSpeedKmh: Float,
    isNeonAccent: Boolean,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val scale = minOf(maxWidth / 220.dp, maxHeight / 130.dp).coerceIn(0.65f, 3.2f)
        val progress = (displayedSpeedKmh / DIAL_MAX_KMH).coerceIn(0f, 1f)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = rawSpeedKmh.roundToInt().toString().padStart(2, '0'),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = (64f * scale).sp,
                        lineHeight = (66f * scale).sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("odometer_digital_speed_value")
                )
                Spacer(modifier = Modifier.width((8f * scale).dp))
                Text(
                    text = stringResource(R.string.odometer_unit_kmh),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = (16f * scale).sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = primaryColor,
                    modifier = Modifier.padding(bottom = (10f * scale).dp)
                )
            }

            Spacer(modifier = Modifier.height((8f * scale).dp))

            // Segmented automotive digital speed bar
            Canvas(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .height((10f * scale).dp.coerceIn(7.dp, 18.dp))
                    .clip(RoundedCornerShape(6.dp))
            ) {
                val segments = 18
                val gapPx = 3.dp.toPx()
                val totalGap = gapPx * (segments - 1)
                val segW = ((size.width - totalGap) / segments).coerceAtLeast(2f)
                val activeCount = (progress * segments).roundToInt()

                for (i in 0 until segments) {
                    val left = i * (segW + gapPx)
                    val isActive = i < activeCount
                    val isPeakZone = i >= (segments * 0.72f)
                    val segColor = when {
                        !isActive -> trackColor
                        isPeakZone -> secondaryColor
                        else -> primaryColor
                    }
                    if (isActive && isNeonAccent) {
                        drawRoundRect(
                            color = segColor.copy(alpha = 0.28f),
                            topLeft = Offset(left - 1f, 0f),
                            size = Size(segW + 2f, size.height),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                        )
                    }
                    drawRoundRect(
                        color = segColor,
                        topLeft = Offset(left, 0f),
                        size = Size(segW, size.height),
                        cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
                    )
                }
            }
        }
    }
}
