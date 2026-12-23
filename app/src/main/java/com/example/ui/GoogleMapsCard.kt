package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TripOrigin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import com.example.R
import com.example.launcher.CarMapsUiState
import com.example.launcher.GpsActiveSource
import com.example.launcher.MapSearchResult
import com.example.launcher.MapTileRepository
import com.example.ui.theme.effectiveCardSurfaceColor
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun GoogleMapsCard(
    mapsState: CarMapsUiState,
    layout: NormalizedCardLayout,
    isMoving: Boolean,
    isResizing: Boolean,
    isNeonAccent: Boolean,
    isDarkTheme: Boolean,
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
    onSearchQuery: (String) -> Unit,
    onClearRoute: () -> Unit,
    onToggleLayer: () -> Unit,
    onRefreshLocation: () -> Unit,
    onOpenNavigation: () -> Unit,
    onFollowGpsToggle: (Boolean) -> Unit = {},
    isLinkConnected: Boolean = false,
    onSelectRouteOption: (Int) -> Unit = {},
    onSelectSearchSuggestion: (MapSearchResult) -> Unit = {},
    onSetTripOrigin: (String) -> Unit = {},
    onClearTripOrigin: () -> Unit = {},
    onSendRouteToCar: () -> Unit = {},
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
    isOccluded: Boolean = false,
    isDropBlocked: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current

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

    var searchInput by remember(mapsState.searchQuery) { mutableStateOf(mapsState.searchQuery) }
    var originInput by remember(mapsState.tripOriginLabel) { mutableStateOf(mapsState.tripOriginLabel.orEmpty()) }
    var isOriginExpanded by remember { mutableStateOf(false) }
    var isSearchBarExpanded by remember { mutableStateOf(false) }
    var showRouteSentFeedback by remember { mutableStateOf(false) }

    LaunchedEffect(mapsState.routeSentNonce) {
        if (mapsState.routeSentNonce > 0) {
            showRouteSentFeedback = true
            delay(2000L)
            showRouteSentFeedback = false
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            onFollowGpsToggle(true)
            onRefreshLocation()
        }
    }

    val targetWidthFrac = if (isMaximized) 1f else layout.widthFraction
    val targetHeightFrac = if (isMaximized) 1f else layout.heightFraction
    val targetPosXFrac = if (isMaximized) 0f else layout.posXFraction
    val targetPosYFrac = if (isMaximized) 0f else layout.posYFraction

    val animSpec = spring<Float>(stiffness = Spring.StiffnessMediumLow)
    val animWidthFrac by animateFloatAsState(targetValue = targetWidthFrac, animationSpec = animSpec, label = "mapW")
    val animHeightFrac by animateFloatAsState(targetValue = targetHeightFrac, animationSpec = animSpec, label = "mapH")
    val animPosXFrac by animateFloatAsState(targetValue = targetPosXFrac, animationSpec = animSpec, label = "mapX")
    val animPosYFrac by animateFloatAsState(targetValue = targetPosYFrac, animationSpec = animSpec, label = "mapY")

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
            .testTag("google_maps_card")
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val scale = minOf(maxWidth / 480.dp, maxHeight / 270.dp).coerceIn(0.62f, 1.35f)
            val padH = (16f * scale).dp
            val padV = (12f * scale).dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = padH, vertical = padV),
                verticalArrangement = Arrangement.spacedBy((8f * scale).dp)
            ) {
                // Header bar: double-tap to maximize, single tap to restore when maximized
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = {
                                    onBringToFront()
                                    if (isMaximized) {
                                        onToggleMaximize(false)
                                    }
                                },
                                onDoubleTap = {
                                    onBringToFront()
                                    onToggleMaximize(!isMaximized)
                                }
                            )
                        }
                        .testTag("maps_header_bar"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((8f * scale).dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Map,
                                contentDescription = stringResource(R.string.google_maps_card_title),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier
                                    .padding((6f * scale).dp)
                                    .size((16f * scale).dp)
                            )
                        }
                        val defaultMapTitle = stringResource(R.string.google_maps_card_title)
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = mapsState.destinationLabel ?: defaultMapTitle,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = (15f * scale).sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    mapsState.isSearching -> stringResource(R.string.maps_searching)
                                    mapsState.searchNotFound -> stringResource(R.string.maps_not_found)
                                    mapsState.gpsSource == GpsActiveSource.PHONE_BT_WIFI ->
                                        stringResource(R.string.maps_gps_phone_both)
                                    mapsState.gpsSource == GpsActiveSource.PHONE_WIFI ->
                                        stringResource(R.string.maps_gps_phone_wifi)
                                    mapsState.gpsSource == GpsActiveSource.PHONE_BLUETOOTH ->
                                        stringResource(R.string.maps_gps_phone_bt)
                                    mapsState.hasLocationPermission && mapsState.latitude != null ->
                                        stringResource(R.string.maps_gps_active)
                                    else -> stringResource(R.string.maps_gps_default)
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = (10.5f * scale).sp
                                ),
                                color = when {
                                    mapsState.searchNotFound -> MaterialTheme.colorScheme.error
                                    mapsState.gpsSource == GpsActiveSource.PHONE_BT_WIFI ||
                                        mapsState.gpsSource == GpsActiveSource.PHONE_WIFI ||
                                        mapsState.gpsSource == GpsActiveSource.PHONE_BLUETOOTH ->
                                        MaterialTheme.colorScheme.secondary
                                    mapsState.hasLocationPermission && mapsState.latitude != null ->
                                        MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!showOptions) {
                        IconButton(
                            onClick = {
                                onBringToFront()
                                isSearchBarExpanded = !isSearchBarExpanded
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size((36f * scale).dp.coerceAtLeast(34.dp))
                                .testTag("maps_hud_search_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isSearchBarExpanded) Icons.Rounded.Close else Icons.Rounded.Directions,
                                contentDescription = stringResource(R.string.maps_search_cd),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size((19f * scale).dp)
                            )
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            val iconSize = (18f * scale).dp
                            val btnSize = (36f * scale).dp.coerceAtLeast(34.dp)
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
                                    .testTag("maps_move_handle"),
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

                            IconButton(
                                onClick = {
                                    onBringToFront()
                                    val hasFine = androidx.core.content.ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    ) == PackageManager.PERMISSION_GRANTED
                                    val hasCoarse = androidx.core.content.ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasFine || hasCoarse) {
                                        onFollowGpsToggle(true)
                                        onRefreshLocation()
                                    } else {
                                        permissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                                Manifest.permission.ACCESS_FINE_LOCATION
                                            )
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .size(btnSize)
                                    .testTag("maps_my_location_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = stringResource(R.string.maps_my_location_cd),
                                    tint = if (mapsState.hasLocationPermission) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(iconSize)
                                )
                            }

                            IconButton(
                                onClick = {
                                    onBringToFront()
                                    onToggleLayer()
                                },
                                modifier = Modifier
                                    .size(btnSize)
                                    .testTag("maps_layer_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Layers,
                                    contentDescription = stringResource(R.string.maps_layer_toggle_cd),
                                    tint = if (mapsState.isSatellite) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(iconSize)
                                )
                            }

                            IconButton(
                                onClick = {
                                    onBringToFront()
                                    onOpenNavigation()
                                },
                                modifier = Modifier
                                    .size(btnSize)
                                    .testTag("maps_navigate_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Directions,
                                    contentDescription = stringResource(R.string.maps_navigate_cd),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(iconSize)
                                )
                            }

                            IconButton(
                                onClick = {
                                    onBringToFront()
                                    onToggleMaximize(!isMaximized)
                                },
                                modifier = Modifier
                                    .size(btnSize)
                                    .testTag("maps_maximize_button")
                            ) {
                                Icon(
                                    imageVector = if (isMaximized) {
                                        Icons.Rounded.CloseFullscreen
                                    } else {
                                        Icons.Rounded.OpenInFull
                                    },
                                    contentDescription = stringResource(
                                        if (isMaximized) R.string.player_restore_size else R.string.maps_maximize_cd
                                    ),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(iconSize)
                                )
                            }

                            IconButton(
                                onClick = onRemoveCard,
                                modifier = Modifier
                                    .size(btnSize)
                                    .testTag("maps_remove_button")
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
                                modifier = Modifier.testTag("maps_options_done_button")
                            )
                        }
                    }
                }

                // Inline Destination Search Bar appears in options or when toggled via 1-tap Route button
                if (showOptions || isSearchBarExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((38f * scale).dp.coerceAtLeast(36.dp))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size((17f * scale).dp)
                                )
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (searchInput.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.maps_search_placeholder),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = (12.5f * scale).sp
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = searchInput,
                                        onValueChange = { searchInput = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = (13f * scale).sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(
                                            onSearch = {
                                                focusManager.clearFocus()
                                                onSearchQuery(searchInput)
                                                isSearchBarExpanded = false
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("maps_search_input")
                                    )
                                }
                                if (searchInput.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            searchInput = ""
                                            focusManager.clearFocus()
                                            onSearchQuery("")
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(28.dp)
                                            .testTag("maps_search_clear_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.clear_search_cd),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        focusManager.clearFocus()
                                        onSearchQuery(searchInput)
                                        isSearchBarExpanded = false
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(28.dp)
                                        .testTag("maps_search_submit_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Directions,
                                        contentDescription = stringResource(R.string.maps_search_cd),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }

                        // Optional Origin input for planning trips between any two places
                        if (isOriginExpanded) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((36f * scale).dp.coerceAtLeast(34.dp))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.TripOrigin,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size((16f * scale).dp)
                                    )
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (originInput.isEmpty()) {
                                            Text(
                                                text = stringResource(R.string.maps_origin_placeholder),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        BasicTextField(
                                            value = originInput,
                                            onValueChange = { originInput = it },
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                            keyboardActions = KeyboardActions(
                                                onSearch = {
                                                    focusManager.clearFocus()
                                                    onSetTripOrigin(originInput)
                                                    isOriginExpanded = false
                                                }
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("maps_origin_input")
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            originInput = ""
                                            onClearTripOrigin()
                                            isOriginExpanded = false
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(28.dp)
                                            .testTag("maps_origin_clear_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.maps_origin_clear_cd),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            focusManager.clearFocus()
                                            onSetTripOrigin(originInput)
                                            isOriginExpanded = false
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(28.dp)
                                            .testTag("maps_origin_submit_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = stringResource(R.string.maps_search_cd),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Selectable place suggestions when Nominatim returns multiple matches
                        if (mapsState.searchSuggestions.isNotEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.96f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("maps_search_suggestions_list")
                            ) {
                                Column {
                                    mapsState.searchSuggestions.take(4).forEachIndexed { idx, place ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .clickable {
                                                    searchInput = place.displayName
                                                    focusManager.clearFocus()
                                                    onSelectSearchSuggestion(place)
                                                    isSearchBarExpanded = false
                                                }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                                .testTag("maps_suggestion_item_$idx"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Place,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = place.displayName,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = FontWeight.SemiBold
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (place.subtitle.isNotBlank()) {
                                                    Text(
                                                        text = place.subtitle,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Origin chip + Quick 1-tap nearby route presets for drivers
                        val quickPresets = listOf("Gasolinera", "Hospital", "Taller", "Estacionamiento")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = { isOriginExpanded = !isOriginExpanded },
                                color = if (mapsState.tripOriginLabel != null) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
                                },
                                shape = CircleShape,
                                border = BorderStroke(
                                    1.dp,
                                    if (mapsState.tripOriginLabel != null) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("maps_origin_toggle_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.TripOrigin,
                                        contentDescription = null,
                                        tint = if (mapsState.tripOriginLabel != null) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = mapsState.tripOriginLabel ?: stringResource(R.string.maps_origin_gps_chip),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }

                            quickPresets.forEach { preset ->
                                Surface(
                                    onClick = {
                                        searchInput = preset
                                        focusManager.clearFocus()
                                        onSearchQuery(preset)
                                        isSearchBarExpanded = false
                                    },
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        text = preset,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Route options strip to compare fastest/shortest/alternative routes & send to car stereo
                if (mapsState.routeOptions.isNotEmpty() || (isLinkConnected && mapsState.destinationLat != null)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("maps_route_options_strip"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        mapsState.routeOptions.forEach { option ->
                            val isSelected = option.index == mapsState.selectedRouteIndex
                            val chipSummary = MapTileRepository.formatRouteSummary(
                                option.distanceMeters,
                                option.durationSeconds
                            )
                            Surface(
                                onClick = {
                                    onBringToFront()
                                    onSelectRouteOption(option.index)
                                },
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.88f)
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("maps_route_option_${option.index}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (option.isFastest) Icons.Rounded.Bolt else Icons.Rounded.Route,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Column {
                                        Text(
                                            text = option.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = chipSummary,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = if (isSelected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        if (isLinkConnected && mapsState.destinationLat != null) {
                            Surface(
                                onClick = {
                                    onBringToFront()
                                    onSendRouteToCar()
                                },
                                color = if (showRouteSentFeedback) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (showRouteSentFeedback) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.secondary
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("maps_send_route_to_car_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (showRouteSentFeedback) Icons.Rounded.Check
                                        else Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = stringResource(R.string.maps_route_send_to_car),
                                        tint = if (showRouteSentFeedback) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = stringResource(
                                            if (showRouteSentFeedback) R.string.maps_route_sent_to_car
                                            else R.string.maps_route_send_to_car
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (showRouteSentFeedback) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                val viewportModifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(
                        end = if (!isMaximized && (showOptions || isResizing)) 18.dp else 0.dp,
                        bottom = if (!isMaximized && (showOptions || isResizing)) 12.dp else 0.dp
                    )
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .testTag("maps_viewport_container")

                if (isOccluded) {
                    Box(modifier = viewportModifier)
                } else {
                    OpenStreetMapViewport(
                        mapsState = mapsState,
                        isDarkTheme = isDarkTheme,
                        isMaximized = isMaximized,
                        showOptions = showOptions,
                        onBringToFront = onBringToFront,
                        onLongPressOptions = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            currentOnBringToFront()
                            currentOnOpenOptions()
                        },
                        onClearRoute = onClearRoute,
                        onOpenNavigation = onOpenNavigation,
                        onFollowGpsToggle = onFollowGpsToggle,
                        onRefreshLocation = onRefreshLocation,
                        onGestureLockChanged = onGestureLockChanged,
                        modifier = viewportModifier
                    )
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
                        .testTag("maps_restore_size_chip")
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
                val resizeDesc = stringResource(R.string.maps_resize_cd)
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
                        .testTag("maps_resize_handle"),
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
