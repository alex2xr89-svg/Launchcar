package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.launcher.OdometerBackgroundStyle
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
    backgroundStyle: OdometerBackgroundStyle = OdometerBackgroundStyle.SYSTEM,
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
    onChangeDisplayMode: (OdometerDisplayMode) -> Unit,
    onChangeBackgroundStyle: (OdometerBackgroundStyle) -> Unit = {},
    onResetTrip: () -> Unit,
    onToggleMaximize: (Boolean) -> Unit,
    onOpenOptions: () -> Unit,
    onCloseOptions: () -> Unit,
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

    val customBgColor = odometerBackgroundBaseColor(backgroundStyle)
    val cardSurfaceColor = if (customBgColor == null) {
        effectiveCardSurfaceColor(
            baseColor = MaterialTheme.colorScheme.surface,
            cardOpacity = cardOpacity,
            isMaximized = isMaximized
        )
    } else {
        effectiveCardSurfaceColor(
            baseColor = customBgColor,
            cardOpacity = cardOpacity.coerceAtLeast(0.84f),
            isMaximized = isMaximized
        )
    }

    val isLightCard = when (backgroundStyle) {
        OdometerBackgroundStyle.WHITE -> true
        OdometerBackgroundStyle.SYSTEM -> MaterialTheme.colorScheme.surface.luminance() > 0.5f
        else -> false
    }
    val onCardText = when (backgroundStyle) {
        OdometerBackgroundStyle.SYSTEM -> MaterialTheme.colorScheme.onSurface
        OdometerBackgroundStyle.WHITE -> Color(0xFF0F172A)
        else -> Color(0xFFF8FAFC)
    }
    val onCardSubtext = when (backgroundStyle) {
        OdometerBackgroundStyle.SYSTEM -> MaterialTheme.colorScheme.onSurfaceVariant
        OdometerBackgroundStyle.WHITE -> Color(0xFF475569)
        else -> Color(0xFF94A3B8)
    }
    val trackCardColor = when (backgroundStyle) {
        OdometerBackgroundStyle.SYSTEM -> MaterialTheme.colorScheme.surfaceVariant
        OdometerBackgroundStyle.WHITE -> Color(0xFFE2E8F0)
        else -> Color(0xFF1A222D)
    }
    val cardAccentColor = if (isLightCard && MaterialTheme.colorScheme.primary.luminance() > 0.45f) {
        lerp(MaterialTheme.colorScheme.primary, Color(0xFF0F172A), 0.36f)
    } else {
        MaterialTheme.colorScheme.primary
    }

    Surface(
        color = cardSurfaceColor,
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
            .cardLongPressOptionsAndDrag(
                onLongPressOptions = {
                    currentOnBringToFront()
                    onOpenOptions()
                },
                onStartMove = onStartMove,
                onDragMove = onDragMove,
                onEndMove = onEndMove
            )
            .testTag("gps_odometer_card")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val contentModifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (isMaximized) 22.dp else 8.dp,
                    end = if (isMaximized) 22.dp else 8.dp,
                    top = when {
                        showOptions && isMaximized -> 92.dp
                        showOptions -> 78.dp
                        isMaximized -> 18.dp
                        else -> 8.dp
                    },
                    bottom = if (isMaximized) 16.dp else 8.dp
                )

            when (displayMode) {
                OdometerDisplayMode.TECH_GLOW -> TechGlowSpeedometerDisplay(
                    displayedSpeedKmh = animatedSpeedKmh,
                    rawSpeedKmh = odometerState.speedKmh,
                    accentColor = cardAccentColor,
                    isLightCard = isLightCard,
                    onCardText = onCardText,
                    modifier = contentModifier
                )
                OdometerDisplayMode.ANALOG -> SpeedometerGauge(
                    displayedSpeedKmh = animatedSpeedKmh,
                    rawSpeedKmh = odometerState.speedKmh,
                    isNeonAccent = isNeonAccent,
                    accentColor = cardAccentColor,
                    trackColor = trackCardColor,
                    onCardText = onCardText,
                    onCardSubtext = onCardSubtext,
                    modifier = contentModifier
                )
                OdometerDisplayMode.DIGITAL -> DigitalSpeedometerDisplay(
                    displayedSpeedKmh = animatedSpeedKmh,
                    rawSpeedKmh = odometerState.speedKmh,
                    isNeonAccent = isNeonAccent,
                    accentColor = cardAccentColor,
                    trackColor = trackCardColor,
                    onCardText = onCardText,
                    modifier = contentModifier
                )
                OdometerDisplayMode.HUD_ARC -> HudArcSpeedometerDisplay(
                    displayedSpeedKmh = animatedSpeedKmh,
                    rawSpeedKmh = odometerState.speedKmh,
                    maxSpeedKmh = odometerState.maxSpeedKmh,
                    tripDistanceKm = odometerState.tripDistanceKm,
                    isNeonAccent = isNeonAccent,
                    accentColor = cardAccentColor,
                    trackColor = trackCardColor,
                    onCardText = onCardText,
                    onCardSubtext = onCardSubtext,
                    modifier = contentModifier
                )
                OdometerDisplayMode.MINIMAL_SPLIT -> MinimalSplitSpeedometerDisplay(
                    displayedSpeedKmh = animatedSpeedKmh,
                    rawSpeedKmh = odometerState.speedKmh,
                    tripDistanceKm = odometerState.tripDistanceKm,
                    totalDistanceKm = odometerState.totalDistanceKm,
                    isNeonAccent = isNeonAccent,
                    accentColor = cardAccentColor,
                    trackColor = trackCardColor,
                    onCardText = onCardText,
                    onCardSubtext = onCardSubtext,
                    modifier = contentModifier
                )
                OdometerDisplayMode.RALLY_TWIN -> RallyTwinSpeedometerDisplay(
                    displayedSpeedKmh = animatedSpeedKmh,
                    rawSpeedKmh = odometerState.speedKmh,
                    maxSpeedKmh = odometerState.maxSpeedKmh,
                    tripDistanceKm = odometerState.tripDistanceKm,
                    isNeonAccent = isNeonAccent,
                    accentColor = cardAccentColor,
                    trackColor = trackCardColor,
                    onCardText = onCardText,
                    onCardSubtext = onCardSubtext,
                    modifier = contentModifier
                )
            }

            // Card Options Toolbar — only shown after long-press
            AnimatedVisibility(
                visible = showOptions && !isMoving && !isResizing,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                OdometerDisplayMode.entries.forEach { mode ->
                                    val selected = displayMode == mode
                                    val modeLabel = when (mode) {
                                        OdometerDisplayMode.TECH_GLOW -> stringResource(R.string.odometer_mode_tech_glow)
                                        OdometerDisplayMode.ANALOG -> stringResource(R.string.odometer_mode_analog)
                                        OdometerDisplayMode.DIGITAL -> stringResource(R.string.odometer_mode_digital)
                                        OdometerDisplayMode.HUD_ARC -> stringResource(R.string.odometer_mode_hud_arc)
                                        OdometerDisplayMode.MINIMAL_SPLIT -> stringResource(R.string.odometer_mode_minimal_split)
                                        OdometerDisplayMode.RALLY_TWIN -> stringResource(R.string.odometer_mode_rally_twin)
                                    }
                                    Surface(
                                        onClick = {
                                            currentOnBringToFront()
                                            onChangeDisplayMode(mode)
                                        },
                                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("odometer_mode_${mode.storageKey}")
                                    ) {
                                        Text(
                                            text = modeLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (!odometerState.hasLocationPermission) {
                            Surface(
                                onClick = {
                                    currentOnBringToFront()
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_COARSE_LOCATION,
                                            Manifest.permission.ACCESS_FINE_LOCATION
                                        )
                                    )
                                },
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = CircleShape,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("odometer_enable_gps_chip")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.GpsFixed,
                                        contentDescription = stringResource(R.string.odometer_enable_gps),
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        } else {
                            Surface(
                                onClick = {
                                    currentOnBringToFront()
                                    onResetTrip()
                                },
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("odometer_reset_trip_button")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = stringResource(R.string.odometer_reset_trip_cd),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }

                        CardOptionsDoneChip(
                            onClick = onCloseOptions,
                            modifier = Modifier.testTag("odometer_options_done_button")
                        )

                        val removeDesc = stringResource(R.string.card_remove_cd)
                        Surface(
                            onClick = {
                                onCloseOptions()
                                onRemoveCard()
                            },
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(30.dp)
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
                    }

                    // Odometer card background selector (White, Black, System & automotive colors)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            OdometerBackgroundStyle.entries.forEach { bgStyle ->
                                val selected = backgroundStyle == bgStyle
                                val swatchColor = odometerBackgroundBaseColor(bgStyle) ?: MaterialTheme.colorScheme.surface
                                val bgLabel = odometerBackgroundLabel(bgStyle)
                                Surface(
                                    onClick = {
                                        currentOnBringToFront()
                                        onChangeBackgroundStyle(bgStyle)
                                    },
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                    shape = CircleShape,
                                    border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("odometer_bg_${bgStyle.storageKey}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(11.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                                .then(
                                                    Modifier.padding(0.dp)
                                                )
                                        ) {
                                            Canvas(modifier = Modifier.fillMaxSize()) {
                                                drawCircle(
                                                    color = if (bgStyle == OdometerBackgroundStyle.WHITE) {
                                                        Color(0xFF475569)
                                                    } else {
                                                        Color.White.copy(alpha = 0.6f)
                                                    },
                                                    style = Stroke(width = 1.dp.toPx())
                                                )
                                            }
                                        }
                                        Text(
                                            text = bgLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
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

            // Corner Resize Grip (only visible while long-press options or resize is active)
            if (showOptions || isResizing) {
                val resizeDesc = stringResource(R.string.odometer_resize_cd)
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
}

@Composable
private fun SpeedometerGauge(
    displayedSpeedKmh: Float,
    rawSpeedKmh: Float,
    isNeonAccent: Boolean,
    accentColor: Color,
    trackColor: Color,
    onCardText: Color,
    onCardSubtext: Color,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val primaryColor = accentColor
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tickColor = onCardSubtext
    val labelTextArgb = onCardSubtext.toArgb()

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
                color = onCardText,
                modifier = Modifier.testTag("odometer_speed_value")
            )
            Text(
                text = stringResource(R.string.odometer_unit_kmh),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = (14.5f * dialScale).sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = primaryColor
            )
        }
    }
}

@Composable
private fun DigitalSpeedometerDisplay(
    displayedSpeedKmh: Float,
    rawSpeedKmh: Float,
    isNeonAccent: Boolean,
    accentColor: Color,
    trackColor: Color,
    onCardText: Color,
    modifier: Modifier = Modifier
) {
    val primaryColor = accentColor
    val secondaryColor = MaterialTheme.colorScheme.secondary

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
                    color = onCardText,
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

@Composable
private fun HudArcSpeedometerDisplay(
    displayedSpeedKmh: Float,
    rawSpeedKmh: Float,
    maxSpeedKmh: Float,
    tripDistanceKm: Double,
    isNeonAccent: Boolean,
    accentColor: Color,
    trackColor: Color,
    onCardText: Color,
    onCardSubtext: Color,
    modifier: Modifier = Modifier
) {
    val primaryColor = accentColor
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val onSurfaceVariant = onCardSubtext

    BoxWithConstraints(
        modifier = modifier.testTag("odometer_hud_arc_display"),
        contentAlignment = Alignment.Center
    ) {
        val scale = minOf(maxWidth / 220.dp, maxHeight / 145.dp).coerceIn(0.65f, 2.8f)
        val progress = (displayedSpeedKmh / DIAL_MAX_KMH).coerceIn(0f, 1f)

        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = (minOf(size.width, size.height) * 0.085f).coerceIn(5.dp.toPx(), 18.dp.toPx())
            val arcRadius = (minOf(size.width * 0.44f, size.height * 0.56f) - strokePx * 0.7f).coerceAtLeast(18f)
            val center = Offset(size.width * 0.54f, size.height * 0.60f)
            val topLeft = Offset(center.x - arcRadius, center.y - arcRadius)
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)

            // Sweep semi-arc (-190..10 deg)
            val startAngle = 175f
            val sweepTotal = 190f
            drawArc(
                color = trackColor.copy(alpha = 0.7f),
                startAngle = startAngle,
                sweepAngle = sweepTotal,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            // Outer secondary hairline
            drawArc(
                color = onSurfaceVariant.copy(alpha = 0.25f),
                startAngle = startAngle,
                sweepAngle = sweepTotal,
                useCenter = false,
                topLeft = Offset(topLeft.x - strokePx * 0.85f, topLeft.y - strokePx * 0.85f),
                size = Size(arcSize.width + strokePx * 1.7f, arcSize.height + strokePx * 1.7f),
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
            )

            val activeSweep = sweepTotal * progress
            if (activeSweep > 0.5f) {
                if (isNeonAccent) {
                    drawArc(
                        color = primaryColor.copy(alpha = 0.26f),
                        startAngle = startAngle,
                        sweepAngle = activeSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx * 1.65f, cap = StrokeCap.Round)
                    )
                }
                drawArc(
                    color = primaryColor,
                    startAngle = startAngle,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }

            // Max speed marker dot on arc
            val maxProg = (maxSpeedKmh.coerceIn(0f, DIAL_MAX_KMH) / DIAL_MAX_KMH)
            if (maxProg > 0.02f) {
                val maxDeg = startAngle + sweepTotal * maxProg
                val maxRad = maxDeg * (PI / 180.0)
                drawCircle(
                    color = secondaryColor,
                    radius = (strokePx * 0.42f).coerceIn(3.dp.toPx(), 7.dp.toPx()),
                    center = Offset(
                        center.x + arcRadius * cos(maxRad).toFloat(),
                        center.y + arcRadius * sin(maxRad).toFloat()
                    )
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = rawSpeedKmh.roundToInt().toString(),
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = (50f * scale).sp,
                        lineHeight = (52f * scale).sp,
                        fontWeight = FontWeight.Black,
                        fontFeatureSettings = "tnum"
                    ),
                    color = onCardText
                )
                Text(
                    text = stringResource(R.string.odometer_unit_kmh).uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = (12f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    ),
                    color = primaryColor
                )
            }
            Spacer(modifier = Modifier.weight(0.55f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${stringResource(R.string.odometer_max_label)} ${maxSpeedKmh.roundToInt()}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = (11f * scale).sp.value.coerceIn(10f, 16f).sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = secondaryColor
                )
                Text(
                    text = "${stringResource(R.string.odometer_trip_label)} ${String.format("%.1f", tripDistanceKm)} km",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = (11f * scale).sp.value.coerceIn(10f, 16f).sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum"
                    ),
                    color = onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MinimalSplitSpeedometerDisplay(
    displayedSpeedKmh: Float,
    rawSpeedKmh: Float,
    tripDistanceKm: Double,
    totalDistanceKm: Double,
    isNeonAccent: Boolean,
    accentColor: Color,
    trackColor: Color,
    onCardText: Color,
    onCardSubtext: Color,
    modifier: Modifier = Modifier
) {
    val primaryColor = accentColor
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val onSurfaceVariant = onCardSubtext

    BoxWithConstraints(
        modifier = modifier.testTag("odometer_minimal_split_display"),
        contentAlignment = Alignment.Center
    ) {
        val scale = minOf(maxWidth / 220.dp, maxHeight / 135.dp).coerceIn(0.65f, 3.0f)
        val progress = (displayedSpeedKmh / DIAL_MAX_KMH).coerceIn(0f, 1f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = rawSpeedKmh.roundToInt().toString(),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = (62f * scale).sp,
                        lineHeight = (64f * scale).sp,
                        fontWeight = FontWeight.Black,
                        fontFeatureSettings = "tnum"
                    ),
                    color = onCardText
                )
                Spacer(modifier = Modifier.width((12f * scale).dp))
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height((42f * scale).dp)
                        .clip(CircleShape)
                        .background(primaryColor.copy(alpha = 0.65f))
                )
                Spacer(modifier = Modifier.width((12f * scale).dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.odometer_unit_kmh),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = (15f * scale).sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = primaryColor
                    )
                    Text(
                        text = "${stringResource(R.string.odometer_trip_label)}: ${String.format("%.1f", tripDistanceKm)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = (10.5f * scale).sp.value.coerceIn(10f, 16f).sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = onSurfaceVariant
                    )
                    Text(
                        text = "${stringResource(R.string.odometer_total_label)}: ${String.format("%.0f", totalDistanceKm)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = (10.5f * scale).sp.value.coerceIn(10f, 16f).sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height((10f * scale).dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .height((6f * scale).dp.coerceIn(5.dp, 12.dp))
                    .clip(CircleShape)
            ) {
                drawRoundRect(
                    color = trackColor,
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
                if (progress > 0.01f) {
                    if (isNeonAccent) {
                        drawRoundRect(
                            color = primaryColor.copy(alpha = 0.25f),
                            size = Size(size.width * progress, size.height),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                        )
                    }
                    drawRoundRect(
                        color = if (progress > 0.72f) secondaryColor else primaryColor,
                        size = Size(size.width * progress, size.height),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                    )
                }
            }
        }
    }
}

@Composable
private fun RallyTwinSpeedometerDisplay(
    displayedSpeedKmh: Float,
    rawSpeedKmh: Float,
    maxSpeedKmh: Float,
    tripDistanceKm: Double,
    isNeonAccent: Boolean,
    accentColor: Color,
    trackColor: Color,
    onCardText: Color,
    onCardSubtext: Color,
    modifier: Modifier = Modifier
) {
    val primaryColor = accentColor
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val onSurface = onCardText
    val onSurfaceVariant = onCardSubtext

    BoxWithConstraints(
        modifier = modifier.testTag("odometer_rally_twin_display"),
        contentAlignment = Alignment.Center
    ) {
        val scale = minOf(maxWidth / 230.dp, maxHeight / 140.dp).coerceIn(0.62f, 2.8f)
        val speedProgress = (displayedSpeedKmh / DIAL_MAX_KMH).coerceIn(0f, 1f)
        val maxProgress = (maxSpeedKmh.coerceIn(0f, DIAL_MAX_KMH) / DIAL_MAX_KMH)

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Left: Main Speed Sphere
            Box(
                modifier = Modifier
                    .weight(1.25f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = (minOf(size.width, size.height) * 0.11f).coerceIn(5.dp.toPx(), 16.dp.toPx())
                    val radius = (minOf(size.width, size.height) / 2f - strokePx).coerceAtLeast(16f)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val topLeft = Offset(center.x - radius, center.y - radius)
                    val arcSize = Size(radius * 2f, radius * 2f)

                    drawArc(
                        color = trackColor,
                        startAngle = 140f,
                        sweepAngle = 260f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    if (speedProgress > 0.005f) {
                        if (isNeonAccent) {
                            drawArc(
                                color = primaryColor.copy(alpha = 0.25f),
                                startAngle = 140f,
                                sweepAngle = 260f * speedProgress,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx * 1.5f, cap = StrokeCap.Round)
                            )
                        }
                        drawArc(
                            color = primaryColor,
                            startAngle = 140f,
                            sweepAngle = 260f * speedProgress,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = rawSpeedKmh.roundToInt().toString(),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = (36f * scale).sp,
                            lineHeight = (38f * scale).sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = onSurface
                    )
                    Text(
                        text = stringResource(R.string.odometer_unit_kmh),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = (11f * scale).sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = primaryColor
                    )
                }
            }

            // Right: Secondary Peak + Trip Sub-Dial
            Box(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = (minOf(size.width, size.height) * 0.11f).coerceIn(4.dp.toPx(), 13.dp.toPx())
                    val radius = (minOf(size.width, size.height) / 2f - strokePx).coerceAtLeast(14f)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val topLeft = Offset(center.x - radius, center.y - radius)
                    val arcSize = Size(radius * 2f, radius * 2f)

                    drawArc(
                        color = trackColor,
                        startAngle = 140f,
                        sweepAngle = 260f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    if (maxProgress > 0.005f) {
                        drawArc(
                            color = secondaryColor,
                            startAngle = 140f,
                            sweepAngle = 260f * maxProgress,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${maxSpeedKmh.roundToInt()}",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = (20f * scale).sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = secondaryColor
                    )
                    Text(
                        text = stringResource(R.string.odometer_max_label),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = (9.5f * scale).sp
                        ),
                        color = onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${String.format("%.1f", tripDistanceKm)} km",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = (9.5f * scale).sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = onSurface
                    )
                }
            }
        }
    }
}

fun odometerBackgroundBaseColor(style: OdometerBackgroundStyle): Color? = when (style) {
    OdometerBackgroundStyle.SYSTEM -> null
    OdometerBackgroundStyle.BLACK -> Color(0xFF04070B)
    OdometerBackgroundStyle.WHITE -> Color(0xFFF8FAFC)
    OdometerBackgroundStyle.MIDNIGHT_BLUE -> Color(0xFF07142B)
    OdometerBackgroundStyle.GRAPHITE -> Color(0xFF1A212B)
    OdometerBackgroundStyle.CRIMSON -> Color(0xFF260711)
    OdometerBackgroundStyle.EMERALD -> Color(0xFF052016)
    OdometerBackgroundStyle.PURPLE -> Color(0xFF1B092E)
}

@Composable
fun odometerBackgroundLabel(style: OdometerBackgroundStyle): String = when (style) {
    OdometerBackgroundStyle.SYSTEM -> stringResource(R.string.odometer_bg_system)
    OdometerBackgroundStyle.BLACK -> stringResource(R.string.odometer_bg_black)
    OdometerBackgroundStyle.WHITE -> stringResource(R.string.odometer_bg_white)
    OdometerBackgroundStyle.MIDNIGHT_BLUE -> stringResource(R.string.odometer_bg_midnight_blue)
    OdometerBackgroundStyle.GRAPHITE -> stringResource(R.string.odometer_bg_graphite)
    OdometerBackgroundStyle.CRIMSON -> stringResource(R.string.odometer_bg_crimson)
    OdometerBackgroundStyle.EMERALD -> stringResource(R.string.odometer_bg_emerald)
    OdometerBackgroundStyle.PURPLE -> stringResource(R.string.odometer_bg_purple)
}

@Composable
private fun TechGlowSpeedometerDisplay(
    displayedSpeedKmh: Float,
    rawSpeedKmh: Float,
    accentColor: Color,
    isLightCard: Boolean,
    onCardText: Color,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val redZoneColor = Color(0xFFFF2555)
    val dialMax = 180f
    val dialStartAngle = 135f
    val dialSweepAngle = 270f
    val numTextArgb = onCardText.toArgb()

    BoxWithConstraints(
        modifier = modifier.testTag("odometer_tech_glow_display"),
        contentAlignment = Alignment.Center
    ) {
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val radiusBound = (minOf(widthPx * 0.45f, heightPx * 0.48f)).coerceAtLeast(24f)
        val scale = (with(density) { radiusBound.toDp() } / 92.dp).coerceIn(0.6f, 3.0f)
        val clampedSpeed = displayedSpeedKmh.coerceIn(0f, dialMax)
        val progress = (clampedSpeed / dialMax).coerceIn(0f, 1f)
        val showNumbers = with(density) { radiusBound.toDp() } >= 64.dp

        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val wingOuterR = radiusBound
            val bezelOuterR = radiusBound * 0.88f
            val bezelMainR = radiusBound * 0.82f
            val innerRingR = radiusBound * 0.72f
            val tickOuterR = radiusBound * 0.69f
            val numberR = radiusBound * 0.51f
            val hubHaloR = radiusBound * 0.25f

            // 1. Ambient outer radial bloom in system accent color
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = if (isLightCard) 0.14f else 0.24f),
                        accentColor.copy(alpha = if (isLightCard) 0.05f else 0.08f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radiusBound * 1.15f
                ),
                radius = radiusBound * 1.15f,
                center = center
            )

            // 2. Inner dial dark/light radial face + redline crimson glow on bottom-right
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isLightCard) {
                        listOf(
                            accentColor.copy(alpha = 0.08f),
                            Color(0xFFF1F5F9),
                            Color(0xFFE2E8F0)
                        )
                    } else {
                        listOf(
                            accentColor.copy(alpha = 0.22f),
                            Color(0xFF0A1220),
                            Color(0xFF04080F)
                        )
                    },
                    center = center,
                    radius = bezelMainR
                ),
                radius = bezelMainR,
                center = center
            )

            // Subtle redline zone glow around 150..180 km/h
            val redCenterAngleRad = 378f * (PI / 180.0)
            val redGlowCenter = Offset(
                center.x + (innerRingR * 0.78f) * cos(redCenterAngleRad).toFloat(),
                center.y + (innerRingR * 0.78f) * sin(redCenterAngleRad).toFloat()
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        redZoneColor.copy(alpha = if (isLightCard) 0.16f else 0.28f),
                        Color.Transparent
                    ),
                    center = redGlowCenter,
                    radius = radiusBound * 0.42f
                ),
                radius = radiusBound * 0.42f,
                center = redGlowCenter
            )

            // 3. Outer left & right segmented telemetry wings
            val wingSpan = 66f
            val wingSegments = 10
            val wingStroke = (radiusBound * 0.055f).coerceIn(2.dp.toPx(), 7.dp.toPx())
            val wingR = (wingOuterR + bezelOuterR) * 0.52f
            for (side in listOf(180f, 0f)) {
                val startSide = side - wingSpan / 2f
                val stepDeg = wingSpan / wingSegments
                for (i in 0 until wingSegments) {
                    val normDist = kotlin.math.abs((i + 0.5f) / wingSegments - 0.5f) * 2f
                    val alpha = (0.72f - normDist * 0.48f).coerceIn(0.18f, 0.75f)
                    drawArc(
                        color = accentColor.copy(alpha = alpha),
                        startAngle = startSide + i * stepDeg + 0.8f,
                        sweepAngle = (stepDeg - 2.2f).coerceAtLeast(1.5f),
                        useCenter = false,
                        topLeft = Offset(center.x - wingR, center.y - wingR),
                        size = Size(wingR * 2f, wingR * 2f),
                        style = Stroke(width = wingStroke)
                    )
                }
            }

            // 4. Armored chamfered outer bezel ring + 4 glowing accent arcs
            drawCircle(
                color = accentColor.copy(alpha = 0.22f),
                radius = bezelOuterR,
                center = center,
                style = Stroke(width = (radiusBound * 0.055f).coerceIn(2.dp.toPx(), 8.dp.toPx()))
            )
            drawCircle(
                color = accentColor.copy(alpha = 0.55f),
                radius = bezelMainR,
                center = center,
                style = Stroke(width = 1.6.dp.toPx())
            )

            val arcBoxTopLeft = Offset(center.x - bezelMainR, center.y - bezelMainR)
            val arcBoxSize = Size(bezelMainR * 2f, bezelMainR * 2f)
            val mainBezelStroke = (radiusBound * 0.052f).coerceIn(2.5.dp.toPx(), 8.dp.toPx())
            val glowBezelStroke = mainBezelStroke * 2.2f
            val bezelSegments = listOf(
                238f to 64f, // Top
                58f to 64f,  // Bottom
                156f to 48f, // Left
                -24f to 48f  // Right
            )
            bezelSegments.forEach { (startA, sweepA) ->
                drawArc(
                    color = accentColor.copy(alpha = if (isLightCard) 0.18f else 0.30f),
                    startAngle = startA,
                    sweepAngle = sweepA,
                    useCenter = false,
                    topLeft = arcBoxTopLeft,
                    size = arcBoxSize,
                    style = Stroke(width = glowBezelStroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = accentColor,
                    startAngle = startA,
                    sweepAngle = sweepA,
                    useCenter = false,
                    topLeft = arcBoxTopLeft,
                    size = arcBoxSize,
                    style = Stroke(width = mainBezelStroke, cap = StrokeCap.Round)
                )
            }

            // Inner glowing circular border around ticks
            drawCircle(
                color = accentColor.copy(alpha = 0.52f),
                radius = innerRingR,
                center = center,
                style = Stroke(width = 1.3.dp.toPx())
            )

            // 5. Dotted center hub ring (36 tiny dots)
            val dotCount = 36
            val dotR = (radiusBound * 0.011f).coerceIn(0.9.dp.toPx(), 2.2.dp.toPx())
            for (d in 0 until dotCount) {
                val aRad = (d * (360.0 / dotCount)) * (PI / 180.0)
                drawCircle(
                    color = accentColor.copy(alpha = 0.45f),
                    radius = dotR,
                    center = Offset(
                        center.x + hubHaloR * cos(aRad).toFloat(),
                        center.y + hubHaloR * sin(aRad).toFloat()
                    )
                )
            }

            // 6. Fine 2-km/h ticks, 10-km/h medium ticks, 20-km/h major ticks + redline zone
            val numPaint = if (showNumbers) {
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = numTextArgb
                    textSize = (radiusBound * 0.118f).coerceIn(8.sp.toPx(), 22.sp.toPx())
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC)
                }
            } else {
                null
            }

            val totalSteps = 90 // 0..180 every 2 km/h
            for (step in 0..totalSteps) {
                val kmh = step * 2
                val isMajor = kmh % 20 == 0
                val isMedium = kmh % 10 == 0 && !isMajor
                val angleDeg = dialStartAngle + (kmh / dialMax) * dialSweepAngle
                val angleRad = angleDeg * (PI / 180.0)
                val cosA = cos(angleRad).toFloat()
                val sinA = sin(angleRad).toFloat()

                val isRedZone = kmh >= 152
                val tickColor = when {
                    isRedZone -> redZoneColor
                    isMajor || isMedium -> onCardText.copy(alpha = 0.95f)
                    else -> onCardText.copy(alpha = 0.62f)
                }
                val tickLen = when {
                    isMajor -> radiusBound * 0.088f
                    isMedium -> radiusBound * 0.062f
                    else -> radiusBound * 0.036f
                }
                val tickWidth = when {
                    isMajor -> (radiusBound * 0.019f).coerceIn(1.3.dp.toPx(), 3.6.dp.toPx())
                    isMedium -> (radiusBound * 0.014f).coerceIn(1.0.dp.toPx(), 2.6.dp.toPx())
                    else -> (radiusBound * 0.008f).coerceIn(0.8.dp.toPx(), 1.6.dp.toPx())
                }
                val startR = tickOuterR - tickLen
                drawLine(
                    color = tickColor,
                    start = Offset(center.x + startR * cosA, center.y + startR * sinA),
                    end = Offset(center.x + tickOuterR * cosA, center.y + tickOuterR * sinA),
                    strokeWidth = tickWidth,
                    cap = StrokeCap.Round
                )

                if (numPaint != null && isMajor) {
                    drawContext.canvas.nativeCanvas.drawText(
                        kmh.toString(),
                        center.x + numberR * cosA,
                        center.y + numberR * sinA + numPaint.textSize * 0.36f,
                        numPaint
                    )
                }
            }

            // 7. Glowing needle + radial hub cap
            val needleAngleDeg = dialStartAngle + progress * dialSweepAngle
            val needleRad = needleAngleDeg * (PI / 180.0)
            val nCos = cos(needleRad).toFloat()
            val nSin = sin(needleRad).toFloat()
            val needleTipR = tickOuterR * 0.92f
            val tip = Offset(center.x + needleTipR * nCos, center.y + needleTipR * nSin)

            // Outer needle bloom
            drawLine(
                color = accentColor.copy(alpha = if (isLightCard) 0.25f else 0.38f),
                start = center,
                end = tip,
                strokeWidth = (radiusBound * 0.085f).coerceIn(5.dp.toPx(), 14.dp.toPx()),
                cap = StrokeCap.Round
            )
            // Main glowing needle shaft
            drawLine(
                color = accentColor,
                start = center,
                end = tip,
                strokeWidth = (radiusBound * 0.036f).coerceIn(2.5.dp.toPx(), 7.dp.toPx()),
                cap = StrokeCap.Round
            )
            // White-hot needle core
            drawLine(
                color = if (isLightCard) Color.White.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.90f),
                start = center,
                end = Offset(center.x + needleTipR * 0.92f * nCos, center.y + needleTipR * 0.92f * nSin),
                strokeWidth = (radiusBound * 0.015f).coerceIn(1.dp.toPx(), 3.dp.toPx()),
                cap = StrokeCap.Round
            )

            // Glowing circular center hub
            val hubOuterGlowR = radiusBound * 0.145f
            val hubCoreR = radiusBound * 0.072f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.75f),
                        accentColor.copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = hubOuterGlowR
                ),
                radius = hubOuterGlowR,
                center = center
            )
            drawCircle(
                color = accentColor,
                radius = hubCoreR,
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = if (isLightCard) 0.65f else 0.85f),
                radius = hubCoreR * 0.52f,
                center = center
            )
        }

        // 8. Bottom-center speed readout inside lower dial gap
        val bottomOffsetPx = (radiusBound * 0.50f).roundToInt()
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.offset { IntOffset(0, bottomOffsetPx) }
        ) {
            Text(
                text = rawSpeedKmh.roundToInt().toString(),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = (26f * scale).sp,
                    lineHeight = (27f * scale).sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic,
                    fontFeatureSettings = "tnum"
                ),
                color = onCardText,
                modifier = Modifier.testTag("odometer_tech_glow_speed_value")
            )
            Text(
                text = stringResource(R.string.odometer_unit_kmh),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = (10.5f * scale).sp,
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic
                ),
                color = accentColor
            )
        }
    }
}

