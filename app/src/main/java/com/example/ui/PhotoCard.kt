package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.launcher.PhotoGalleryUiState
import com.example.launcher.PhotoRepository
import com.example.ui.theme.effectiveCardSurfaceColor
import com.example.ui.theme.effectiveInnerSurfaceColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt

@Composable
fun PhotoCard(
    photosState: PhotoGalleryUiState,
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
    onAddPhotos: (List<android.net.Uri>) -> Unit,
    onNextPhoto: () -> Unit,
    onTogglePaused: () -> Unit,
    onSetIntervalSeconds: (Int) -> Unit,
    onRemoveCurrentPhoto: () -> Unit,
    onClearAllPhotos: () -> Unit,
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
    val currentOnNextPhoto by rememberUpdatedState(onNextPhoto)

    var showConfigPanel by remember { mutableStateOf(false) }

    LaunchedEffect(showOptions) {
        if (!showOptions) {
            showConfigPanel = false
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(PhotoRepository.MAX_PHOTOS)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAddPhotos(uris)
            showConfigPanel = false
        }
    }

    fun launchPhotoPicker() {
        onBringToFront()
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    // Automatic slideshow cycling based on the user-assigned interval
    LaunchedEffect(
        photosState.photoPaths,
        photosState.intervalSeconds,
        photosState.isPaused,
        photosState.isImporting
    ) {
        if (photosState.photoPaths.size > 1 && !photosState.isPaused && !photosState.isImporting) {
            val intervalMs = PhotoRepository.clampIntervalSeconds(photosState.intervalSeconds) * 1000L
            while (isActive) {
                delay(intervalMs)
                currentOnNextPhoto()
            }
        }
    }

    val targetWidthFrac = if (isMaximized) 1f else layout.widthFraction
    val targetHeightFrac = if (isMaximized) 1f else layout.heightFraction
    val targetPosXFrac = if (isMaximized) 0f else layout.posXFraction
    val targetPosYFrac = if (isMaximized) 0f else layout.posYFraction

    val animSpec = spring<Float>(stiffness = Spring.StiffnessMediumLow)
    val animWidthFrac by animateFloatAsState(targetValue = targetWidthFrac, animationSpec = animSpec, label = "photoW")
    val animHeightFrac by animateFloatAsState(targetValue = targetHeightFrac, animationSpec = animSpec, label = "photoH")
    val animPosXFrac by animateFloatAsState(targetValue = targetPosXFrac, animationSpec = animSpec, label = "photoX")
    val animPosYFrac by animateFloatAsState(targetValue = targetPosYFrac, animationSpec = animSpec, label = "photoY")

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

    val totalCount = photosState.photoPaths.size
    val displayPos = if (totalCount > 0) (photosState.activeIndex.coerceIn(0, totalCount - 1) + 1) else 0
    val intervalLabel = PhotoRepository.formatIntervalLabel(photosState.intervalSeconds)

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
            .testTag("photo_card")
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val scale = minOf(maxWidth / 280.dp, maxHeight / 170.dp).coerceIn(0.65f, 2.0f)
            val padH = (12f * scale).dp
            val padV = (10f * scale).dp
            val topPad = if (isMaximized) maxOf(padV, 30.dp) else padV
            val isShowingPhotoStage = !showConfigPanel && !photosState.isImporting && totalCount > 0

            val headerBar: @Composable (Boolean) -> Unit = { overlaid ->
                val pillBg = if (overlaid) {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
                } else {
                    Color.Transparent
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (overlaid) {
                                Modifier
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Black.copy(alpha = 0.56f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                                    .padding(start = padH, end = padH, top = topPad, bottom = 10.dp)
                            } else {
                                Modifier
                            }
                        )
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
                        .testTag("photos_header_bar"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = pillBg,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy((6f * scale).dp),
                            modifier = Modifier.padding(
                                horizontal = if (overlaid) 8.dp else 0.dp,
                                vertical = if (overlaid) 4.dp else 0.dp
                            )
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoLibrary,
                                    contentDescription = stringResource(R.string.photos_card_title),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier
                                        .padding((5f * scale).dp)
                                        .size((14f * scale).dp)
                                )
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.photos_card_title),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = (13f * scale).sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when {
                                        photosState.isImporting -> stringResource(R.string.photos_importing_label)
                                        totalCount == 0 -> intervalLabel
                                        photosState.isPaused -> "$displayPos/$totalCount · ${stringResource(R.string.photos_paused_label)}"
                                        else -> "$displayPos/$totalCount · $intervalLabel"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = (10f * scale).sp
                                    ),
                                    color = if (photosState.isPaused && totalCount > 0) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Surface(
                        color = pillBg,
                        shape = CircleShape
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = if (overlaid) 4.dp else 0.dp)
                        ) {
                            val iconSize = (15f * scale).dp.coerceAtLeast(14.dp)
                            val btnSize = (30f * scale).dp.coerceAtLeast(28.dp)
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
                                    .testTag("photos_move_handle"),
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
                                    currentOnBringToFront()
                                    showConfigPanel = !showConfigPanel
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(btnSize)
                                    .testTag("photos_interval_config_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Timer,
                                    contentDescription = stringResource(R.string.photos_interval_toggle_cd),
                                    tint = if (showConfigPanel) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(iconSize)
                                )
                            }

                            IconButton(
                                onClick = { launchPhotoPicker() },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(btnSize)
                                    .testTag("photos_add_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AddPhotoAlternate,
                                    contentDescription = stringResource(R.string.photos_add_button),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(iconSize)
                                )
                            }

                            IconButton(
                                onClick = {
                                    currentOnBringToFront()
                                    currentOnToggleMaximize(!isMaximized)
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(btnSize)
                                    .testTag("photos_maximize_button")
                            ) {
                                Icon(
                                    imageVector = if (isMaximized) {
                                        Icons.Rounded.CloseFullscreen
                                    } else {
                                        Icons.Rounded.OpenInFull
                                    },
                                    contentDescription = stringResource(
                                        if (isMaximized) R.string.player_restore_size else R.string.photos_maximize_cd
                                    ),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(iconSize)
                                )
                            }

                            IconButton(
                                onClick = {
                                    onCloseOptions()
                                    onRemoveCard()
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(btnSize)
                                    .testTag("photos_remove_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.card_remove_cd),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(iconSize)
                                )
                            }

                            CardOptionsDoneChip(
                                onClick = {
                                    showConfigPanel = false
                                    onCloseOptions()
                                },
                                modifier = Modifier.testTag("photos_options_done_button")
                            )
                        }
                    }
                }
            }

            if (isShowingPhotoStage) {
                val activeBitmap = photosState.activeBitmap
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(totalCount, isMaximized) {
                            detectTapGestures(
                                onTap = {
                                    currentOnBringToFront()
                                    if (totalCount > 1) {
                                        currentOnNextPhoto()
                                    }
                                },
                                onDoubleTap = {
                                    currentOnBringToFront()
                                    currentOnToggleMaximize(!isMaximized)
                                }
                            )
                        }
                        .testTag("photo_slideshow_stage"),
                    contentAlignment = Alignment.Center
                ) {
                    Crossfade(
                        targetState = activeBitmap,
                        animationSpec = tween(durationMillis = 450),
                        label = "photoCrossfade",
                        modifier = Modifier.fillMaxSize()
                    ) { bmp ->
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = stringResource(R.string.photos_card_title),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }

                    // Floating Header Bar at top of full-bleed photo — only visible after long-press
                    AnimatedVisibility(
                        visible = showOptions && !isMoving && !isResizing,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                    ) {
                        headerBar(true)
                    }

                    // Bottom-start interval pill (only visible after long-press)
                    AnimatedVisibility(
                        visible = showOptions && !isMoving && !isResizing,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    currentOnBringToFront()
                                    showConfigPanel = true
                                }
                                .testTag("photos_interval_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Timer,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = intervalLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Bottom-end Pause/Play + Next controls when 2+ photos & long-pressed
                    AnimatedVisibility(
                        visible = showOptions && totalCount > 1 && !isMoving && !isResizing,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(start = 6.dp, top = 6.dp, bottom = 6.dp, end = 42.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = {
                                    currentOnBringToFront()
                                    onTogglePaused()
                                },
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(32.dp)
                                    .testTag("photos_pause_resume_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (photosState.isPaused) {
                                            Icons.Rounded.PlayArrow
                                        } else {
                                            Icons.Rounded.Pause
                                        },
                                        contentDescription = stringResource(
                                            if (photosState.isPaused) R.string.photos_resume_cd
                                            else R.string.photos_pause_cd
                                        ),
                                        tint = if (photosState.isPaused) {
                                            MaterialTheme.colorScheme.secondary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    currentOnBringToFront()
                                    onNextPhoto()
                                },
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(32.dp)
                                    .testTag("photos_next_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = stringResource(R.string.photos_next_cd),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = padH, end = padH, top = topPad, bottom = padV),
                    verticalArrangement = Arrangement.spacedBy((6f * scale).dp)
                ) {
                    AnimatedVisibility(
                        visible = showOptions && !isMoving && !isResizing,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        headerBar(false)
                    }

                    // Content Stage (Config / Importing / Empty)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                effectiveInnerSurfaceColor(
                                    baseColor = MaterialTheme.colorScheme.surfaceVariant,
                                    cardOpacity = cardOpacity,
                                    minAlpha = 0.14f
                                )
                            )
                    ) {
                        if (showConfigPanel) {
                            PhotoIntervalConfigPanel(
                                currentIntervalSeconds = photosState.intervalSeconds,
                                photoCount = totalCount,
                                onSelectIntervalSeconds = { sec ->
                                    onSetIntervalSeconds(sec)
                                },
                                onPickPhotos = { launchPhotoPicker() },
                                onRemoveCurrentPhoto = onRemoveCurrentPhoto,
                                onClearAllPhotos = onClearAllPhotos,
                                onClose = {
                                    focusManager.clearFocus()
                                    showConfigPanel = false
                                }
                            )
                        } else if (photosState.isImporting) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoLibrary,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size((24f * scale).dp.coerceAtLeast(20.dp))
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.photos_empty_title),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = (12.5f * scale).sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(R.string.photos_empty_desc),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = (10.5f * scale).sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                FilledTonalButton(
                                    onClick = { launchPhotoPicker() },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("photos_empty_pick_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AddPhotoAlternate,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.photos_add_button),
                                        fontSize = 12.sp
                                    )
                                }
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
                    onClick = { onToggleMaximize(false) },
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                        .testTag("photos_restore_size_chip")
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

            // Corner Resize Grip (only visible while long-press options or resize is active)
            if (showOptions || isResizing) {
                val resizeDesc = stringResource(R.string.photos_resize_cd)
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
                        .testTag("photos_resize_handle"),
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
private fun PhotoIntervalConfigPanel(
    currentIntervalSeconds: Int,
    photoCount: Int,
    onSelectIntervalSeconds: (Int) -> Unit,
    onPickPhotos: () -> Unit,
    onRemoveCurrentPhoto: () -> Unit,
    onClearAllPhotos: () -> Unit,
    onClose: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    var useMinutes by remember(currentIntervalSeconds) {
        mutableStateOf(currentIntervalSeconds >= 60 && currentIntervalSeconds % 60 == 0)
    }
    var customInput by remember(currentIntervalSeconds, useMinutes) {
        mutableStateOf(
            if (useMinutes) (currentIntervalSeconds / 60).toString()
            else currentIntervalSeconds.toString()
        )
    }

    fun applyCustomInput() {
        val raw = customInput.trim().toIntOrNull() ?: return
        val totalSeconds = if (useMinutes) raw * 60 else raw
        onSelectIntervalSeconds(PhotoRepository.clampIntervalSeconds(totalSeconds))
        focusManager.clearFocus()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(10.dp)
            .testTag("photos_config_panel"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.photos_interval_title),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(28.dp)
                    .testTag("photos_config_close")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.back_cd),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Quick preset pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PhotoRepository.PRESET_INTERVALS_SECONDS.forEach { presetSec ->
                val selected = currentIntervalSeconds == presetSec
                Surface(
                    onClick = { onSelectIntervalSeconds(presetSec) },
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("photos_preset_$presetSec")
                ) {
                    Text(
                        text = PhotoRepository.formatIntervalLabel(presetSec),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Stepper + Custom user-assigned numeric interval + sec/min toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                onClick = {
                    val step = if (currentIntervalSeconds <= 15) 1 else if (currentIntervalSeconds <= 60) 5 else 30
                    onSelectIntervalSeconds(PhotoRepository.clampIntervalSeconds(currentIntervalSeconds - step))
                },
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(34.dp)
                    .testTag("photos_interval_minus")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = stringResource(R.string.photos_step_down_cd),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (customInput.isEmpty()) {
                        Text(
                            text = stringResource(R.string.photos_interval_custom_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    BasicTextField(
                        value = customInput,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(4)
                            customInput = digits
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { applyCustomInput() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("photos_interval_input")
                    )
                }
            }

            Surface(
                onClick = { useMinutes = !useMinutes },
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("photos_interval_unit_toggle")
            ) {
                Text(
                    text = stringResource(
                        if (useMinutes) R.string.photos_min_unit else R.string.photos_sec_unit
                    ),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                )
            }

            Surface(
                onClick = {
                    val step = if (currentIntervalSeconds < 15) 1 else if (currentIntervalSeconds < 60) 5 else 30
                    onSelectIntervalSeconds(PhotoRepository.clampIntervalSeconds(currentIntervalSeconds + step))
                },
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(34.dp)
                    .testTag("photos_interval_plus")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.photos_step_up_cd),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Surface(
                onClick = { applyCustomInput() },
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("photos_interval_apply")
            ) {
                Text(
                    text = stringResource(R.string.photos_interval_apply),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }

        // Photo actions row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onPickPhotos,
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("photos_panel_pick_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AddPhotoAlternate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = stringResource(R.string.photos_add_button),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            if (photoCount > 0) {
                Surface(
                    onClick = onRemoveCurrentPhoto,
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("photos_remove_current_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.photos_delete_current_cd),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = stringResource(R.string.photos_delete_current_cd),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (photoCount > 1) {
                Surface(
                    onClick = onClearAllPhotos,
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("photos_clear_all_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = stringResource(R.string.photos_clear_all),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = stringResource(R.string.photos_clear_all),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
