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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.launcher.CarMapsUiState
import com.example.launcher.GpsActiveSource
import com.example.launcher.MapTileRepository
import com.example.launcher.MapTileStyle
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.CameraMoveStartedReason
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow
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
    availWidthPx: Float,
    availHeightPx: Float,
    minWidthPx: Float,
    minHeightPx: Float,
    onToggleMaximize: (Boolean) -> Unit,
    onBringToFront: () -> Unit,
    onSearchQuery: (String) -> Unit,
    onClearRoute: () -> Unit,
    onToggleLayer: () -> Unit,
    onRefreshLocation: () -> Unit,
    onOpenNavigation: () -> Unit,
    onStartMove: () -> Unit,
    onDragMove: (Float, Float) -> Unit,
    onEndMove: () -> Unit,
    onStartResize: () -> Unit,
    onDragResize: (Float, Float) -> Unit,
    onEndResize: () -> Unit,
    onResetLayout: () -> Unit,
    onRemoveCard: () -> Unit,
    onGestureLockChanged: (Boolean) -> Unit,
    getCachedMapTile: (MapTileStyle, Int, Int, Int) -> ImageBitmap?,
    loadMapTile: suspend (MapTileStyle, Int, Int, Int) -> ImageBitmap?,
    isOccluded: Boolean = false,
    isDropBlocked: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current

    val currentOnStartMove by androidx.compose.runtime.rememberUpdatedState(onStartMove)
    val currentOnDragMove by androidx.compose.runtime.rememberUpdatedState(onDragMove)
    val currentOnEndMove by androidx.compose.runtime.rememberUpdatedState(onEndMove)
    val currentOnStartResize by androidx.compose.runtime.rememberUpdatedState(onStartResize)
    val currentOnDragResize by androidx.compose.runtime.rememberUpdatedState(onDragResize)
    val currentOnEndResize by androidx.compose.runtime.rememberUpdatedState(onEndResize)
    val currentOnResetLayout by androidx.compose.runtime.rememberUpdatedState(onResetLayout)
    val currentOnToggleMaximize by androidx.compose.runtime.rememberUpdatedState(onToggleMaximize)
    val currentOnBringToFront by androidx.compose.runtime.rememberUpdatedState(onBringToFront)

    var searchInput by remember(mapsState.searchQuery) { mutableStateOf(mapsState.searchQuery) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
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
        color = MaterialTheme.colorScheme.surface,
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
                                contentDescription = stringResource(R.string.maps_card_title),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier
                                    .padding((6f * scale).dp)
                                    .size((16f * scale).dp)
                            )
                        }
                        val hasGoogleKey = remember { MapTileRepository.isGoogleMapsApiKeyConfigured() }
                        val hasPlayServices = remember(context) {
                            runCatching {
                                GoogleApiAvailability.getInstance()
                                    .isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS
                            }.getOrDefault(false)
                        }
                        val defaultMapTitle = stringResource(
                            if (hasGoogleKey && hasPlayServices) R.string.google_maps_card_title
                            else R.string.maps_card_title
                        )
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

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val iconSize = (18f * scale).dp
                        val btnSize = (36f * scale).dp.coerceAtLeast(34.dp)
                        val moveDesc = stringResource(R.string.card_move_cd)

                        Box(
                            modifier = Modifier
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
                                val hasFine = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.ACCESS_FINE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                val hasCoarse = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasFine || hasCoarse) {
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
                    }
                }

                // Inline Destination Search Bar
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((38f * scale).dp.coerceAtLeast(34.dp))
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
                            },
                            modifier = Modifier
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

                // Official Google Maps SDK viewport when API key & Play Services are available,
                // with automatic lightweight OSM/OSRM fallback otherwise.
                val hasGoogleKey = remember { MapTileRepository.isGoogleMapsApiKeyConfigured() }
                val hasPlayServices = remember(context) {
                    runCatching {
                        GoogleApiAvailability.getInstance()
                            .isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS
                    }.getOrDefault(false)
                }
                val useGoogleMapsSdk = hasGoogleKey && hasPlayServices

                val tileStyle = when {
                    mapsState.isSatellite -> MapTileStyle.SATELLITE
                    isDarkTheme -> MapTileStyle.STREET_DARK
                    else -> MapTileStyle.STREET_LIGHT
                }

                val viewportModifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(
                        end = if (isMaximized) 0.dp else 18.dp,
                        bottom = if (isMaximized) 0.dp else 12.dp
                    )
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .testTag("maps_viewport_container")

                if (isOccluded) {
                    Box(modifier = viewportModifier)
                } else if (useGoogleMapsSdk) {
                    GoogleMapsSdkViewport(
                        mapsState = mapsState,
                        isDarkTheme = isDarkTheme,
                        isMaximized = isMaximized,
                        onBringToFront = onBringToFront,
                        onClearRoute = onClearRoute,
                        onGestureLockChanged = onGestureLockChanged,
                        modifier = viewportModifier
                    )
                } else {
                    NativeMapViewport(
                        mapsState = mapsState,
                        tileStyle = tileStyle,
                        isMaximized = isMaximized,
                        onBringToFront = onBringToFront,
                        onClearRoute = onClearRoute,
                        getCachedMapTile = getCachedMapTile,
                        loadMapTile = loadMapTile,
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
            } else if (isMaximized) {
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

@Composable
private fun GoogleMapsSdkViewport(
    mapsState: CarMapsUiState,
    isDarkTheme: Boolean,
    isMaximized: Boolean,
    onBringToFront: () -> Unit,
    onClearRoute: () -> Unit,
    onGestureLockChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val initialLat = mapsState.destinationLat ?: mapsState.latitude ?: 19.4326
    val initialLon = mapsState.destinationLng ?: mapsState.longitude ?: -99.1332
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            LatLng(initialLat, initialLon),
            if (mapsState.latitude != null) 14.5f else 12f
        )
    }

    DisposableEffect(Unit) {
        onDispose { onGestureLockChanged(false) }
    }

    LaunchedEffect(cameraPositionState.isMoving, cameraPositionState.cameraMoveStartedReason) {
        val isUserPanning = cameraPositionState.isMoving &&
            cameraPositionState.cameraMoveStartedReason == CameraMoveStartedReason.GESTURE
        if (isUserPanning) {
            onBringToFront()
        }
        onGestureLockChanged(isUserPanning)
    }

    val routeLatLngs = remember(mapsState.routePoints) {
        mapsState.routePoints.map { (lat, lon) -> LatLng(lat, lon) }
    }

    LaunchedEffect(
        mapsState.refreshNonce,
        mapsState.destinationLat,
        mapsState.destinationLng,
        routeLatLngs.size
    ) {
        if (routeLatLngs.size >= 2) {
            val bounds = LatLngBounds.Builder().apply {
                routeLatLngs.forEach { include(it) }
            }.build()
            val padPx = with(density) { 42.dp.roundToPx() }
            try {
                cameraPositionState.animate(CameraUpdateFactory.newLatLngBounds(bounds, padPx))
            } catch (_: IllegalStateException) {
                cameraPositionState.move(CameraUpdateFactory.newLatLngZoom(bounds.center, 12.5f))
            }
        } else {
            val targetLat = mapsState.destinationLat ?: mapsState.latitude
            val targetLon = mapsState.destinationLng ?: mapsState.longitude
            if (targetLat != null && targetLon != null) {
                val targetZoom = if (mapsState.destinationLat != null) 14.5f else 15.5f
                runCatching {
                    cameraPositionState.animate(
                        CameraUpdateFactory.newLatLngZoom(LatLng(targetLat, targetLon), targetZoom)
                    )
                }.onFailure {
                    cameraPositionState.move(
                        CameraUpdateFactory.newLatLngZoom(LatLng(targetLat, targetLon), targetZoom)
                    )
                }
            }
        }
    }

    val mapStyleOptions = remember(isDarkTheme, mapsState.isSatellite) {
        if (isDarkTheme && !mapsState.isSatellite) {
            MapStyleOptions(DARK_AUTOMOTIVE_MAP_STYLE_JSON)
        } else {
            null
        }
    }

    val mapProperties = remember(mapsState.isSatellite, mapStyleOptions) {
        MapProperties(
            mapType = if (mapsState.isSatellite) MapType.SATELLITE else MapType.NORMAL,
            isBuildingEnabled = false,
            isIndoorEnabled = false,
            isTrafficEnabled = false,
            mapStyleOptions = mapStyleOptions
        )
    }

    val mapUiSettings = remember {
        MapUiSettings(
            zoomControlsEnabled = false,
            compassEnabled = false,
            myLocationButtonEnabled = false,
            mapToolbarEnabled = false,
            tiltGesturesEnabled = false
        )
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val outerRouteColor = Color(0xFF0A243D).copy(alpha = 0.85f)
    val innerRouteColor = if (isDarkTheme || mapsState.isSatellite) {
        Color(0xFF38BDF8)
    } else {
        Color(0xFF0284C7)
    }

    Box(modifier = modifier) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = mapProperties,
            uiSettings = mapUiSettings,
            onMapClick = { onBringToFront() }
        ) {
            if (routeLatLngs.size >= 2) {
                Polyline(
                    points = routeLatLngs,
                    color = outerRouteColor,
                    width = 18f,
                    geodesic = false
                )
                Polyline(
                    points = routeLatLngs,
                    color = innerRouteColor,
                    width = 10f,
                    geodesic = false
                )
            }

            val gpsLat = mapsState.latitude
            val gpsLon = mapsState.longitude
            if (gpsLat != null && gpsLon != null) {
                val gpsLatLng = LatLng(gpsLat, gpsLon)
                Circle(
                    center = gpsLatLng,
                    radius = 85.0,
                    fillColor = primaryColor.copy(alpha = 0.22f),
                    strokeColor = primaryColor,
                    strokeWidth = 3f
                )
                Marker(
                    state = rememberUpdatedMarkerState(position = gpsLatLng),
                    title = stringResource(R.string.maps_gps_active),
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
                )
            }

            val destLat = mapsState.destinationLat
            val destLon = mapsState.destinationLng
            if (destLat != null && destLon != null) {
                Marker(
                    state = rememberUpdatedMarkerState(position = LatLng(destLat, destLon)),
                    title = mapsState.destinationLabel,
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE)
                )
            }
        }

        MapViewportHudOverlay(
            mapsState = mapsState,
            isLoading = mapsState.isSearching || mapsState.isLoadingRoute,
            isMaximized = isMaximized,
            onClearRoute = onClearRoute,
            onZoomIn = {
                onBringToFront()
                scope.launch {
                    runCatching { cameraPositionState.animate(CameraUpdateFactory.zoomIn()) }
                }
            },
            onZoomOut = {
                onBringToFront()
                scope.launch {
                    runCatching { cameraPositionState.animate(CameraUpdateFactory.zoomOut()) }
                }
            }
        )
    }
}

private const val DARK_AUTOMOTIVE_MAP_STYLE_JSON = """
[
  {"elementType":"geometry","stylers":[{"color":"#121821"}]},
  {"elementType":"labels.text.fill","stylers":[{"color":"#8fa3ba"}]},
  {"elementType":"labels.text.stroke","stylers":[{"color":"#0b1017"}]},
  {"featureType":"administrative.locality","elementType":"labels.text.fill","stylers":[{"color":"#cbd5e1"}]},
  {"feature":"poi","elementType":"labels.text.fill","stylers":[{"color":"#64748b"}]},
  {"feature":"poi.park","elementType":"geometry","stylers":[{"color":"#132421"}]},
  {"feature":"road","elementType":"geometry","stylers":[{"color":"#243040"}]},
  {"feature":"road","elementType":"geometry.stroke","stylers":[{"color":"#141c27"}]},
  {"feature":"road.highway","elementType":"geometry","stylers":[{"color":"#334155"}]},
  {"feature":"road.highway","elementType":"geometry.stroke","stylers":[{"color":"#0f172a"}]},
  {"feature":"water","elementType":"geometry","stylers":[{"color":"#0b192c"}]},
  {"feature":"water","elementType":"labels.text.fill","stylers":[{"color":"#475569"}]}
]
"""

@Composable
private fun NativeMapViewport(
    mapsState: CarMapsUiState,
    tileStyle: MapTileStyle,
    isMaximized: Boolean,
    onBringToFront: () -> Unit,
    onClearRoute: () -> Unit,
    getCachedMapTile: (MapTileStyle, Int, Int, Int) -> ImageBitmap?,
    loadMapTile: suspend (MapTileStyle, Int, Int, Int) -> ImageBitmap?,
    onGestureLockChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var centerLat by remember {
        mutableDoubleStateOf(mapsState.destinationLat ?: mapsState.latitude ?: 19.4326)
    }
    var centerLon by remember {
        mutableDoubleStateOf(mapsState.destinationLng ?: mapsState.longitude ?: -99.1332)
    }
    var zoom by remember { mutableIntStateOf(if (mapsState.latitude != null) 14 else 12) }
    var tileRevision by remember { mutableIntStateOf(0) }
    var isLoadingTiles by remember { mutableStateOf(false) }
    var hasLoadFailure by remember { mutableStateOf(false) }
    var retryNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(
        mapsState.refreshNonce,
        mapsState.destinationLat,
        mapsState.destinationLng,
        mapsState.routePoints.size
    ) {
        val route = mapsState.routePoints
        if (route.size >= 2) {
            var minLat = Double.POSITIVE_INFINITY
            var maxLat = Double.NEGATIVE_INFINITY
            var minLon = Double.POSITIVE_INFINITY
            var maxLon = Double.NEGATIVE_INFINITY
            for ((lat, lon) in route) {
                if (lat < minLat) minLat = lat
                if (lat > maxLat) maxLat = lat
                if (lon < minLon) minLon = lon
                if (lon > maxLon) maxLon = lon
            }
            centerLat = (minLat + maxLat) / 2.0
            centerLon = (minLon + maxLon) / 2.0
            val spanDeg = maxOf(abs(maxLat - minLat), abs(maxLon - minLon))
            zoom = when {
                spanDeg < 0.012 -> 15
                spanDeg < 0.03 -> 14
                spanDeg < 0.07 -> 13
                spanDeg < 0.16 -> 12
                spanDeg < 0.35 -> 11
                spanDeg < 0.8 -> 10
                spanDeg < 2.0 -> 9
                spanDeg < 5.0 -> 7
                else -> 5
            }
        } else {
            val targetLat = mapsState.destinationLat ?: mapsState.latitude
            val targetLon = mapsState.destinationLng ?: mapsState.longitude
            if (targetLat != null && targetLon != null) {
                centerLat = targetLat
                centerLon = targetLon
                zoom = if (mapsState.destinationLat != null) 14 else 15
            }
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

    BoxWithConstraints(modifier = modifier) {
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val tilePx = with(density) { 256.dp.toPx() }.coerceAtLeast(128f)
        val tileSizeInt = tilePx.roundToInt()

        val n = 2.0.pow(zoom).toInt()
        val (centerTx, centerTy) = MapTileRepository.latLonToTile(centerLat, centerLon, zoom)
        val centerWorldX = centerTx * tilePx
        val centerWorldY = centerTy * tilePx
        val topLeftWorldX = centerWorldX - widthPx / 2f
        val topLeftWorldY = centerWorldY - heightPx / 2f

        val minTx = floor(topLeftWorldX / tilePx).toInt()
        val maxTx = floor((topLeftWorldX + widthPx) / tilePx).toInt()
        val minTy = floor(topLeftWorldY / tilePx).toInt()
        val maxTy = floor((topLeftWorldY + heightPx) / tilePx).toInt()

        LaunchedEffect(tileStyle, zoom, minTx, maxTx, minTy, maxTy, retryNonce) {
            val missing = mutableListOf<Pair<Int, Int>>()
            for (tx in minTx..maxTx) {
                val wrappedX = ((tx % n) + n) % n
                for (ty in minTy..maxTy) {
                    if (ty in 0 until n && getCachedMapTile(tileStyle, zoom, wrappedX, ty) == null) {
                        missing.add(wrappedX to ty)
                    }
                }
            }
            if (missing.isEmpty()) {
                isLoadingTiles = false
                hasLoadFailure = false
                return@LaunchedEffect
            }

            isLoadingTiles = true
            hasLoadFailure = false
            val results = missing.distinct().map { (wx, ty) ->
                async {
                    val bmp = loadMapTile(tileStyle, zoom, wx, ty)
                    if (bmp != null) {
                        tileRevision += 1
                    }
                    bmp != null
                }
            }.awaitAll()

            isLoadingTiles = false
            val anyLoaded = results.any { it }
            val anyCached = (minTx..maxTx).any { tx ->
                val wx = ((tx % n) + n) % n
                (minTy..maxTy).any { ty ->
                    ty in 0 until n && getCachedMapTile(tileStyle, zoom, wx, ty) != null
                }
            }
            hasLoadFailure = !anyLoaded && !anyCached
        }

        // Read tileRevision inside Canvas so newly decoded tiles redraw immediately
        val currentRevision = tileRevision
        val tileColorFilter = remember(tileStyle) {
            if (tileStyle == MapTileStyle.STREET_DARK) {
                // Night-driving OLED palette: preserves water/park/highway hues while inverting bright roads to dark slate
                val s = 0.85f
                val wR = 0.213f
                val wG = 0.715f
                val wB = 0.072f
                ColorFilter.colorMatrix(
                    ColorMatrix(
                        floatArrayOf(
                            s * (1f - 2f * wR), s * (-2f * wG), s * (-2f * wB), 0f, 235f,
                            s * (-2f * wR), s * (1f - 2f * wG), s * (-2f * wB), 0f, 235f,
                            s * (-2f * wR), s * (-2f * wG), s * (1f - 2f * wB), 0f, 235f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            } else {
                null
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            onBringToFront()
                            zoom = (zoom + 1).coerceAtMost(18)
                        }
                    )
                }
                .pointerInput(zoom, tilePx) {
                    detectDragGestures(
                        onDragStart = {
                            onBringToFront()
                            onGestureLockChanged(true)
                        },
                        onDragEnd = { onGestureLockChanged(false) },
                        onDragCancel = { onGestureLockChanged(false) },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val (curTx, curTy) = MapTileRepository.latLonToTile(centerLat, centerLon, zoom)
                            val nextTx = curTx - (dragAmount.x / tilePx)
                            val nextTy = curTy - (dragAmount.y / tilePx)
                            val (nextLat, nextLon) = MapTileRepository.tileToLatLon(nextTx, nextTy, zoom)
                            centerLat = nextLat
                            centerLon = nextLon
                        }
                    )
                }
        ) {
            @Suppress("UNUSED_EXPRESSION")
            currentRevision

            for (tx in minTx..maxTx) {
                val wrappedX = ((tx % n) + n) % n
                val screenX = (tx * tilePx - topLeftWorldX).roundToInt()
                for (ty in minTy..maxTy) {
                    if (ty !in 0 until n) continue
                    val screenY = (ty * tilePx - topLeftWorldY).roundToInt()
                    val tileBmp = getCachedMapTile(tileStyle, zoom, wrappedX, ty)
                    if (tileBmp != null) {
                        drawImage(
                            image = tileBmp,
                            dstOffset = IntOffset(screenX, screenY),
                            dstSize = IntSize(tileSizeInt + 1, tileSizeInt + 1),
                            colorFilter = tileColorFilter
                        )
                    } else {
                        drawRect(
                            color = gridColor,
                            topLeft = Offset(screenX.toFloat(), screenY.toFloat()),
                            size = androidx.compose.ui.geometry.Size(tilePx, tilePx)
                        )
                    }
                }
            }

            // Active driving route polyline
            val routePoints = mapsState.routePoints
            if (routePoints.size >= 2) {
                val routePath = Path()
                for (index in routePoints.indices) {
                    val (rLat, rLon) = routePoints[index]
                    val (rTx, rTy) = MapTileRepository.latLonToTile(rLat, rLon, zoom)
                    val rx = (rTx * tilePx - topLeftWorldX).toFloat()
                    val ry = (rTy * tilePx - topLeftWorldY).toFloat()
                    if (index == 0) {
                        routePath.moveTo(rx, ry)
                    } else {
                        routePath.lineTo(rx, ry)
                    }
                }
                val outerRouteColor = Color(0xFF0A243D).copy(alpha = 0.85f)
                val innerRouteColor = if (tileStyle == MapTileStyle.STREET_LIGHT) {
                    Color(0xFF0284C7)
                } else {
                    Color(0xFF38BDF8)
                }
                drawPath(
                    path = routePath,
                    color = outerRouteColor,
                    style = Stroke(
                        width = 9.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
                drawPath(
                    path = routePath,
                    color = innerRouteColor,
                    style = Stroke(
                        width = 5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            // Vehicle GPS marker
            val gpsLat = mapsState.latitude
            val gpsLon = mapsState.longitude
            if (gpsLat != null && gpsLon != null) {
                val (gTx, gTy) = MapTileRepository.latLonToTile(gpsLat, gpsLon, zoom)
                val gx = (gTx * tilePx - topLeftWorldX).toFloat()
                val gy = (gTy * tilePx - topLeftWorldY).toFloat()
                if (gx in -40f..(size.width + 40f) && gy in -40f..(size.height + 40f)) {
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.24f),
                        radius = 22.dp.toPx(),
                        center = Offset(gx, gy)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 9.dp.toPx(),
                        center = Offset(gx, gy)
                    )
                    drawCircle(
                        color = primaryColor,
                        radius = 6.5.dp.toPx(),
                        center = Offset(gx, gy)
                    )
                }
            }

            // Searched destination pin
            val pinLat = mapsState.destinationLat
            val pinLon = mapsState.destinationLng
            if (pinLat != null && pinLon != null) {
                val (pTx, pTy) = MapTileRepository.latLonToTile(pinLat, pinLon, zoom)
                val px = (pTx * tilePx - topLeftWorldX).toFloat()
                val py = (pTy * tilePx - topLeftWorldY).toFloat()
                if (px in -40f..(size.width + 40f) && py in -40f..(size.height + 40f)) {
                    drawCircle(
                        color = secondaryColor.copy(alpha = 0.28f),
                        radius = 18.dp.toPx(),
                        center = Offset(px, py)
                    )
                    drawCircle(
                        color = surfaceColor,
                        radius = 8.dp.toPx(),
                        center = Offset(px, py)
                    )
                    drawCircle(
                        color = secondaryColor,
                        radius = 5.5.dp.toPx(),
                        center = Offset(px, py)
                    )
                }
            }
        }

        MapViewportHudOverlay(
            mapsState = mapsState,
            isLoading = isLoadingTiles || mapsState.isSearching || mapsState.isLoadingRoute,
            isMaximized = isMaximized,
            onClearRoute = onClearRoute,
            onZoomIn = {
                onBringToFront()
                zoom = (zoom + 1).coerceAtMost(18)
            },
            onZoomOut = {
                onBringToFront()
                zoom = (zoom - 1).coerceAtLeast(3)
            }
        )

        if (hasLoadFailure) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.94f))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Map,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.maps_offline_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                FilledTonalButton(
                    onClick = {
                        hasLoadFailure = false
                        retryNonce += 1
                    },
                    modifier = Modifier.testTag("maps_retry_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.lyrics_retry))
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.MapViewportHudOverlay(
    mapsState: CarMapsUiState,
    isLoading: Boolean,
    isMaximized: Boolean,
    onClearRoute: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit
) {
    if (isLoading) {
        LinearProgressIndicator(
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .align(Alignment.TopCenter)
        )
    }

    val destName = mapsState.destinationLabel
    if (destName != null) {
        val routeSummary = remember(
            mapsState.routeDistanceMeters,
            mapsState.routeDurationSeconds
        ) {
            val d = mapsState.routeDistanceMeters
            val t = mapsState.routeDurationSeconds
            if (d != null && t != null) MapTileRepository.formatRouteSummary(d, t) else null
        }
        val subStatus = when {
            routeSummary != null -> routeSummary
            mapsState.isLoadingRoute -> stringResource(R.string.maps_route_loading)
            mapsState.latitude == null || mapsState.longitude == null ->
                stringResource(R.string.maps_route_hint_no_gps)
            mapsState.routeFailed -> stringResource(R.string.maps_route_unavailable)
            else -> null
        }

        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(
                1.dp,
                if (routeSummary != null) Color(0xFF38BDF8) else MaterialTheme.colorScheme.secondary
            ),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .testTag("maps_route_summary_pill")
        ) {
            Row(
                modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (routeSummary != null) Icons.Rounded.Directions else Icons.Rounded.Place,
                    contentDescription = null,
                    tint = if (routeSummary != null) Color(0xFF38BDF8) else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(15.dp)
                )
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = destName,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subStatus != null) {
                        Text(
                            text = subStatus,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (mapsState.routeFailed) {
                                MaterialTheme.colorScheme.error
                            } else if (routeSummary != null) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                val clearRouteDesc = stringResource(R.string.maps_clear_route_cd)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClearRoute)
                        .semantics { contentDescription = clearRouteDesc }
                        .testTag("maps_clear_route_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = clearRouteDesc,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            onClick = onZoomIn,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            shape = CircleShape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(if (isMaximized) 42.dp else 36.dp)
                .testTag("maps_zoom_in_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.maps_zoom_in_cd),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Surface(
            onClick = onZoomOut,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            shape = CircleShape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(if (isMaximized) 42.dp else 36.dp)
                .testTag("maps_zoom_out_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = stringResource(R.string.maps_zoom_out_cd),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
