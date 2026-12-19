package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.BluetoothConnected
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.MarkChatRead
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.launcher.AndroidAutoLaunchMode
import com.example.launcher.CarAudioSnapshot
import com.example.launcher.CarChatNotification
import com.example.launcher.CarEqualizerUiState
import com.example.launcher.CarMediaRepository
import com.example.launcher.ChatAppType
import com.example.launcher.EqualizerPreset
import com.example.launcher.LauncherUiState
import com.example.launcher.MediaPlayerUiState
import com.example.launcher.MediaTransportSource
import com.example.launcher.OdometerBackgroundStyle
import com.example.launcher.OdometerDisplayMode
import com.example.ui.theme.LauncherBackgroundStyle
import com.example.ui.theme.LauncherThemeMode
import com.example.ui.theme.MusicVisualizerStyle
import com.example.ui.theme.effectiveCardSurfaceColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    uiState: LauncherUiState,
    onMediaPrevious: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onVolumeDown: () -> Unit,
    onVolumeUp: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onOpenBluetoothMusicApp: () -> Unit,
    onGrantNotificationAccess: () -> Unit,
    onLoadLyrics: (Boolean) -> Unit,
    onClearLyrics: () -> Unit,
    onSavePlayerLayout: (Float, Float, Float, Float) -> Unit,
    onResetPlayerLayout: () -> Unit,
    onSearchOnMaps: (String) -> Unit,
    onClearMapRoute: () -> Unit,
    onToggleMapsLayer: () -> Unit,
    onRefreshMapsLocation: () -> Unit,
    onFollowGpsToggle: (Boolean) -> Unit = {},
    onOpenExternalNavigation: () -> Unit,
    onSaveMapsLayout: (Float, Float, Float, Float) -> Unit,
    onResetMapsLayout: () -> Unit,
    onResetTripOdometer: () -> Unit,
    onSaveOdometerLayout: (Float, Float, Float, Float) -> Unit,
    onResetOdometerLayout: () -> Unit,
    onChangeOdometerDisplayMode: (OdometerDisplayMode) -> Unit,
    onChangeOdometerBackgroundStyle: (OdometerBackgroundStyle) -> Unit = {},
    onToggleEqualizerEnabled: () -> Unit,
    onSelectEqualizerPreset: (EqualizerPreset) -> Unit,
    onCycleEqualizerPreset: () -> Unit,
    onEqualizerBandChange: (Int, Int, Boolean) -> Unit,
    onEqualizerBassBoostChange: (Int, Boolean) -> Unit,
    onResetEqualizerFlat: () -> Unit,
    onSaveEqualizerLayout: (Float, Float, Float, Float) -> Unit,
    onResetEqualizerLayout: () -> Unit,
    onSaveClockLayout: (Float, Float, Float, Float) -> Unit,
    onResetClockLayout: () -> Unit,
    onAddPhotos: (List<android.net.Uri>) -> Unit,
    onNextPhoto: () -> Unit,
    onTogglePhotosPaused: () -> Unit,
    onSetPhotoIntervalSeconds: (Int) -> Unit,
    onRemoveCurrentPhoto: () -> Unit,
    onClearAllPhotos: () -> Unit,
    onSavePhotosLayout: (Float, Float, Float, Float) -> Unit,
    onResetPhotosLayout: () -> Unit,
    onSaveNotificationsLayout: (Float, Float, Float, Float) -> Unit,
    onResetNotificationsLayout: () -> Unit,
    onOpenChatApp: (ChatAppType) -> Boolean,
    onRefreshNotifications: () -> Unit = {},
    onClearChatNotifications: () -> Unit,
    onLaunchAndroidAuto: (String?) -> Unit,
    onSelectAndroidAutoPackage: (String) -> Unit,
    onSelectAndroidAutoLaunchMode: (AndroidAutoLaunchMode) -> Unit,
    onSaveAndroidAutoLayout: (Float, Float, Float, Float) -> Unit,
    onResetAndroidAutoLayout: () -> Unit,
    onRemoveCard: (DashboardCard) -> Unit,
    showMessagesOverlay: Boolean,
    onToggleMessagesOverlay: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onGestureLockChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val media = uiState.media
    val audio = uiState.audio
    val isPlaying = media.isPlaying || audio.isMusicActive
    val density = LocalDensity.current
    val visibleCards = uiState.settings.visibleCards()

    var activeLayouts by remember { mutableStateOf(CardLayoutSolver.DEFAULT_LAYOUTS) }
    var maximizedCard by remember { mutableStateOf<DashboardCard?>(null) }
    var activeOptionsCard by remember { mutableStateOf<DashboardCard?>(null) }
    var showInlineLyrics by remember { mutableStateOf(false) }
    var cardOrder by remember {
        mutableStateOf(
            listOf(
                DashboardCard.PHOTOS,
                DashboardCard.CLOCK,
                DashboardCard.EQUALIZER,
                DashboardCard.NOTIFICATIONS,
                DashboardCard.ANDROID_AUTO,
                DashboardCard.MAPS,
                DashboardCard.ODOMETER,
                DashboardCard.PLAYER
            )
        )
    }
    var movingCard by remember { mutableStateOf<DashboardCard?>(null) }
    var resizingCard by remember { mutableStateOf<DashboardCard?>(null) }
    var moveOriginLayouts by remember { mutableStateOf<Map<DashboardCard, NormalizedCardLayout>>(emptyMap()) }
    var isMovingDropBlocked by remember { mutableStateOf(false) }
    var isMapViewportGesturing by remember { mutableStateOf(false) }
    var isEqualizerSliderGesturing by remember { mutableStateOf(false) }

    fun handleRemoveCard(card: DashboardCard) {
        if (maximizedCard == card) maximizedCard = null
        if (activeOptionsCard == card) activeOptionsCard = null
        if (movingCard == card) movingCard = null
        if (resizingCard == card) resizingCard = null
        onRemoveCard(card)
    }

    LaunchedEffect(visibleCards) {
        if (maximizedCard != null && maximizedCard !in visibleCards) {
            maximizedCard = null
        }
        if (activeOptionsCard != null && activeOptionsCard !in visibleCards) {
            activeOptionsCard = null
        }
    }

    fun bringToFront(card: DashboardCard) {
        if (cardOrder.lastOrNull() != card) {
            cardOrder = cardOrder.filterNot { it == card } + card
        }
    }

    fun zIndexFor(card: DashboardCard): Float {
        if (maximizedCard == card) return 5f
        if (maximizedCard != null) return 0f
        return (cardOrder.indexOf(card) + 1).toFloat()
    }

    fun saveLayoutFor(card: DashboardCard, layout: NormalizedCardLayout) {
        when (card) {
            DashboardCard.PLAYER -> onSavePlayerLayout(
                layout.widthFraction,
                layout.heightFraction,
                layout.posXFraction,
                layout.posYFraction
            )
            DashboardCard.MAPS -> onSaveMapsLayout(
                layout.widthFraction,
                layout.heightFraction,
                layout.posXFraction,
                layout.posYFraction
            )
            DashboardCard.ANDROID_AUTO -> onSaveAndroidAutoLayout(
                layout.widthFraction,
                layout.heightFraction,
                layout.posXFraction,
                layout.posYFraction
            )
            DashboardCard.ODOMETER -> onSaveOdometerLayout(
                layout.widthFraction,
                layout.heightFraction,
                layout.posXFraction,
                layout.posYFraction
            )
            DashboardCard.NOTIFICATIONS -> onSaveNotificationsLayout(
                layout.widthFraction,
                layout.heightFraction,
                layout.posXFraction,
                layout.posYFraction
            )
            DashboardCard.EQUALIZER -> onSaveEqualizerLayout(
                layout.widthFraction,
                layout.heightFraction,
                layout.posXFraction,
                layout.posYFraction
            )
            DashboardCard.CLOCK -> onSaveClockLayout(
                layout.widthFraction,
                layout.heightFraction,
                layout.posXFraction,
                layout.posYFraction
            )
            DashboardCard.PHOTOS -> onSavePhotosLayout(
                layout.widthFraction,
                layout.heightFraction,
                layout.posXFraction,
                layout.posYFraction
            )
        }
    }

    val isPlayerMaximized = maximizedCard == DashboardCard.PLAYER
    val isMapsMaximized = maximizedCard == DashboardCard.MAPS
    val isAndroidAutoMaximized = maximizedCard == DashboardCard.ANDROID_AUTO
    val isOdometerMaximized = maximizedCard == DashboardCard.ODOMETER
    val isNotificationsMaximized = maximizedCard == DashboardCard.NOTIFICATIONS
    val isEqualizerMaximized = maximizedCard == DashboardCard.EQUALIZER
    val isClockMaximized = maximizedCard == DashboardCard.CLOCK
    val isPhotosMaximized = maximizedCard == DashboardCard.PHOTOS
    val isPlayerMoving = movingCard == DashboardCard.PLAYER
    val isPlayerResizing = resizingCard == DashboardCard.PLAYER

    LaunchedEffect(movingCard, resizingCard, isMapViewportGesturing, isEqualizerSliderGesturing) {
        onGestureLockChanged(
            movingCard != null ||
                resizingCard != null ||
                isMapViewportGesturing ||
                isEqualizerSliderGesturing
        )
    }

    BackHandler(
        enabled = !showMessagesOverlay &&
            (activeOptionsCard != null || maximizedCard != null || showInlineLyrics)
    ) {
        when {
            showInlineLyrics -> showInlineLyrics = false
            activeOptionsCard != null -> activeOptionsCard = null
            maximizedCard != null -> maximizedCard = null
        }
    }

    LaunchedEffect(isPlayerMaximized, showInlineLyrics, media.trackTitle, media.trackArtist) {
        if (isPlayerMaximized || showInlineLyrics) {
            onLoadLyrics(false)
        } else {
            onClearLyrics()
        }
    }

    val playerLayout = activeLayouts.getValue(DashboardCard.PLAYER)
    val targetWidthFrac = if (isPlayerMaximized) 1f else playerLayout.widthFraction
    val targetHeightFrac = if (isPlayerMaximized) 1f else playerLayout.heightFraction
    val targetPosXFrac = if (isPlayerMaximized) 0f else playerLayout.posXFraction
    val targetPosYFrac = if (isPlayerMaximized) 0f else playerLayout.posYFraction

    val animSpec = spring<Float>(stiffness = Spring.StiffnessMediumLow)
    val animWidthFrac by animateFloatAsState(targetValue = targetWidthFrac, animationSpec = animSpec, label = "cardW")
    val animHeightFrac by animateFloatAsState(targetValue = targetHeightFrac, animationSpec = animSpec, label = "cardH")
    val animPosXFrac by animateFloatAsState(targetValue = targetPosXFrac, animationSpec = animSpec, label = "cardX")
    val animPosYFrac by animateFloatAsState(targetValue = targetPosYFrac, animationSpec = animSpec, label = "cardY")

    val activeWidthFrac = if (isPlayerMoving || isPlayerResizing) targetWidthFrac else animWidthFrac
    val activeHeightFrac = if (isPlayerMoving || isPlayerResizing) targetHeightFrac else animHeightFrac
    val activePosXFrac = if (isPlayerMoving || isPlayerResizing) targetPosXFrac else animPosXFrac
    val activePosYFrac = if (isPlayerMoving || isPlayerResizing) targetPosYFrac else animPosYFrac

    val outerPadH by animateDpAsState(
        targetValue = if (maximizedCard != null) 10.dp else 28.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "outerPadH"
    )
    val outerPadV by animateDpAsState(
        targetValue = if (maximizedCard != null) 8.dp else 18.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "outerPadV"
    )

    val backdropPrimary = MaterialTheme.colorScheme.primary
    val backdropSecondary = MaterialTheme.colorScheme.secondary
    val isLightBackdrop = uiState.settings.themeMode == LauncherThemeMode.LIGHT
    val cardOpacity = uiState.settings.cardOpacity

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(activeOptionsCard) {
                if (activeOptionsCard != null) {
                    detectTapGestures(onTap = { activeOptionsCard = null })
                }
            }
    ) {
        DashboardWallpaperBackdrop(
            backgroundStyle = uiState.settings.backgroundStyle,
            customWallpaperBitmap = uiState.customWallpaperBitmap,
            isLightTheme = isLightBackdrop,
            primaryColor = backdropPrimary,
            secondaryColor = backdropSecondary,
            surfaceBaseColor = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize()
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = outerPadH, vertical = outerPadV),
            contentAlignment = Alignment.TopStart
        ) {
        val availWidth = maxWidth
        val availHeight = maxHeight

        val minWidthDp = (availWidth * 0.16f).coerceAtLeast(108.dp).coerceAtMost(availWidth)
        val minHeightDp = (availHeight * 0.18f).coerceAtLeast(88.dp).coerceAtMost(availHeight)

        val availWidthPx = with(density) { availWidth.toPx() }.coerceAtLeast(1f)
        val availHeightPx = with(density) { availHeight.toPx() }.coerceAtLeast(1f)
        val minWidthPx = with(density) { minWidthDp.toPx() }.coerceAtMost(availWidthPx)
        val minHeightPx = with(density) { minHeightDp.toPx() }.coerceAtMost(availHeightPx)
        val gapPx = with(density) { 10.dp.toPx() }

        LaunchedEffect(
            uiState.hasLoadedSettings,
            uiState.settings.showPlayerCard,
            uiState.settings.showMapsCard,
            uiState.settings.showAndroidAutoCard,
            uiState.settings.showOdometerCard,
            uiState.settings.showNotificationsCard,
            uiState.settings.showEqualizerCard,
            uiState.settings.showClockCard,
            uiState.settings.showPhotosCard,
            uiState.settings.playerWidthFraction,
            uiState.settings.playerHeightFraction,
            uiState.settings.playerPosXFraction,
            uiState.settings.playerPosYFraction,
            uiState.settings.mapsWidthFraction,
            uiState.settings.mapsHeightFraction,
            uiState.settings.mapsPosXFraction,
            uiState.settings.mapsPosYFraction,
            uiState.settings.androidAutoWidthFraction,
            uiState.settings.androidAutoHeightFraction,
            uiState.settings.androidAutoPosXFraction,
            uiState.settings.androidAutoPosYFraction,
            uiState.settings.odometerWidthFraction,
            uiState.settings.odometerHeightFraction,
            uiState.settings.odometerPosXFraction,
            uiState.settings.odometerPosYFraction,
            uiState.settings.notificationsWidthFraction,
            uiState.settings.notificationsHeightFraction,
            uiState.settings.notificationsPosXFraction,
            uiState.settings.notificationsPosYFraction,
            uiState.settings.equalizerWidthFraction,
            uiState.settings.equalizerHeightFraction,
            uiState.settings.equalizerPosXFraction,
            uiState.settings.equalizerPosYFraction,
            uiState.settings.clockWidthFraction,
            uiState.settings.clockHeightFraction,
            uiState.settings.clockPosXFraction,
            uiState.settings.clockPosYFraction,
            uiState.settings.photosWidthFraction,
            uiState.settings.photosHeightFraction,
            uiState.settings.photosPosXFraction,
            uiState.settings.photosPosYFraction,
            availWidthPx,
            availHeightPx
        ) {
            if (uiState.hasLoadedSettings && movingCard == null && resizingCard == null && availWidthPx > 1f && availHeightPx > 1f) {
                val raw = mapOf(
                    DashboardCard.PLAYER to NormalizedCardLayout(
                        uiState.settings.playerWidthFraction,
                        uiState.settings.playerHeightFraction,
                        uiState.settings.playerPosXFraction,
                        uiState.settings.playerPosYFraction
                    ),
                    DashboardCard.MAPS to NormalizedCardLayout(
                        uiState.settings.mapsWidthFraction,
                        uiState.settings.mapsHeightFraction,
                        uiState.settings.mapsPosXFraction,
                        uiState.settings.mapsPosYFraction
                    ),
                    DashboardCard.ANDROID_AUTO to NormalizedCardLayout(
                        uiState.settings.androidAutoWidthFraction,
                        uiState.settings.androidAutoHeightFraction,
                        uiState.settings.androidAutoPosXFraction,
                        uiState.settings.androidAutoPosYFraction
                    ),
                    DashboardCard.ODOMETER to NormalizedCardLayout(
                        uiState.settings.odometerWidthFraction,
                        uiState.settings.odometerHeightFraction,
                        uiState.settings.odometerPosXFraction,
                        uiState.settings.odometerPosYFraction
                    ),
                    DashboardCard.NOTIFICATIONS to NormalizedCardLayout(
                        uiState.settings.notificationsWidthFraction,
                        uiState.settings.notificationsHeightFraction,
                        uiState.settings.notificationsPosXFraction,
                        uiState.settings.notificationsPosYFraction
                    ),
                    DashboardCard.EQUALIZER to NormalizedCardLayout(
                        uiState.settings.equalizerWidthFraction,
                        uiState.settings.equalizerHeightFraction,
                        uiState.settings.equalizerPosXFraction,
                        uiState.settings.equalizerPosYFraction
                    ),
                    DashboardCard.CLOCK to NormalizedCardLayout(
                        uiState.settings.clockWidthFraction,
                        uiState.settings.clockHeightFraction,
                        uiState.settings.clockPosXFraction,
                        uiState.settings.clockPosYFraction
                    ),
                    DashboardCard.PHOTOS to NormalizedCardLayout(
                        uiState.settings.photosWidthFraction,
                        uiState.settings.photosHeightFraction,
                        uiState.settings.photosPosXFraction,
                        uiState.settings.photosPosYFraction
                    )
                )
                val resolvedVisible = CardLayoutSolver.resolveAllNonOverlapping(
                    layouts = raw,
                    availW = availWidthPx,
                    availH = availHeightPx,
                    minW = minWidthPx,
                    minH = minHeightPx,
                    minGapPx = gapPx,
                    visibleCards = visibleCards
                )
                activeLayouts = raw + resolvedVisible
            }
        }

        fun startMove(card: DashboardCard) {
            bringToFront(card)
            if (maximizedCard == card) {
                maximizedCard = null
            }
            if (movingCard != card) {
                moveOriginLayouts = moveOriginLayouts + (card to activeLayouts.getValue(card))
            }
            movingCard = card
            isMovingDropBlocked = false
        }

        fun dragMove(card: DashboardCard, dx: Float, dy: Float) {
            val current = CardLayoutSolver.toBoundsPx(
                activeLayouts.getValue(card),
                availWidthPx,
                availHeightPx,
                minWidthPx,
                minHeightPx
            )
            val others = (visibleCards - card).map { otherCard ->
                CardLayoutSolver.toBoundsPx(
                    activeLayouts[otherCard] ?: CardLayoutSolver.DEFAULT_LAYOUTS.getValue(otherCard),
                    availWidthPx,
                    availHeightPx,
                    minWidthPx,
                    minHeightPx
                )
            }
            val next = CardLayoutSolver.moveFreelyInBounds(
                moving = current,
                dragDx = dx,
                dragDy = dy,
                availW = availWidthPx,
                availH = availHeightPx
            )
            val canDropHere = CardLayoutSolver.findValidDropNear(
                dropped = next,
                others = others,
                availW = availWidthPx,
                availH = availHeightPx,
                minGapPx = gapPx
            ) != null
            isMovingDropBlocked = !canDropHere
            activeLayouts = activeLayouts + (card to CardLayoutSolver.toNormalized(next, availWidthPx, availHeightPx, minWidthPx, minHeightPx))
        }

        fun endMove(card: DashboardCard) {
            val current = CardLayoutSolver.toBoundsPx(
                activeLayouts.getValue(card),
                availWidthPx,
                availHeightPx,
                minWidthPx,
                minHeightPx
            )
            val others = (visibleCards - card).map { otherCard ->
                CardLayoutSolver.toBoundsPx(
                    activeLayouts[otherCard] ?: CardLayoutSolver.DEFAULT_LAYOUTS.getValue(otherCard),
                    availWidthPx,
                    availHeightPx,
                    minWidthPx,
                    minHeightPx
                )
            }
            val validDrop = CardLayoutSolver.findValidDropNear(
                dropped = current,
                others = others,
                availW = availWidthPx,
                availH = availHeightPx,
                minGapPx = gapPx
            )
            if (validDrop != null) {
                val finalLayout = CardLayoutSolver.toNormalized(
                    validDrop,
                    availWidthPx,
                    availHeightPx,
                    minWidthPx,
                    minHeightPx
                )
                activeLayouts = activeLayouts + (card to finalLayout)
                saveLayoutFor(card, finalLayout)
            } else {
                val originLayout = moveOriginLayouts[card]
                if (originLayout != null) {
                    activeLayouts = activeLayouts + (card to originLayout)
                }
            }
            movingCard = null
            isMovingDropBlocked = false
            moveOriginLayouts = moveOriginLayouts - card
        }

        fun startResize(card: DashboardCard) {
            bringToFront(card)
            if (maximizedCard == card) {
                maximizedCard = null
            }
            resizingCard = card
        }

        fun dragResize(card: DashboardCard, dx: Float, dy: Float) {
            val current = CardLayoutSolver.toBoundsPx(
                activeLayouts.getValue(card),
                availWidthPx,
                availHeightPx,
                minWidthPx,
                minHeightPx
            )
            val others = (visibleCards - card).map { otherCard ->
                CardLayoutSolver.toBoundsPx(
                    activeLayouts[otherCard] ?: CardLayoutSolver.DEFAULT_LAYOUTS.getValue(otherCard),
                    availWidthPx,
                    availHeightPx,
                    minWidthPx,
                    minHeightPx
                )
            }
            val next = CardLayoutSolver.resizeWithoutOverlap(
                resizing = current,
                others = others,
                dragDx = dx,
                dragDy = dy,
                availW = availWidthPx,
                availH = availHeightPx,
                minW = minWidthPx,
                minH = minHeightPx,
                minGapPx = gapPx
            )
            activeLayouts = activeLayouts + (card to CardLayoutSolver.toNormalized(next, availWidthPx, availHeightPx, minWidthPx, minHeightPx))
        }

        fun endResize(card: DashboardCard) {
            resizingCard = null
            saveLayoutFor(card, activeLayouts.getValue(card))
        }

        fun resetCard(card: DashboardCard) {
            bringToFront(card)
            maximizedCard = null
            val candidate = activeLayouts + (card to CardLayoutSolver.DEFAULT_LAYOUTS.getValue(card))
            val resolvedVisible = CardLayoutSolver.resolveAllNonOverlapping(
                layouts = candidate,
                availW = availWidthPx,
                availH = availHeightPx,
                minW = minWidthPx,
                minH = minHeightPx,
                minGapPx = gapPx,
                visibleCards = visibleCards
            )
            activeLayouts = candidate + resolvedVisible
            when (card) {
                DashboardCard.PLAYER -> onResetPlayerLayout()
                DashboardCard.MAPS -> onResetMapsLayout()
                DashboardCard.ANDROID_AUTO -> onResetAndroidAutoLayout()
                DashboardCard.ODOMETER -> onResetOdometerLayout()
                DashboardCard.NOTIFICATIONS -> onResetNotificationsLayout()
                DashboardCard.EQUALIZER -> onResetEqualizerLayout()
                DashboardCard.CLOCK -> onResetClockLayout()
                DashboardCard.PHOTOS -> onResetPhotosLayout()
            }
            resolvedVisible.forEach { (c, layout) ->
                if (c != card) saveLayoutFor(c, layout)
            }
        }

        val currentStartPlayerMove by androidx.compose.runtime.rememberUpdatedState { startMove(DashboardCard.PLAYER) }
        val currentDragPlayerMove by androidx.compose.runtime.rememberUpdatedState { dx: Float, dy: Float ->
            dragMove(DashboardCard.PLAYER, dx, dy)
        }
        val currentEndPlayerMove by androidx.compose.runtime.rememberUpdatedState { endMove(DashboardCard.PLAYER) }
        val currentStartPlayerResize by androidx.compose.runtime.rememberUpdatedState { startResize(DashboardCard.PLAYER) }
        val currentDragPlayerResize by androidx.compose.runtime.rememberUpdatedState { dx: Float, dy: Float ->
            dragResize(DashboardCard.PLAYER, dx, dy)
        }
        val currentEndPlayerResize by androidx.compose.runtime.rememberUpdatedState { endResize(DashboardCard.PLAYER) }
        val currentResetPlayer by androidx.compose.runtime.rememberUpdatedState { resetCard(DashboardCard.PLAYER) }

        val cardWidthPx = (availWidthPx * activeWidthFrac).coerceIn(minWidthPx, availWidthPx)
        val cardHeightPx = (availHeightPx * activeHeightFrac).coerceIn(minHeightPx, availHeightPx)

        val cardWidth = with(density) { cardWidthPx.toDp() }
        val cardHeight = with(density) { cardHeightPx.toDp() }

        val maxFreeXPx = (availWidthPx - cardWidthPx).coerceAtLeast(0f)
        val maxFreeYPx = (availHeightPx - cardHeightPx).coerceAtLeast(0f)

        val offsetXPx = (maxFreeXPx * activePosXFrac).roundToInt()
        val offsetYPx = (maxFreeYPx * activePosYFrac).roundToInt()

        val activeBorderColor = when {
            isPlayerMoving && isMovingDropBlocked -> MaterialTheme.colorScheme.error
            isPlayerMoving -> MaterialTheme.colorScheme.secondary
            isPlayerResizing -> MaterialTheme.colorScheme.primary
            uiState.settings.accentStyle.isNeon -> MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            else -> MaterialTheme.colorScheme.outline
        }

        val playerZ = zIndexFor(DashboardCard.PLAYER)
        val mapsZ = zIndexFor(DashboardCard.MAPS)
        val androidAutoZ = zIndexFor(DashboardCard.ANDROID_AUTO)
        val odometerZ = zIndexFor(DashboardCard.ODOMETER)
        val notificationsZ = zIndexFor(DashboardCard.NOTIFICATIONS)
        val equalizerZ = zIndexFor(DashboardCard.EQUALIZER)
        val clockZ = zIndexFor(DashboardCard.CLOCK)
        val photosZ = zIndexFor(DashboardCard.PHOTOS)

        if (!uiState.hasLoadedSettings) {
            return@BoxWithConstraints
        }

        if (visibleCards.isEmpty()) {
            Surface(
                color = effectiveCardSurfaceColor(
                    baseColor = MaterialTheme.colorScheme.surface,
                    cardOpacity = cardOpacity
                ),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .align(Alignment.Center)
                    .testTag("empty_dashboard_card")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DashboardCustomize,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = stringResource(R.string.dashboard_empty_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.dashboard_empty_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilledTonalButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("empty_dashboard_open_settings")
                    ) {
                        Text(text = stringResource(R.string.dashboard_empty_action))
                    }
                }
            }
        }

        if (uiState.settings.showClockCard) {
            ClockCard(
                clockText = uiState.clockText,
                dateText = uiState.dateText,
                layout = activeLayouts.getValue(DashboardCard.CLOCK),
                isMoving = movingCard == DashboardCard.CLOCK,
                isResizing = resizingCard == DashboardCard.CLOCK,
                isNeonAccent = uiState.settings.accentStyle.isNeon,
                isMaximized = isClockMaximized,
                showOptions = activeOptionsCard == DashboardCard.CLOCK,
                availWidthPx = availWidthPx,
                availHeightPx = availHeightPx,
                minWidthPx = minWidthPx,
                minHeightPx = minHeightPx,
                onToggleMaximize = { maximize ->
                    bringToFront(DashboardCard.CLOCK)
                    maximizedCard = if (maximize) DashboardCard.CLOCK else null
                },
                onBringToFront = { bringToFront(DashboardCard.CLOCK) },
                onOpenOptions = { activeOptionsCard = DashboardCard.CLOCK },
                onCloseOptions = {
                    if (activeOptionsCard == DashboardCard.CLOCK) activeOptionsCard = null
                },
                onStartMove = { startMove(DashboardCard.CLOCK) },
                onDragMove = { dx, dy -> dragMove(DashboardCard.CLOCK, dx, dy) },
                onEndMove = { endMove(DashboardCard.CLOCK) },
                onStartResize = { startResize(DashboardCard.CLOCK) },
                onDragResize = { dx, dy -> dragResize(DashboardCard.CLOCK, dx, dy) },
                onEndResize = { endResize(DashboardCard.CLOCK) },
                onResetLayout = { resetCard(DashboardCard.CLOCK) },
                onRemoveCard = { handleRemoveCard(DashboardCard.CLOCK) },
                cardOpacity = cardOpacity,
                isDropBlocked = movingCard == DashboardCard.CLOCK && isMovingDropBlocked,
                modifier = Modifier.zIndex(clockZ)
            )
        }

        if (uiState.settings.showPhotosCard) {
            PhotoCard(
                photosState = uiState.photos,
                layout = activeLayouts.getValue(DashboardCard.PHOTOS),
                isMoving = movingCard == DashboardCard.PHOTOS,
                isResizing = resizingCard == DashboardCard.PHOTOS,
                isNeonAccent = uiState.settings.accentStyle.isNeon,
                isMaximized = isPhotosMaximized,
                showOptions = activeOptionsCard == DashboardCard.PHOTOS,
                availWidthPx = availWidthPx,
                availHeightPx = availHeightPx,
                minWidthPx = minWidthPx,
                minHeightPx = minHeightPx,
                onToggleMaximize = { maximize ->
                    bringToFront(DashboardCard.PHOTOS)
                    maximizedCard = if (maximize) DashboardCard.PHOTOS else null
                },
                onBringToFront = { bringToFront(DashboardCard.PHOTOS) },
                onOpenOptions = { activeOptionsCard = DashboardCard.PHOTOS },
                onCloseOptions = {
                    if (activeOptionsCard == DashboardCard.PHOTOS) activeOptionsCard = null
                },
                onAddPhotos = onAddPhotos,
                onNextPhoto = onNextPhoto,
                onTogglePaused = onTogglePhotosPaused,
                onSetIntervalSeconds = onSetPhotoIntervalSeconds,
                onRemoveCurrentPhoto = onRemoveCurrentPhoto,
                onClearAllPhotos = onClearAllPhotos,
                onStartMove = { startMove(DashboardCard.PHOTOS) },
                onDragMove = { dx, dy -> dragMove(DashboardCard.PHOTOS, dx, dy) },
                onEndMove = { endMove(DashboardCard.PHOTOS) },
                onStartResize = { startResize(DashboardCard.PHOTOS) },
                onDragResize = { dx, dy -> dragResize(DashboardCard.PHOTOS, dx, dy) },
                onEndResize = { endResize(DashboardCard.PHOTOS) },
                onResetLayout = { resetCard(DashboardCard.PHOTOS) },
                onRemoveCard = { handleRemoveCard(DashboardCard.PHOTOS) },
                cardOpacity = cardOpacity,
                isDropBlocked = movingCard == DashboardCard.PHOTOS && isMovingDropBlocked,
                modifier = Modifier.zIndex(photosZ)
            )
        }

        if (uiState.settings.showMapsCard) {
            GoogleMapsCard(
                mapsState = uiState.maps,
                layout = activeLayouts.getValue(DashboardCard.MAPS),
                isMoving = movingCard == DashboardCard.MAPS,
                isResizing = resizingCard == DashboardCard.MAPS,
                isNeonAccent = uiState.settings.accentStyle.isNeon,
                isDarkTheme = uiState.settings.themeMode != LauncherThemeMode.LIGHT,
                isMaximized = isMapsMaximized,
                showOptions = activeOptionsCard == DashboardCard.MAPS,
                availWidthPx = availWidthPx,
                availHeightPx = availHeightPx,
                minWidthPx = minWidthPx,
                minHeightPx = minHeightPx,
                onToggleMaximize = { maximize ->
                    bringToFront(DashboardCard.MAPS)
                    maximizedCard = if (maximize) DashboardCard.MAPS else null
                },
                onBringToFront = { bringToFront(DashboardCard.MAPS) },
                onOpenOptions = { activeOptionsCard = DashboardCard.MAPS },
                onCloseOptions = {
                    if (activeOptionsCard == DashboardCard.MAPS) activeOptionsCard = null
                },
                onSearchQuery = onSearchOnMaps,
                onClearRoute = onClearMapRoute,
                onToggleLayer = onToggleMapsLayer,
                onRefreshLocation = onRefreshMapsLocation,
                onFollowGpsToggle = onFollowGpsToggle,
                onOpenNavigation = onOpenExternalNavigation,
                onStartMove = { startMove(DashboardCard.MAPS) },
                onDragMove = { dx, dy -> dragMove(DashboardCard.MAPS, dx, dy) },
                onEndMove = { endMove(DashboardCard.MAPS) },
                onStartResize = { startResize(DashboardCard.MAPS) },
                onDragResize = { dx, dy -> dragResize(DashboardCard.MAPS, dx, dy) },
                onEndResize = { endResize(DashboardCard.MAPS) },
                onResetLayout = { resetCard(DashboardCard.MAPS) },
                onRemoveCard = { handleRemoveCard(DashboardCard.MAPS) },
                onGestureLockChanged = { locked -> isMapViewportGesturing = locked },
                cardOpacity = cardOpacity,
                isOccluded = (maximizedCard != null && maximizedCard != DashboardCard.MAPS) || showMessagesOverlay,
                isDropBlocked = movingCard == DashboardCard.MAPS && isMovingDropBlocked,
                modifier = Modifier.zIndex(mapsZ)
            )
        }

        if (uiState.settings.showAndroidAutoCard) {
            AndroidAutoCard(
                androidAutoState = uiState.androidAuto,
                installedApps = uiState.allVisibleApps,
                layout = activeLayouts.getValue(DashboardCard.ANDROID_AUTO),
                isMoving = movingCard == DashboardCard.ANDROID_AUTO,
                isResizing = resizingCard == DashboardCard.ANDROID_AUTO,
                isNeonAccent = uiState.settings.accentStyle.isNeon,
                isMaximized = isAndroidAutoMaximized,
                showOptions = activeOptionsCard == DashboardCard.ANDROID_AUTO,
                availWidthPx = availWidthPx,
                availHeightPx = availHeightPx,
                minWidthPx = minWidthPx,
                minHeightPx = minHeightPx,
                onToggleMaximize = { maximize ->
                    bringToFront(DashboardCard.ANDROID_AUTO)
                    maximizedCard = if (maximize) DashboardCard.ANDROID_AUTO else null
                },
                onBringToFront = { bringToFront(DashboardCard.ANDROID_AUTO) },
                onOpenOptions = { activeOptionsCard = DashboardCard.ANDROID_AUTO },
                onCloseOptions = {
                    if (activeOptionsCard == DashboardCard.ANDROID_AUTO) activeOptionsCard = null
                },
                onLaunchAndroidAuto = onLaunchAndroidAuto,
                onSelectPackage = onSelectAndroidAutoPackage,
                onSelectLaunchMode = onSelectAndroidAutoLaunchMode,
                onStartMove = { startMove(DashboardCard.ANDROID_AUTO) },
                onDragMove = { dx, dy -> dragMove(DashboardCard.ANDROID_AUTO, dx, dy) },
                onEndMove = { endMove(DashboardCard.ANDROID_AUTO) },
                onStartResize = { startResize(DashboardCard.ANDROID_AUTO) },
                onDragResize = { dx, dy -> dragResize(DashboardCard.ANDROID_AUTO, dx, dy) },
                onEndResize = { endResize(DashboardCard.ANDROID_AUTO) },
                onResetLayout = { resetCard(DashboardCard.ANDROID_AUTO) },
                onRemoveCard = { handleRemoveCard(DashboardCard.ANDROID_AUTO) },
                cardOpacity = cardOpacity,
                isDropBlocked = movingCard == DashboardCard.ANDROID_AUTO && isMovingDropBlocked,
                modifier = Modifier.zIndex(androidAutoZ)
            )
        }

        if (uiState.settings.showOdometerCard) {
            OdometerCard(
                odometerState = uiState.odometer,
                displayMode = uiState.settings.odometerDisplayMode,
                backgroundStyle = uiState.settings.odometerBackgroundStyle,
                layout = activeLayouts.getValue(DashboardCard.ODOMETER),
                isMoving = movingCard == DashboardCard.ODOMETER,
                isResizing = resizingCard == DashboardCard.ODOMETER,
                isNeonAccent = uiState.settings.accentStyle.isNeon,
                isMaximized = isOdometerMaximized,
                showOptions = activeOptionsCard == DashboardCard.ODOMETER,
                availWidthPx = availWidthPx,
                availHeightPx = availHeightPx,
                minWidthPx = minWidthPx,
                minHeightPx = minHeightPx,
                onChangeDisplayMode = onChangeOdometerDisplayMode,
                onChangeBackgroundStyle = onChangeOdometerBackgroundStyle,
                onResetTrip = onResetTripOdometer,
                onToggleMaximize = { maximize ->
                    bringToFront(DashboardCard.ODOMETER)
                    maximizedCard = if (maximize) DashboardCard.ODOMETER else null
                },
                onBringToFront = { bringToFront(DashboardCard.ODOMETER) },
                onOpenOptions = { activeOptionsCard = DashboardCard.ODOMETER },
                onCloseOptions = {
                    if (activeOptionsCard == DashboardCard.ODOMETER) activeOptionsCard = null
                },
                onRequestGpsPermission = onRefreshMapsLocation,
                onStartMove = { startMove(DashboardCard.ODOMETER) },
                onDragMove = { dx, dy -> dragMove(DashboardCard.ODOMETER, dx, dy) },
                onEndMove = { endMove(DashboardCard.ODOMETER) },
                onStartResize = { startResize(DashboardCard.ODOMETER) },
                onDragResize = { dx, dy -> dragResize(DashboardCard.ODOMETER, dx, dy) },
                onEndResize = { endResize(DashboardCard.ODOMETER) },
                onResetLayout = { resetCard(DashboardCard.ODOMETER) },
                onRemoveCard = { handleRemoveCard(DashboardCard.ODOMETER) },
                cardOpacity = cardOpacity,
                isDropBlocked = movingCard == DashboardCard.ODOMETER && isMovingDropBlocked,
                modifier = Modifier.zIndex(odometerZ)
            )
        }

        if (uiState.settings.showNotificationsCard) {
            NotificationsCard(
                notifications = uiState.chatNotifications,
                hasLocalNotificationAccess = uiState.hasLocalNotificationAccess,
                isBridgeConnected = uiState.companionBridge.isAnyLinkConnected,
                layout = activeLayouts.getValue(DashboardCard.NOTIFICATIONS),
                isMoving = movingCard == DashboardCard.NOTIFICATIONS,
                isResizing = resizingCard == DashboardCard.NOTIFICATIONS,
                isNeonAccent = uiState.settings.accentStyle.isNeon,
                isMaximized = isNotificationsMaximized,
                showOptions = activeOptionsCard == DashboardCard.NOTIFICATIONS,
                availWidthPx = availWidthPx,
                availHeightPx = availHeightPx,
                minWidthPx = minWidthPx,
                minHeightPx = minHeightPx,
                onToggleMaximize = { maximize ->
                    bringToFront(DashboardCard.NOTIFICATIONS)
                    maximizedCard = if (maximize) DashboardCard.NOTIFICATIONS else null
                },
                onBringToFront = { bringToFront(DashboardCard.NOTIFICATIONS) },
                onOpenOptions = { activeOptionsCard = DashboardCard.NOTIFICATIONS },
                onCloseOptions = {
                    if (activeOptionsCard == DashboardCard.NOTIFICATIONS) activeOptionsCard = null
                },
                onGrantNotificationAccess = onGrantNotificationAccess,
                onClearAll = onClearChatNotifications,
                onOpenInbox = { onToggleMessagesOverlay(true) },
                onOpenChatApp = onOpenChatApp,
                onRefreshNotifications = onRefreshNotifications,
                onStartMove = { startMove(DashboardCard.NOTIFICATIONS) },
                onDragMove = { dx, dy -> dragMove(DashboardCard.NOTIFICATIONS, dx, dy) },
                onEndMove = { endMove(DashboardCard.NOTIFICATIONS) },
                onStartResize = { startResize(DashboardCard.NOTIFICATIONS) },
                onDragResize = { dx, dy -> dragResize(DashboardCard.NOTIFICATIONS, dx, dy) },
                onEndResize = { endResize(DashboardCard.NOTIFICATIONS) },
                onResetLayout = { resetCard(DashboardCard.NOTIFICATIONS) },
                onRemoveCard = { handleRemoveCard(DashboardCard.NOTIFICATIONS) },
                cardOpacity = cardOpacity,
                isDropBlocked = movingCard == DashboardCard.NOTIFICATIONS && isMovingDropBlocked,
                modifier = Modifier.zIndex(notificationsZ)
            )
        }

        if (uiState.settings.showEqualizerCard) {
            EqualizerCard(
                eqState = uiState.equalizer,
                layout = activeLayouts.getValue(DashboardCard.EQUALIZER),
                isMoving = movingCard == DashboardCard.EQUALIZER,
                isResizing = resizingCard == DashboardCard.EQUALIZER,
                isNeonAccent = uiState.settings.accentStyle.isNeon,
                isMaximized = isEqualizerMaximized,
                showOptions = activeOptionsCard == DashboardCard.EQUALIZER,
                availWidthPx = availWidthPx,
                availHeightPx = availHeightPx,
                minWidthPx = minWidthPx,
                minHeightPx = minHeightPx,
                onToggleMaximize = { maximize ->
                    bringToFront(DashboardCard.EQUALIZER)
                    maximizedCard = if (maximize) DashboardCard.EQUALIZER else null
                },
                onBringToFront = { bringToFront(DashboardCard.EQUALIZER) },
                onOpenOptions = { activeOptionsCard = DashboardCard.EQUALIZER },
                onCloseOptions = {
                    if (activeOptionsCard == DashboardCard.EQUALIZER) activeOptionsCard = null
                },
                onToggleEnabled = onToggleEqualizerEnabled,
                onSelectPreset = onSelectEqualizerPreset,
                onCyclePreset = onCycleEqualizerPreset,
                onBandLevelChange = onEqualizerBandChange,
                onBassBoostChange = onEqualizerBassBoostChange,
                onResetFlat = onResetEqualizerFlat,
                onStartMove = { startMove(DashboardCard.EQUALIZER) },
                onDragMove = { dx, dy -> dragMove(DashboardCard.EQUALIZER, dx, dy) },
                onEndMove = { endMove(DashboardCard.EQUALIZER) },
                onStartResize = { startResize(DashboardCard.EQUALIZER) },
                onDragResize = { dx, dy -> dragResize(DashboardCard.EQUALIZER, dx, dy) },
                onEndResize = { endResize(DashboardCard.EQUALIZER) },
                onResetLayout = { resetCard(DashboardCard.EQUALIZER) },
                onRemoveCard = { handleRemoveCard(DashboardCard.EQUALIZER) },
                onGestureLockChanged = { locked -> isEqualizerSliderGesturing = locked },
                cardOpacity = cardOpacity,
                isDropBlocked = movingCard == DashboardCard.EQUALIZER && isMovingDropBlocked,
                modifier = Modifier.zIndex(equalizerZ)
            )
        }

        if (uiState.settings.showPlayerCard) {
        val isPlayerOptionsOpen = activeOptionsCard == DashboardCard.PLAYER
        Surface(
            color = effectiveCardSurfaceColor(
                baseColor = MaterialTheme.colorScheme.surface,
                cardOpacity = cardOpacity,
                isMaximized = isPlayerMaximized
            ),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(
                width = if (isPlayerMoving || isPlayerResizing) 2.dp else if (uiState.settings.accentStyle.isNeon) 1.5.dp else 1.dp,
                color = activeBorderColor
            ),
            modifier = Modifier
                .zIndex(playerZ)
                .offset { IntOffset(offsetXPx, offsetYPx) }
                .size(width = cardWidth, height = cardHeight)
                .pointerInput(isPlayerMaximized) {
                    detectTapGestures(
                        onTap = {
                            bringToFront(DashboardCard.PLAYER)
                            if (isPlayerMaximized) {
                                maximizedCard = null
                            }
                        },
                        onDoubleTap = {
                            bringToFront(DashboardCard.PLAYER)
                            maximizedCard = if (isPlayerMaximized) null else DashboardCard.PLAYER
                        }
                    )
                }
                .cardLongPressOptionsAndDrag(
                    onLongPressOptions = {
                        bringToFront(DashboardCard.PLAYER)
                        activeOptionsCard = DashboardCard.PLAYER
                    },
                    onStartMove = { currentStartPlayerMove() },
                    onDragMove = { dx, dy -> currentDragPlayerMove(dx, dy) },
                    onEndMove = { currentEndPlayerMove() }
                )
                .testTag("bluetooth_music_player_card")
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val hasFullCardArt = !isPlayerMaximized && media.albumArt != null
                val showSplitLyrics = isPlayerMaximized && maxWidth >= 520.dp
                val controlsWidth = if (showSplitLyrics) maxWidth * 0.46f else maxWidth
                val scale = minOf(controlsWidth / 540.dp, maxHeight / 270.dp).coerceIn(0.55f, 1.55f)
                val padH = (18f * scale).dp
                val padV = (14f * scale).dp

                val topContentPad = if (isPlayerMaximized) maxOf(padV, 34.dp) else padV

                if (hasFullCardArt && media.albumArt != null) {
                    Image(
                        bitmap = media.albumArt,
                        contentDescription = media.trackTitle ?: stringResource(R.string.bt_player_title),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("player_full_bg_art")
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.52f),
                                        Color.Black.copy(alpha = 0.64f),
                                        Color.Black.copy(alpha = 0.84f)
                                    )
                                )
                            )
                    )
                }

                val playerMoveHandle: @Composable () -> Unit = {
                    val moveDesc = stringResource(R.string.card_move_cd)
                    Box(
                        modifier = Modifier
                            .size((34f * scale).dp.coerceAtLeast(32.dp))
                            .semantics { contentDescription = moveDesc }
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { currentStartPlayerMove() },
                                    onDragEnd = { currentEndPlayerMove() },
                                    onDragCancel = { currentEndPlayerMove() },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        currentDragPlayerMove(dragAmount.x, dragAmount.y)
                                    }
                                )
                            }
                            .testTag("player_move_handle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenWith,
                            contentDescription = moveDesc,
                            tint = when {
                                isPlayerMoving -> MaterialTheme.colorScheme.secondary
                                hasFullCardArt -> Color.White.copy(alpha = 0.9f)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size((17f * scale).dp)
                        )
                    }
                }

                if (showSplitLyrics) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = padH, end = padH, top = topContentPad, bottom = padV),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlayerControlsPane(
                            media = media,
                            audio = audio,
                            equalizer = uiState.equalizer,
                            visualizerStyle = uiState.settings.musicVisualizerStyle,
                            isPlaying = isPlaying,
                            showInlineLyrics = true,
                            isMaximizedMode = true,
                            isFullBleedBgArt = false,
                            showOptions = isPlayerOptionsOpen,
                            scale = scale,
                            reserveResizeCornerSpace = false,
                            moveHandle = playerMoveHandle,
                            onToggleInlineLyrics = { maximizedCard = null },
                            onCloseOptions = {
                                if (activeOptionsCard == DashboardCard.PLAYER) activeOptionsCard = null
                            },
                            onMediaPrevious = onMediaPrevious,
                            onMediaPlayPause = onMediaPlayPause,
                            onMediaNext = onMediaNext,
                            onVolumeDown = onVolumeDown,
                            onVolumeUp = onVolumeUp,
                            onToggleMute = onToggleMute,
                            onOpenBluetoothSettings = onOpenBluetoothSettings,
                            onGrantNotificationAccess = onGrantNotificationAccess,
                            onRemoveCard = { handleRemoveCard(DashboardCard.PLAYER) },
                            modifier = Modifier
                                .weight(0.46f)
                                .fillMaxHeight()
                        )

                        AnimatedVisibility(
                            visible = isPlayerMaximized,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .weight(0.54f)
                                .fillMaxHeight()
                        ) {
                            LyricsPanel(
                                lyricsState = uiState.lyrics,
                                media = media,
                                equalizer = uiState.equalizer,
                                visualizerStyle = uiState.settings.musicVisualizerStyle,
                                isPlaying = isPlaying,
                                isMaximized = isPlayerMaximized,
                                onGrantNotificationAccess = onGrantNotificationAccess,
                                onOpenMusicApp = onOpenBluetoothMusicApp,
                                onRetry = { onLoadLyrics(true) },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = 8.dp)
                            )
                        }
                    }
                } else if (!isPlayerMaximized && showInlineLyrics) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = padH, end = padH, top = topContentPad, bottom = padV),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = media.trackTitle ?: stringResource(R.string.bt_player_title),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                onClick = { showInlineLyrics = false },
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape,
                                modifier = Modifier.testTag("player_close_inline_lyrics")
                            ) {
                                Text(
                                    text = stringResource(R.string.back_cd),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                        LyricsPanel(
                            lyricsState = uiState.lyrics,
                            media = media,
                            equalizer = uiState.equalizer,
                            visualizerStyle = uiState.settings.musicVisualizerStyle,
                            isPlaying = isPlaying,
                            isMaximized = true,
                            onGrantNotificationAccess = onGrantNotificationAccess,
                            onOpenMusicApp = onOpenBluetoothMusicApp,
                            onRetry = { onLoadLyrics(true) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(bottom = 14.dp)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = padH, end = padH, top = topContentPad, bottom = padV),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PlayerControlsPane(
                            media = media,
                            audio = audio,
                            equalizer = uiState.equalizer,
                            visualizerStyle = uiState.settings.musicVisualizerStyle,
                            isPlaying = isPlaying,
                            showInlineLyrics = showInlineLyrics,
                            isMaximizedMode = isPlayerMaximized,
                            isFullBleedBgArt = hasFullCardArt,
                            showOptions = isPlayerOptionsOpen,
                            scale = scale,
                            reserveResizeCornerSpace = !isPlayerMaximized && (isPlayerOptionsOpen || isPlayerResizing),
                            moveHandle = playerMoveHandle,
                            onToggleInlineLyrics = {
                                if (isPlayerMaximized) {
                                    maximizedCard = null
                                } else {
                                    showInlineLyrics = !showInlineLyrics
                                }
                            },
                            onCloseOptions = {
                                if (activeOptionsCard == DashboardCard.PLAYER) activeOptionsCard = null
                            },
                            onMediaPrevious = onMediaPrevious,
                            onMediaPlayPause = onMediaPlayPause,
                            onMediaNext = onMediaNext,
                            onVolumeDown = onVolumeDown,
                            onVolumeUp = onVolumeUp,
                            onToggleMute = onToggleMute,
                            onOpenBluetoothSettings = onOpenBluetoothSettings,
                            onGrantNotificationAccess = onGrantNotificationAccess,
                            onRemoveCard = { handleRemoveCard(DashboardCard.PLAYER) },
                            modifier = if (isPlayerMaximized) {
                                Modifier.weight(0.56f).fillMaxWidth()
                            } else {
                                Modifier.fillMaxSize()
                            }
                        )

                        if (isPlayerMaximized) {
                            LyricsPanel(
                                lyricsState = uiState.lyrics,
                                media = media,
                                equalizer = uiState.equalizer,
                                visualizerStyle = uiState.settings.musicVisualizerStyle,
                                isPlaying = isPlaying,
                                isMaximized = isPlayerMaximized,
                                onGrantNotificationAccess = onGrantNotificationAccess,
                                onOpenMusicApp = onOpenBluetoothMusicApp,
                                onRetry = { onLoadLyrics(true) },
                                modifier = Modifier
                                    .weight(0.44f)
                                    .fillMaxWidth()
                            )
                        }
                    }
                }

                // Live Move, Resize, or Restore Maximized Pill
                if (isPlayerMoving || isPlayerResizing) {
                    val isPlayerBlocked = isPlayerMoving && isMovingDropBlocked
                    Surface(
                        color = when {
                            isPlayerBlocked -> MaterialTheme.colorScheme.error
                            isPlayerMoving -> MaterialTheme.colorScheme.secondary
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
                            if (isPlayerMoving) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenWith,
                                    contentDescription = null,
                                    tint = if (isPlayerBlocked) MaterialTheme.colorScheme.onError
                                    else MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = when {
                                    isPlayerBlocked -> stringResource(R.string.card_move_blocked_badge)
                                    isPlayerMoving -> stringResource(R.string.player_moving_badge)
                                    else -> "${cardWidth.value.toInt()} × ${cardHeight.value.toInt()}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isPlayerBlocked -> MaterialTheme.colorScheme.onError
                                    isPlayerMoving -> MaterialTheme.colorScheme.onSecondary
                                    else -> MaterialTheme.colorScheme.onPrimary
                                }
                            )
                        }
                    }
                } else if (isPlayerMaximized && isPlayerOptionsOpen) {
                    Surface(
                        onClick = { maximizedCard = null },
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp)
                            .testTag("player_restore_size_chip")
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

                if (isPlayerOptionsOpen || isPlayerResizing) {
                    // Corner Resize Grip
                    val resizeDesc = stringResource(R.string.player_resize_cd)
                    val gripColor = when {
                        isPlayerResizing -> MaterialTheme.colorScheme.primary
                        hasFullCardArt -> Color.White.copy(alpha = 0.85f)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(48.dp)
                            .semantics { contentDescription = resizeDesc }
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onDoubleTap = { currentResetPlayer() }
                                )
                            }
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { currentStartPlayerResize() },
                                    onDragEnd = { currentEndPlayerResize() },
                                    onDragCancel = { currentEndPlayerResize() },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        currentDragPlayerResize(dragAmount.x, dragAmount.y)
                                    }
                                )
                            }
                            .testTag("card_resize_handle"),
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
    }
    }
}

@Composable
private fun DashboardWallpaperBackdrop(
    backgroundStyle: LauncherBackgroundStyle,
    customWallpaperBitmap: ImageBitmap?,
    isLightTheme: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    surfaceBaseColor: Color,
    modifier: Modifier = Modifier
) {
    val activeStyle = if (backgroundStyle == LauncherBackgroundStyle.CUSTOM_PHOTO && customWallpaperBitmap == null) {
        LauncherBackgroundStyle.THEME_GLOW
    } else {
        backgroundStyle
    }

    Box(modifier = modifier.background(surfaceBaseColor)) {
        when (activeStyle) {
            LauncherBackgroundStyle.THEME_GLOW -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val glowRadius = size.maxDimension * 0.65f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = if (isLightTheme) 0.16f else 0.18f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.16f, size.height * 0.22f),
                            radius = glowRadius
                        ),
                        radius = glowRadius,
                        center = Offset(size.width * 0.16f, size.height * 0.22f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                secondaryColor.copy(alpha = if (isLightTheme) 0.14f else 0.15f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.84f, size.height * 0.78f),
                            radius = glowRadius
                        ),
                        radius = glowRadius,
                        center = Offset(size.width * 0.84f, size.height * 0.78f)
                    )
                }
            }
            LauncherBackgroundStyle.MIDNIGHT_CIRCUIT -> {
                Image(
                    painter = painterResource(R.drawable.img_bg_midnight_circuit_1797624956714),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            LauncherBackgroundStyle.CARBON_AMBER -> {
                Image(
                    painter = painterResource(R.drawable.img_bg_carbon_amber_1797624956599),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            LauncherBackgroundStyle.AURORA_DRIVE -> {
                Image(
                    painter = painterResource(R.drawable.img_bg_aurora_drive_1797624957049),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            LauncherBackgroundStyle.MINIMAL_HORIZON -> {
                Image(
                    painter = painterResource(R.drawable.img_bg_minimal_horizon_1797624957407),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            LauncherBackgroundStyle.CYBER_GRID -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val horizonY = h * 0.36f
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                surfaceBaseColor,
                                primaryColor.copy(alpha = if (isLightTheme) 0.14f else 0.22f),
                                surfaceBaseColor
                            )
                        )
                    )
                    drawLine(
                        color = primaryColor.copy(alpha = 0.55f),
                        start = Offset(0f, horizonY),
                        end = Offset(w, horizonY),
                        strokeWidth = 2.dp.toPx()
                    )
                    val cols = 14
                    val vanishX = w * 0.5f
                    for (i in 0..cols) {
                        val bottomX = (i.toFloat() / cols) * w * 1.4f - w * 0.2f
                        val topX = vanishX + (bottomX - vanishX) * 0.12f
                        drawLine(
                            color = primaryColor.copy(alpha = 0.24f),
                            start = Offset(topX, horizonY),
                            end = Offset(bottomX, h),
                            strokeWidth = 1.2.dp.toPx()
                        )
                    }
                    val rows = 8
                    for (r in 1..rows) {
                        val frac = (r.toFloat() / rows)
                        val y = horizonY + (h - horizonY) * (frac * frac)
                        drawLine(
                            color = secondaryColor.copy(alpha = 0.20f + 0.15f * frac),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }
            }
            LauncherBackgroundStyle.CARBON_MESH -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cell = 16.dp.toPx()
                    val cols = (size.width / cell).toInt() + 1
                    val rows = (size.height / cell).toInt() + 1
                    val darkTile = if (isLightTheme) Color(0xFFDCE2E8) else Color(0xFF0E1217)
                    val lightTile = if (isLightTheme) Color(0xFFCBD4DD) else Color(0xFF1A2028)
                    for (r in 0..rows) {
                        for (c in 0..cols) {
                            val isAlt = (r + c) % 2 == 0
                            drawRect(
                                color = if (isAlt) darkTile else lightTile,
                                topLeft = Offset(c * cell, r * cell),
                                size = Size(cell, cell)
                            )
                        }
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(primaryColor.copy(alpha = 0.16f), Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.5f),
                            radius = size.maxDimension * 0.65f
                        ),
                        radius = size.maxDimension * 0.65f,
                        center = Offset(size.width * 0.5f, size.height * 0.5f)
                    )
                }
            }
            LauncherBackgroundStyle.CUSTOM_PHOTO -> {
                if (customWallpaperBitmap != null) {
                    Image(
                        bitmap = customWallpaperBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        if (activeStyle != LauncherBackgroundStyle.THEME_GLOW &&
            activeStyle != LauncherBackgroundStyle.CYBER_GRID &&
            activeStyle != LauncherBackgroundStyle.CARBON_MESH
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isLightTheme) Color.White.copy(alpha = 0.24f)
                        else Color.Black.copy(alpha = 0.28f)
                    )
            )
        }
    }
}

@Composable
private fun PlayerControlsPane(
    media: MediaPlayerUiState,
    audio: CarAudioSnapshot,
    equalizer: CarEqualizerUiState,
    visualizerStyle: MusicVisualizerStyle,
    isPlaying: Boolean,
    showInlineLyrics: Boolean,
    isMaximizedMode: Boolean,
    isFullBleedBgArt: Boolean,
    showOptions: Boolean,
    scale: Float,
    reserveResizeCornerSpace: Boolean,
    moveHandle: @Composable () -> Unit,
    onToggleInlineLyrics: () -> Unit,
    onCloseOptions: () -> Unit,
    onMediaPrevious: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onVolumeDown: () -> Unit,
    onVolumeUp: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onGrantNotificationAccess: () -> Unit,
    onRemoveCard: () -> Unit,
    modifier: Modifier = Modifier
) {
    var displayPosMs by remember(
        media.trackTitle,
        media.positionMs,
        media.lastPositionUpdateTimeMs,
        media.isPlaying
    ) {
        mutableLongStateOf(media.currentEstimatedPositionMs())
    }

    LaunchedEffect(
        media.trackTitle,
        media.positionMs,
        media.lastPositionUpdateTimeMs,
        media.isPlaying,
        media.durationMs
    ) {
        displayPosMs = media.currentEstimatedPositionMs()
        if (media.isPlaying) {
            while (isActive) {
                delay(1000L)
                displayPosMs = media.currentEstimatedPositionMs()
            }
        }
    }

    val titleColor = MaterialTheme.colorScheme.primary
    val subtitleColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.84f)
    val secondarySurfaceColor = if (isFullBleedBgArt) {
        Color.Black.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val dividerColor = if (isFullBleedBgArt) Color.White.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outline

    @Composable
    fun HeaderBar() {
        if (!showOptions) return
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isLinked = media.isBluetoothConnected || media.isWifiBridgeConnected
            Surface(
                onClick = onOpenBluetoothSettings,
                color = if (isLinked) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    secondarySurfaceColor
                },
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .testTag("bt_status_chip")
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = (10f * scale).dp,
                        vertical = (5f * scale).dp
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((5f * scale).dp)
                ) {
                    Icon(
                        imageVector = when {
                            media.isBluetoothConnected -> Icons.Outlined.BluetoothConnected
                            media.isWifiBridgeConnected -> Icons.Outlined.Wifi
                            else -> Icons.Outlined.Bluetooth
                        },
                        contentDescription = stringResource(R.string.car_bluetooth),
                        tint = when {
                            isLinked -> MaterialTheme.colorScheme.onPrimaryContainer
                            isFullBleedBgArt -> Color.White
                            else -> MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size((14f * scale).dp)
                    )
                    Text(
                        text = when {
                            media.transportSource == MediaTransportSource.BT_AND_WIFI ->
                                stringResource(R.string.bt_wifi_connected)
                            media.isBluetoothConnected && media.bluetoothDeviceName != null ->
                                stringResource(R.string.bt_connected_format, media.bluetoothDeviceName)
                            media.isWifiBridgeConnected ->
                                stringResource(R.string.wifi_connected_badge)
                            else -> stringResource(R.string.bt_ready)
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = (11.5f * scale).sp,
                            lineHeight = (14f * scale).sp
                        ),
                        color = when {
                            isLinked -> MaterialTheme.colorScheme.onPrimaryContainer
                            isFullBleedBgArt -> Color.White
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width((5f * scale).dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy((4f * scale).dp)
            ) {
                moveHandle()

                Surface(
                    onClick = onToggleInlineLyrics,
                    color = if (showInlineLyrics) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        secondarySurfaceColor
                    },
                    shape = CircleShape,
                    border = BorderStroke(
                        1.dp,
                        when {
                            showInlineLyrics -> MaterialTheme.colorScheme.primary
                            isFullBleedBgArt -> Color.White.copy(alpha = 0.4f)
                            else -> MaterialTheme.colorScheme.outline
                        }
                    ),
                    modifier = Modifier.testTag("player_lyrics_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = (9f * scale).dp,
                            vertical = (5f * scale).dp
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((4f * scale).dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LibraryMusic,
                            contentDescription = stringResource(R.string.bt_lyrics_button),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size((14f * scale).dp)
                        )
                        Text(
                            text = stringResource(R.string.bt_lyrics_button),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = (11.5f * scale).sp,
                                lineHeight = (14f * scale).sp
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onRemoveCard,
                    modifier = Modifier
                        .size((30f * scale).dp.coerceAtLeast(28.dp))
                        .testTag("player_remove_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.card_remove_cd),
                        tint = subtitleColor,
                        modifier = Modifier.size((15f * scale).dp)
                    )
                }

                CardOptionsDoneChip(
                    onClick = onCloseOptions,
                    modifier = Modifier.testTag("player_options_done_button")
                )
            }
        }
    }

    @Composable
    fun TrackMetadataAndVisualizer(showInlineThumb: Boolean) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy((6f * scale).dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (showInlineThumb) {
                    Arrangement.spacedBy((10f * scale).dp)
                } else {
                    Arrangement.Center
                }
            ) {
                if (showInlineThumb) {
                    val artSize = (58f * scale).dp
                    val artCorner = (12f * scale).dp
                    val albumArt = media.albumArt
                    if (albumArt != null) {
                        Image(
                            bitmap = albumArt,
                            contentDescription = media.trackTitle ?: stringResource(R.string.bt_player_title),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(artSize)
                                .clip(RoundedCornerShape(artCorner))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(artSize)
                                .clip(RoundedCornerShape(artCorner))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MusicNote,
                                contentDescription = stringResource(R.string.bt_player_title),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size((28f * scale).dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy((2f * scale).dp)
                ) {
                    Text(
                        text = media.trackTitle ?: stringResource(R.string.bt_no_track),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = (17.5f * scale).sp,
                            lineHeight = (21f * scale).sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = titleColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("player_track_title")
                    )

                    val subtitleText = listOfNotNull(media.trackArtist, media.trackAlbum)
                        .joinToString(" · ")
                        .ifEmpty { stringResource(R.string.bt_tap_play_hint) }

                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = (12.5f * scale).sp,
                            lineHeight = (16f * scale).sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = subtitleColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("player_track_subtitle")
                    )

                    if (media.trackTitle != null && (media.durationMs > 0L || displayPosMs > 0L)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy((6f * scale).dp)
                        ) {
                            val progress = if (media.durationMs > 0L) {
                                (displayPosMs.toFloat() / media.durationMs.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = if (isFullBleedBgArt) Color.White.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .weight(1f)
                                    .height((4f * scale).dp)
                            )
                            val timeText = if (media.durationMs > 0L) {
                                "${CarMediaRepository.formatDurationMs(displayPosMs)} / ${CarMediaRepository.formatDurationMs(media.durationMs)}"
                            } else {
                                CarMediaRepository.formatDurationMs(displayPosMs)
                            }
                            Text(
                                text = timeText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = (10.5f * scale).sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = subtitleColor,
                                modifier = Modifier.testTag("player_track_time")
                            )
                        }
                    } else if (!media.hasNotificationAccess) {
                        Surface(
                            onClick = onGrantNotificationAccess,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape((8f * scale).dp),
                            modifier = Modifier
                                .padding(top = (2f * scale).dp)
                                .testTag("grant_media_access_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    horizontal = (9f * scale).dp,
                                    vertical = (4f * scale).dp
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy((5f * scale).dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Link,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size((13f * scale).dp)
                                )
                                Text(
                                    text = stringResource(R.string.bt_grant_access),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = (11f * scale).sp,
                                        lineHeight = (14f * scale).sp
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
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

    @Composable
    fun TransportAndVolumeRow(compactButtons: Boolean) {
        val sideBtnSize = if (compactButtons) 48.dp else (64f * scale).dp.coerceAtLeast(48.dp)
        val playBtnSize = if (compactButtons) 54.dp else (70f * scale).dp.coerceAtLeast(50.dp)
        val sideIconSize = if (compactButtons) 28.dp else (36f * scale).dp.coerceAtLeast(26.dp)
        val playIconSize = if (compactButtons) 30.dp else (38f * scale).dp.coerceAtLeast(28.dp)

        Column(verticalArrangement = Arrangement.spacedBy((6f * scale).dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = onMediaPrevious,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = secondarySurfaceColor,
                        contentColor = titleColor
                    ),
                    modifier = Modifier
                        .size(sideBtnSize)
                        .testTag("player_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = stringResource(R.string.car_prev_cd),
                        modifier = Modifier.size(sideIconSize)
                    )
                }

                FilledIconButton(
                    onClick = onMediaPlayPause,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .size(playBtnSize)
                        .testTag("player_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.car_play_pause_cd),
                        modifier = Modifier.size(playIconSize)
                    )
                }

                FilledTonalIconButton(
                    onClick = onMediaNext,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = secondarySurfaceColor,
                        contentColor = titleColor
                    ),
                    modifier = Modifier
                        .size(sideBtnSize)
                        .testTag("player_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.car_next_cd),
                        modifier = Modifier.size(sideIconSize)
                    )
                }
            }

            HorizontalDivider(color = dividerColor)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = if (reserveResizeCornerSpace) 30.dp else 0.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy((6f * scale).dp)
            ) {
                val volBtnSize = (36f * scale).dp
                val volIconSize = (19f * scale).dp

                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier
                        .size(volBtnSize)
                        .testTag("player_mute_button")
                ) {
                    Icon(
                        imageVector = if (audio.isMuted) {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        },
                        contentDescription = stringResource(R.string.car_mute_cd),
                        tint = if (audio.isMuted) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(volIconSize)
                    )
                }

                IconButton(
                    onClick = onVolumeDown,
                    modifier = Modifier
                        .size(volBtnSize)
                        .testTag("player_vol_down_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeDown,
                        contentDescription = stringResource(R.string.car_vol_down_cd),
                        tint = subtitleColor,
                        modifier = Modifier.size(volIconSize)
                    )
                }

                LinearProgressIndicator(
                    progress = {
                        if (audio.isMuted) 0f
                        else (audio.volumePercent / 100f).coerceIn(0f, 1f)
                    },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = secondarySurfaceColor,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .weight(1f)
                        .height((5.5f * scale).dp)
                )

                IconButton(
                    onClick = onVolumeUp,
                    modifier = Modifier
                        .size(volBtnSize)
                        .testTag("player_vol_up_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = stringResource(R.string.car_vol_up_cd),
                        tint = subtitleColor,
                        modifier = Modifier.size(volIconSize)
                    )
                }

                Text(
                    text = if (audio.isMuted) "0%" else "${audio.volumePercent}%",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = (12.5f * scale).sp,
                        lineHeight = (16f * scale).sp
                    ),
                    color = if (audio.isMuted) MaterialTheme.colorScheme.error else titleColor,
                    modifier = Modifier.width((38f * scale).dp)
                )
            }
        }
    }

    if (isMaximizedMode) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HeaderBar()

            // Maximized: album art fills the upper half of the space, above the track text
            Box(
                modifier = Modifier
                    .weight(0.50f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                val albumArt = media.albumArt
                if (albumArt != null) {
                    Image(
                        bitmap = albumArt,
                        contentDescription = media.trackTitle ?: stringResource(R.string.bt_player_title),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("player_maximized_half_art")
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.MusicNote,
                        contentDescription = stringResource(R.string.bt_player_title),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                        modifier = Modifier.size(56.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(0.50f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                TrackMetadataAndVisualizer(showInlineThumb = false)
                TransportAndVolumeRow(compactButtons = true)
            }
        }
    } else {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            HeaderBar()
            TrackMetadataAndVisualizer(showInlineThumb = !isFullBleedBgArt)
            TransportAndVolumeRow(compactButtons = false)
        }
    }
}

@Composable
fun CarChatBannerCard(
    notification: CarChatNotification,
    onClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val badgeColor = chatAppBadgeColor(notification.app)

    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, badgeColor.copy(alpha = 0.8f)),
        shadowElevation = 6.dp,
        modifier = Modifier
            .padding(top = 8.dp, start = 16.dp, end = 16.dp)
            .widthIn(max = 520.dp)
            .testTag("car_chat_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(badgeColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Chat,
                    contentDescription = notification.app.displayName,
                    tint = badgeColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = notification.app.displayName,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = badgeColor
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = notification.sender,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = notification.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("car_chat_banner_dismiss")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.chat_dismiss_cd),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun CarMessagesInboxOverlay(
    notifications: List<CarChatNotification>,
    hasNotificationAccess: Boolean,
    onClose: () -> Unit,
    onClearAll: () -> Unit,
    onGrantAccess: () -> Unit,
    onOpenChatApp: (ChatAppType) -> Boolean
) {
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.58f))
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onClose() })
            }
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = {})
                }
                .testTag("car_messages_inbox")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MarkChatRead,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.chat_inbox_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (notifications.isNotEmpty()) {
                            TextButton(
                                onClick = onClearAll,
                                modifier = Modifier.testTag("chat_clear_all_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = stringResource(R.string.chat_clear_all))
                            }
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("chat_inbox_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.back_cd)
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                if (notifications.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = stringResource(R.string.chat_inbox_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!hasNotificationAccess) {
                            FilledTonalButton(
                                onClick = onGrantAccess,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(text = stringResource(R.string.bt_grant_access))
                            }
                        }
                    }
                } else {
                    if (!hasNotificationAccess) {
                        FilledTonalButton(
                            onClick = onGrantAccess,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                        ) {
                            Text(text = stringResource(R.string.notifications_grant_title))
                        }
                    }
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 6.dp)
                    ) {
                        items(notifications, key = { it.id }) { item ->
                            val badgeColor = chatAppBadgeColor(item.app)
                            Surface(
                                onClick = { onOpenChatApp(item.app) },
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 4.dp)
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(badgeColor)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${item.app.displayName} · ${item.sender}",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = timeFmt.format(Date(item.timestampMs)),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = item.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
