package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.launcher.CarMapsUiState
import com.example.launcher.MapTileRepository
import com.example.launcher.OsmMapMath
import com.example.launcher.OsmTileLoader
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

private val DARK_OSM_COLOR_FILTER = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            -0.78f, 0f, 0f, 0f, 205f,
            0f, -0.76f, 0f, 0f, 212f,
            0f, 0f, -0.68f, 0f, 224f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

@Composable
fun OpenStreetMapViewport(
    mapsState: CarMapsUiState,
    isDarkTheme: Boolean,
    isMaximized: Boolean,
    showOptions: Boolean,
    onBringToFront: () -> Unit,
    onLongPressOptions: () -> Unit,
    onClearRoute: () -> Unit,
    onOpenNavigation: () -> Unit,
    onFollowGpsToggle: (Boolean) -> Unit,
    onRefreshLocation: () -> Unit,
    onGestureLockChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val tileLoader = remember(context) { OsmTileLoader(context.applicationContext) }

    val initialLat = mapsState.destinationLat ?: mapsState.latitude ?: 19.4326
    val initialLon = mapsState.destinationLng ?: mapsState.longitude ?: -99.1332

    var centerLat by remember { mutableDoubleStateOf(initialLat) }
    var centerLon by remember { mutableDoubleStateOf(initialLon) }
    var zoom by remember {
        mutableFloatStateOf(if (mapsState.latitude != null) 15.2f else 12.2f)
    }
    var tileRevision by remember { mutableIntStateOf(0) }
    var isGesturing by remember { mutableStateOf(false) }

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

    DisposableEffect(Unit) {
        onDispose { onGestureLockChanged(false) }
    }

    // Track user GPS position continuously while follow mode is active
    LaunchedEffect(
        mapsState.latitude,
        mapsState.longitude,
        mapsState.isFollowingGps,
        mapsState.routePoints.size,
        mapsState.refreshNonce
    ) {
        val gpsLat = mapsState.latitude
        val gpsLon = mapsState.longitude
        if (!isGesturing && mapsState.isFollowingGps && gpsLat != null && gpsLon != null && mapsState.routePoints.isEmpty()) {
            centerLat = gpsLat
            centerLon = gpsLon
            if (zoom < 14f) zoom = 15.2f
        } else if (!isGesturing && mapsState.destinationLat != null && mapsState.destinationLng != null && mapsState.routePoints.isEmpty()) {
            centerLat = mapsState.destinationLat
            centerLon = mapsState.destinationLng
            if (zoom < 13.5f) zoom = 15f
        }
    }

    BoxWithConstraints(modifier = modifier.testTag("osm_map_viewport")) {
        val viewWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val viewHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        // Automatically frame calculated routes (including alternatives) cleanly inside the viewport
        LaunchedEffect(
            mapsState.routePoints,
            mapsState.routeOptions.size,
            mapsState.selectedRouteIndex,
            mapsState.refreshNonce,
            viewWidthPx,
            viewHeightPx
        ) {
            val allPoints = if (mapsState.routeOptions.size > 1) {
                mapsState.routeOptions.flatMap { it.points }
            } else {
                mapsState.routePoints
            }
            if (allPoints.size >= 2) {
                val padPx = with(density) { 42.dp.toPx() }
                val (fitCenter, fitZoom) = OsmMapMath.computeFitCamera(
                    points = allPoints,
                    viewWidthPx = viewWidthPx,
                    viewHeightPx = viewHeightPx,
                    paddingPx = padPx
                )
                centerLat = fitCenter.first
                centerLon = fitCenter.second
                zoom = fitZoom
            }
        }

        // Compute visible tiles for current camera
        val tileZoom = zoom.roundToInt().coerceIn(3, 18)
        val scaleFactor = Math.pow(2.0, (zoom - tileZoom).toDouble()).toFloat()
        val renderedTileSize = (OsmMapMath.TILE_SIZE * scaleFactor).toFloat()
        val (centerWorldX, centerWorldY) = OsmMapMath.latLonToWorldPx(centerLat, centerLon, tileZoom.toFloat())
        val topLeftWorldX = centerWorldX - (viewWidthPx / 2.0) / scaleFactor
        val topLeftWorldY = centerWorldY - (viewHeightPx / 2.0) / scaleFactor

        val minTileX = floor(topLeftWorldX / OsmMapMath.TILE_SIZE).toInt()
        val maxTileX = ceil((topLeftWorldX + viewWidthPx / scaleFactor) / OsmMapMath.TILE_SIZE).toInt()
        val minTileY = floor(topLeftWorldY / OsmMapMath.TILE_SIZE).toInt()
        val maxTileY = ceil((topLeftWorldY + viewHeightPx / scaleFactor) / OsmMapMath.TILE_SIZE).toInt()
        val maxIndex = (1 shl tileZoom) - 1

        // Prefetch missing visible tiles cleanly in background
        LaunchedEffect(tileZoom, minTileX, maxTileX, minTileY, maxTileY, mapsState.isSatellite) {
            for (ty in minTileY.coerceAtLeast(0)..maxTileY.coerceAtMost(maxIndex)) {
                for (tx in minTileX..maxTileX) {
                    val wrappedX = ((tx % (maxIndex + 1)) + (maxIndex + 1)) % (maxIndex + 1)
                    if (tileLoader.getCachedMemory(tileZoom, wrappedX, ty, mapsState.isSatellite) == null) {
                        launch {
                            val loaded = tileLoader.loadTile(tileZoom, wrappedX, ty, mapsState.isSatellite)
                            if (loaded != null) {
                                tileRevision += 1
                            }
                        }
                    }
                }
            }
        }

        val mapBgColor = when {
            mapsState.isSatellite -> Color(0xFF0E1722)
            isDarkTheme -> Color(0xFF141B24)
            else -> Color(0xFFEAE8E1)
        }
        val gridLineColor = if (isDarkTheme || mapsState.isSatellite) {
            Color.White.copy(alpha = 0.06f)
        } else {
            Color.Black.copy(alpha = 0.06f)
        }
        val primaryColor = MaterialTheme.colorScheme.primary
        val secondaryColor = MaterialTheme.colorScheme.secondary
        val outerRouteColor = Color(0xFF0A243D).copy(alpha = 0.88f)
        val innerRouteColor = if (isDarkTheme || mapsState.isSatellite) {
            Color(0xFF38BDF8)
        } else {
            Color(0xFF0284C7)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(mapBgColor)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { onBringToFront() },
                        onDoubleTap = {
                            onBringToFront()
                            zoom = (zoom + 1f).coerceIn(OsmMapMath.MIN_ZOOM, OsmMapMath.MAX_ZOOM)
                        },
                        onLongPress = { onLongPressOptions() }
                    )
                }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val anyDown = event.changes.any { it.pressed }
                            if (anyDown != isGesturing) {
                                isGesturing = anyDown
                                onGestureLockChanged(anyDown)
                            }
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoomChange, _ ->
                        onBringToFront()
                        if (pan != Offset.Zero) {
                            onFollowGpsToggle(false)
                        }
                        val nextZoom = (zoom + (if (zoomChange != 1f) kotlin.math.ln(zoomChange) / kotlin.math.ln(2f) else 0f))
                            .coerceIn(OsmMapMath.MIN_ZOOM, OsmMapMath.MAX_ZOOM)
                        val (wx, wy) = OsmMapMath.latLonToWorldPx(centerLat, centerLon, nextZoom)
                        val (nextLat, nextLon) = OsmMapMath.worldPxToLatLon(
                            wx - pan.x.toDouble(),
                            wy - pan.y.toDouble(),
                            nextZoom
                        )
                        centerLat = nextLat
                        centerLon = nextLon
                        zoom = nextZoom
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Reference tileRevision so Compose redraws smoothly as tiles arrive
                val revision = tileRevision
                val tileColorFilter = if (isDarkTheme && !mapsState.isSatellite) DARK_OSM_COLOR_FILTER else null
                val tileCountPerAxis = maxIndex + 1

                for (ty in minTileY.coerceAtLeast(0)..maxTileY.coerceAtMost(maxIndex)) {
                    val drawTop = ((ty * OsmMapMath.TILE_SIZE - topLeftWorldY) * scaleFactor).roundToInt()
                    for (tx in minTileX..maxTileX) {
                        val drawLeft = ((tx * OsmMapMath.TILE_SIZE - topLeftWorldX) * scaleFactor).roundToInt()
                        val wrappedX = ((tx % tileCountPerAxis) + tileCountPerAxis) % tileCountPerAxis
                        val bitmap = tileLoader.getCachedMemory(tileZoom, wrappedX, ty, mapsState.isSatellite)
                        val sizeInt = ceil(renderedTileSize).toInt() + 1
                        if (bitmap != null && revision >= 0) {
                            drawImage(
                                image = bitmap,
                                dstOffset = IntOffset(drawLeft, drawTop),
                                dstSize = IntSize(sizeInt, sizeInt),
                                colorFilter = tileColorFilter
                            )
                        } else {
                            drawLine(
                                color = gridLineColor,
                                start = Offset(drawLeft.toFloat(), drawTop.toFloat()),
                                end = Offset(drawLeft.toFloat() + sizeInt, drawTop.toFloat()),
                                strokeWidth = 1f
                            )
                            drawLine(
                                color = gridLineColor,
                                start = Offset(drawLeft.toFloat(), drawTop.toFloat()),
                                end = Offset(drawLeft.toFloat(), drawTop.toFloat() + sizeInt),
                                strokeWidth = 1f
                            )
                        }
                    }
                }

                // Helper to project lat/lon into current Canvas coordinates
                val (camWorldX, camWorldY) = OsmMapMath.latLonToWorldPx(centerLat, centerLon, zoom)
                fun project(lat: Double, lon: Double): Offset {
                    val (wx, wy) = OsmMapMath.latLonToWorldPx(lat, lon, zoom)
                    return Offset(
                        x = (size.width / 2f) + (wx - camWorldX).toFloat(),
                        y = (size.height / 2f) + (wy - camWorldY).toFloat()
                    )
                }

                // Draw unselected alternative routes underneath so the driver can compare options
                val altOuterColor = Color(0xFF1E293B).copy(alpha = 0.55f)
                val altInnerColor = if (isDarkTheme || mapsState.isSatellite) {
                    Color(0xFF94A3B8).copy(alpha = 0.72f)
                } else {
                    Color(0xFF64748B).copy(alpha = 0.75f)
                }
                if (mapsState.routeOptions.size > 1) {
                    mapsState.routeOptions
                        .filter { it.index != mapsState.selectedRouteIndex && it.points.size >= 2 }
                        .forEach { alt ->
                            val altPath = Path()
                            alt.points.forEachIndexed { idx, (lat, lon) ->
                                val p = project(lat, lon)
                                if (idx == 0) altPath.moveTo(p.x, p.y) else altPath.lineTo(p.x, p.y)
                            }
                            drawPath(
                                path = altPath,
                                color = altOuterColor,
                                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                            drawPath(
                                path = altPath,
                                color = altInnerColor,
                                style = Stroke(width = 3.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                }

                // Draw selected driving route polyline on top
                if (mapsState.routePoints.size >= 2) {
                    val routePath = Path()
                    mapsState.routePoints.forEachIndexed { idx, (lat, lon) ->
                        val p = project(lat, lon)
                        if (idx == 0) routePath.moveTo(p.x, p.y) else routePath.lineTo(p.x, p.y)
                    }
                    drawPath(
                        path = routePath,
                        color = outerRouteColor,
                        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = routePath,
                        color = innerRouteColor,
                        style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    // Start marker dot (emerald green when custom trip origin is set)
                    val startPt = project(mapsState.routePoints.first().first, mapsState.routePoints.first().second)
                    val startDotColor = if (mapsState.tripOriginLat != null) Color(0xFF22C55E) else innerRouteColor
                    drawCircle(color = Color.White, radius = 6.5.dp.toPx(), center = startPt)
                    drawCircle(color = startDotColor, radius = 4.2.dp.toPx(), center = startPt)
                }

                // Draw destination marker
                val destLat = mapsState.destinationLat
                val destLon = mapsState.destinationLng
                if (destLat != null && destLon != null) {
                    val dpPt = project(destLat, destLon)
                    drawCircle(
                        color = secondaryColor.copy(alpha = 0.25f),
                        radius = 15.dp.toPx(),
                        center = dpPt
                    )
                    drawCircle(color = Color.White, radius = 8.dp.toPx(), center = dpPt)
                    drawCircle(color = secondaryColor, radius = 5.5.dp.toPx(), center = dpPt)
                }

                // Draw live GPS vehicle marker with accuracy halo & heading cone
                val gpsLat = mapsState.latitude
                val gpsLon = mapsState.longitude
                if (gpsLat != null && gpsLon != null) {
                    val gpPt = project(gpsLat, gpsLon)
                    val accMeters = (mapsState.accuracyMeters ?: 35).coerceIn(8, 250)
                    val mpp = OsmMapMath.metersPerPixel(gpsLat, zoom).coerceAtLeast(0.05)
                    val accRadiusPx = (accMeters / mpp).toFloat().coerceIn(14.dp.toPx(), 64.dp.toPx())
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.16f),
                        radius = accRadiusPx,
                        center = gpPt
                    )
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.52f),
                        radius = accRadiusPx,
                        center = gpPt,
                        style = Stroke(width = 1.2.dp.toPx())
                    )

                    val bearing = mapsState.bearingDegrees
                    if (bearing != null && mapsState.speedKmh >= 3f) {
                        rotate(degrees = bearing, pivot = gpPt) {
                            val arrowPath = Path().apply {
                                moveTo(gpPt.x, gpPt.y - 13.dp.toPx())
                                lineTo(gpPt.x + 9.dp.toPx(), gpPt.y + 8.dp.toPx())
                                lineTo(gpPt.x, gpPt.y + 4.dp.toPx())
                                lineTo(gpPt.x - 9.dp.toPx(), gpPt.y + 8.dp.toPx())
                                close()
                            }
                            drawPath(arrowPath, color = Color.White, style = Stroke(width = 3.dp.toPx(), join = StrokeJoin.Round))
                            drawPath(arrowPath, color = primaryColor)
                        }
                    } else {
                        drawCircle(color = Color.White, radius = 8.5.dp.toPx(), center = gpPt)
                        drawCircle(color = primaryColor, radius = 6.dp.toPx(), center = gpPt)
                    }
                }
            }

            OsmHudOverlay(
                mapsState = mapsState,
                isLoading = mapsState.isSearching || mapsState.isLoadingRoute,
                isMaximized = isMaximized,
                showOptions = showOptions,
                onClearRoute = onClearRoute,
                onOpenNavigation = onOpenNavigation,
                onZoomIn = {
                    onBringToFront()
                    zoom = (zoom + 1f).coerceIn(OsmMapMath.MIN_ZOOM, OsmMapMath.MAX_ZOOM)
                },
                onZoomOut = {
                    onBringToFront()
                    zoom = (zoom - 1f).coerceIn(OsmMapMath.MIN_ZOOM, OsmMapMath.MAX_ZOOM)
                },
                onFollowGpsClick = {
                    onBringToFront()
                    val hasFine = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_FINE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
                    val hasCoarse = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasFine || hasCoarse || mapsState.latitude != null) {
                        val nextFollow = true
                        onFollowGpsToggle(nextFollow)
                        onRefreshLocation()
                        val lat = mapsState.latitude
                        val lon = mapsState.longitude
                        if (lat != null && lon != null) {
                            centerLat = lat
                            centerLon = lon
                            if (zoom < 15f) zoom = 15.6f
                        }
                    } else {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            )
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun BoxScope.OsmHudOverlay(
    mapsState: CarMapsUiState,
    isLoading: Boolean,
    isMaximized: Boolean,
    showOptions: Boolean,
    onClearRoute: () -> Unit,
    onOpenNavigation: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onFollowGpsClick: () -> Unit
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
        val phoneTag = if (mapsState.routeReceivedFromPhone) {
            stringResource(R.string.maps_route_from_phone)
        } else {
            null
        }
        val subStatus = when {
            routeSummary != null && phoneTag != null -> "$routeSummary · $phoneTag"
            routeSummary != null -> routeSummary
            mapsState.isLoadingRoute -> stringResource(R.string.maps_route_loading)
            mapsState.tripOriginLat == null && (mapsState.latitude == null || mapsState.longitude == null) ->
                stringResource(R.string.maps_route_hint_no_gps)
            mapsState.routeFailed -> stringResource(R.string.maps_route_unavailable)
            phoneTag != null -> phoneTag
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
                .padding(8.dp)
                .testTag("maps_route_summary_pill")
        ) {
            Row(
                modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (routeSummary != null) Icons.Rounded.Directions else Icons.Rounded.Place,
                    contentDescription = null,
                    tint = if (routeSummary != null) Color(0xFF38BDF8) else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp)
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
                            color = when {
                                mapsState.routeFailed -> MaterialTheme.colorScheme.error
                                routeSummary != null -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                val navDesc = stringResource(R.string.maps_navigate_cd)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenNavigation)
                        .semantics { contentDescription = navDesc }
                        .testTag("maps_pill_navigate_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Directions,
                        contentDescription = navDesc,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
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

    // Live GPS speed chip at top-right when GPS fix is available
    if (mapsState.latitude != null && mapsState.speedKmh >= 1f) {
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
            shape = CircleShape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .testTag("maps_live_speed_chip")
        ) {
            Text(
                text = "${mapsState.speedKmh.roundToInt()} km/h",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }

    // Zoom controls on bottom-left (shown in options or maximized mode)
    if (showOptions || isMaximized) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp),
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

    // Bottom-right: always-accessible GPS Follow button + OSM attribution
    Column(
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(8.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            onClick = onFollowGpsClick,
            color = if (mapsState.isFollowingGps) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.96f)
            } else {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
            },
            shape = CircleShape,
            border = BorderStroke(
                1.dp,
                if (mapsState.isFollowingGps) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(if (isMaximized) 42.dp else 36.dp)
                .testTag("maps_follow_gps_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (mapsState.isFollowingGps) Icons.Rounded.GpsFixed else Icons.Rounded.MyLocation,
                    contentDescription = stringResource(R.string.maps_follow_gps_cd),
                    tint = if (mapsState.isFollowingGps) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
            shape = RoundedCornerShape(6.dp)
        ) {
            Text(
                text = stringResource(
                    if (mapsState.isSatellite) R.string.maps_attr_esri
                    else R.string.maps_attr_osm
                ),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
            )
        }
    }
}
