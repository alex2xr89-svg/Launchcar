package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.launcher.CarEqualizerUiState
import com.example.launcher.LyricsRepository
import com.example.launcher.LyricsUiState
import com.example.launcher.MediaPlayerUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun MusicSpectrumVisualizer(
    isPlaying: Boolean,
    equalizer: CarEqualizerUiState? = null,
    playbackSpeed: Float = 1f,
    barCount: Int = 28,
    accentPrimary: Color = MaterialTheme.colorScheme.primary,
    accentSecondary: Color = MaterialTheme.colorScheme.secondary,
    modifier: Modifier = Modifier
) {
    var phaseRad by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, playbackSpeed) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        val speedFactor = playbackSpeed.coerceIn(0.6f, 2.0f)
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dtSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    phaseRad = (phaseRad + dtSec * 4.8f * speedFactor) % (62.831853f)
                }
                lastNanos = frameNanos
            }
        }
    }

    val bassBoostFactor = remember(equalizer?.bassBoostPercent, equalizer?.isEnabled) {
        if (equalizer != null && equalizer.isEnabled) {
            1f + (equalizer.bassBoostPercent / 100f) * 0.45f
        } else {
            1f
        }
    }
    val eqBands = equalizer?.bandLevelsMb
    val eqMin = equalizer?.minLevelMb ?: -1500
    val eqMax = equalizer?.maxLevelMb ?: 1500
    val eqSpan = (eqMax - eqMin).coerceAtLeast(1)
    val eqEnabled = equalizer?.isEnabled == true

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .testTag("music_spectrum_visualizer")
    ) {
        val count = barCount.coerceAtLeast(8)
        val totalW = size.width
        val totalH = size.height
        if (totalW <= 1f || totalH <= 1f) return@Canvas

        val slotW = totalW / count
        val barW = (slotW * 0.62f).coerceAtLeast(2.5.dp.toPx())
        val radius = CornerRadius(barW / 2f, barW / 2f)

        for (i in 0 until count) {
            val normPos = i.toFloat() / (count - 1).coerceAtLeast(1)
            val eqGain = if (eqEnabled && !eqBands.isNullOrEmpty()) {
                val bandIdx = ((normPos * eqBands.size).toInt()).coerceIn(0, eqBands.lastIndex)
                val bandFrac = ((eqBands[bandIdx] - eqMin).toFloat() / eqSpan).coerceIn(0f, 1f)
                0.72f + bandFrac * 0.56f
            } else {
                1f
            }
            val lowFreqWeight = if (i < count / 3) bassBoostFactor else 1f

            val heightFraction = if (isPlaying) {
                val wave1 = sin(phaseRad * 1.45f + i * 0.52f)
                val wave2 = sin(phaseRad * 2.75f - i * 0.87f) * 0.55f
                val wave3 = sin(phaseRad * 4.10f + i * 1.31f) * 0.30f
                val raw = abs(wave1 + wave2 + wave3) / 1.85f
                val envelope = 0.22f + raw * 0.78f * eqGain * lowFreqWeight
                envelope.coerceIn(0.16f, 1f)
            } else {
                // Calm subtle resting baseline when paused
                (0.14f + 0.08f * abs(sin(i * 0.7f))).coerceIn(0.12f, 0.26f)
            }

            val barH = (totalH * heightFraction).coerceAtLeast(4.dp.toPx())
            val x = i * slotW + (slotW - barW) * 0.5f
            val top = totalH - barH

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        accentSecondary.copy(alpha = if (isPlaying) 0.95f else 0.45f),
                        accentPrimary.copy(alpha = if (isPlaying) 0.92f else 0.40f)
                    ),
                    startY = top,
                    endY = totalH
                ),
                topLeft = Offset(x, top),
                size = Size(barW, barH),
                cornerRadius = radius
            )
        }
    }
}

@Composable
fun LyricsPanel(
    lyricsState: LyricsUiState,
    media: MediaPlayerUiState,
    isPlaying: Boolean,
    isMaximized: Boolean,
    equalizer: CarEqualizerUiState? = null,
    onGrantNotificationAccess: () -> Unit,
    onOpenMusicApp: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeLineIndex by remember(lyricsState) { mutableIntStateOf(0) }
    var fallbackStepIndex by remember(lyricsState) { mutableIntStateOf(0) }

    LaunchedEffect(
        isMaximized,
        isPlaying,
        lyricsState,
        media.positionMs,
        media.lastPositionUpdateTimeMs,
        media.playbackSpeed,
        media.durationMs,
        fallbackStepIndex
    ) {
        if (isMaximized && lyricsState is LyricsUiState.Available && lyricsState.lines.isNotEmpty()) {
            while (isActive) {
                val pos = media.currentEstimatedPositionMs()
                val nextIndex = LyricsRepository.resolveSingleLineIndex(
                    lines = lyricsState.lines,
                    isSynced = lyricsState.isSynced,
                    positionMs = pos,
                    durationMs = media.durationMs,
                    fallbackStepIndex = fallbackStepIndex
                )
                if (nextIndex >= 0 && nextIndex != activeLineIndex) {
                    activeLineIndex = nextIndex
                }
                if (!isPlaying) break
                if (!lyricsState.isSynced && media.durationMs <= 0L && lyricsState.lines.size > 1) {
                    delay(4_000L)
                    fallbackStepIndex = (fallbackStepIndex + 1) % lyricsState.lines.size
                } else {
                    delay(250L)
                }
            }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = modifier.testTag("lyrics_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LibraryMusic,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.lyrics_panel_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (lyricsState is LyricsUiState.Available && lyricsState.isSynced) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape
                        ) {
                            Text(
                                text = stringResource(R.string.lyrics_synced_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                if (media.trackTitle != null) {
                    IconButton(
                        onClick = onRetry,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("lyrics_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.lyrics_retry),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                when (lyricsState) {
                    is LyricsUiState.Loading -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 3.dp
                            )
                            Text(
                                text = stringResource(R.string.lyrics_loading),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    is LyricsUiState.Available -> {
                        val safeIndex = activeLineIndex.coerceIn(0, lyricsState.lines.lastIndex.coerceAtLeast(0))
                        val currentText = lyricsState.lines.getOrNull(safeIndex)?.text.orEmpty()
                        val isIntroPending = lyricsState.isSynced &&
                            LyricsRepository.findActiveLineIndex(
                                lyricsState.lines,
                                media.currentEstimatedPositionMs()
                            ) < 0
                        val canTapAdvance = !lyricsState.isSynced &&
                            media.durationMs <= 0L &&
                            lyricsState.lines.size > 1

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (canTapAdvance) {
                                        Modifier.clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            fallbackStepIndex =
                                                (fallbackStepIndex + 1) % lyricsState.lines.size
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                                .testTag("lyrics_scroll_list"),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            BoxWithConstraints(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                val panelMaxW = maxWidth
                                val panelMaxH = maxHeight
                                // Fixed, uniform font family, size and heavy weight across all lyric lines
                                val uniformFontSp = remember(panelMaxW, panelMaxH) {
                                    minOf(panelMaxW.value * 0.088f, panelMaxH.value * 0.25f)
                                        .coerceIn(22f, 34f)
                                }
                                val uniformLyricStyle = remember(uniformFontSp) {
                                    TextStyle(
                                        fontFamily = FontFamily.SansSerif,
                                        fontWeight = FontWeight.Black,
                                        fontSize = uniformFontSp.sp,
                                        lineHeight = (uniformFontSp * 1.18f).sp,
                                        letterSpacing = (-0.2).sp
                                    )
                                }

                                AnimatedContent(
                                    targetState = currentText,
                                    transitionSpec = {
                                        (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 4 })
                                            .togetherWith(
                                                fadeOut(tween(160)) + slideOutVertically(tween(160)) { -it / 4 }
                                            )
                                    },
                                    label = "single_line_lyric",
                                    modifier = Modifier.fillMaxWidth()
                                ) { lineText ->
                                    Text(
                                        text = lineText,
                                        style = uniformLyricStyle,
                                        color = if (isIntroPending) {
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                        textAlign = TextAlign.Center,
                                        maxLines = 3,
                                        softWrap = true,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp)
                                            .testTag("lyrics_single_line")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            MusicSpectrumVisualizer(
                                isPlaying = isPlaying,
                                equalizer = equalizer,
                                playbackSpeed = media.playbackSpeed,
                                barCount = 30,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .padding(horizontal = 6.dp)
                            )
                        }
                    }

                    is LyricsUiState.NotFound,
                    is LyricsUiState.Error -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MusicNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = if (lyricsState is LyricsUiState.Error) {
                                        stringResource(R.string.lyrics_error)
                                    } else {
                                        stringResource(R.string.lyrics_not_found)
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                FilledTonalButton(
                                    onClick = onRetry,
                                    modifier = Modifier.testTag("lyrics_retry_button")
                                ) {
                                    Text(text = stringResource(R.string.lyrics_retry))
                                }
                            }
                            MusicSpectrumVisualizer(
                                isPlaying = isPlaying,
                                equalizer = equalizer,
                                playbackSpeed = media.playbackSpeed,
                                barCount = 28,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(30.dp)
                            )
                        }
                    }

                    is LyricsUiState.Idle -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MusicNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = stringResource(R.string.lyrics_empty_no_track),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                if (!media.hasNotificationAccess) {
                                    FilledTonalButton(
                                        onClick = onGrantNotificationAccess,
                                        modifier = Modifier.testTag("lyrics_grant_access_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Link,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text(text = stringResource(R.string.bt_grant_access))
                                    }
                                } else {
                                    FilledTonalButton(
                                        onClick = onOpenMusicApp,
                                        modifier = Modifier.testTag("lyrics_open_music_button")
                                    ) {
                                        Text(text = stringResource(R.string.bt_open_music))
                                    }
                                }
                            }
                            MusicSpectrumVisualizer(
                                isPlaying = isPlaying,
                                equalizer = equalizer,
                                playbackSpeed = media.playbackSpeed,
                                barCount = 28,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(28.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
