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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.ui.theme.MusicVisualizerStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun MusicSpectrumVisualizer(
    isPlaying: Boolean,
    style: MusicVisualizerStyle = MusicVisualizerStyle.BARS,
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
            .testTag("music_spectrum_visualizer_${style.storageKey}")
    ) {
        val count = barCount.coerceAtLeast(8)
        val totalW = size.width
        val totalH = size.height
        if (totalW <= 1f || totalH <= 1f) return@Canvas

        fun sampleLevel(index: Int, total: Int): Float {
            val normPos = index.toFloat() / (total - 1).coerceAtLeast(1)
            val eqGain = if (eqEnabled && !eqBands.isNullOrEmpty()) {
                val bandIdx = ((normPos * eqBands.size).toInt()).coerceIn(0, eqBands.lastIndex)
                val bandFrac = ((eqBands[bandIdx] - eqMin).toFloat() / eqSpan).coerceIn(0f, 1f)
                0.72f + bandFrac * 0.56f
            } else {
                1f
            }
            val lowFreqWeight = if (index < total / 3) bassBoostFactor else 1f
            return if (isPlaying) {
                val wave1 = sin(phaseRad * 1.45f + index * 0.52f)
                val wave2 = sin(phaseRad * 2.75f - index * 0.87f) * 0.55f
                val wave3 = sin(phaseRad * 4.10f + index * 1.31f) * 0.30f
                val raw = abs(wave1 + wave2 + wave3) / 1.85f
                (0.22f + raw * 0.78f * eqGain * lowFreqWeight).coerceIn(0.16f, 1f)
            } else {
                (0.14f + 0.08f * abs(sin(index * 0.7f))).coerceIn(0.12f, 0.26f)
            }
        }

        when (style) {
            MusicVisualizerStyle.BARS -> {
                val slotW = totalW / count
                val barW = (slotW * 0.62f).coerceAtLeast(2.5.dp.toPx())
                val radius = CornerRadius(barW / 2f, barW / 2f)
                for (i in 0 until count) {
                    val heightFraction = sampleLevel(i, count)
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

            MusicVisualizerStyle.WAVE -> {
                val samples = (count * 2).coerceAtLeast(36)
                val midY = totalH * 0.54f
                val wavePath = Path()
                val fillPath = Path()
                val ampScale = if (isPlaying) totalH * 0.42f * bassBoostFactor.coerceAtMost(1.25f) else totalH * 0.12f
                for (i in 0..samples) {
                    val norm = i.toFloat() / samples
                    val x = norm * totalW
                    val envelope = sin(norm * PI).toFloat().coerceIn(0.18f, 1f)
                    val yOffset = if (isPlaying) {
                        val s1 = sin(phaseRad * 1.9f + norm * 14f)
                        val s2 = cos(phaseRad * 3.1f - norm * 23f) * 0.48f
                        (s1 + s2) / 1.48f * ampScale * envelope
                    } else {
                        sin(norm * 10f) * ampScale * 0.5f
                    }
                    val y = (midY + yOffset).coerceIn(2.dp.toPx(), totalH - 2.dp.toPx())
                    if (i == 0) {
                        wavePath.moveTo(x, y)
                        fillPath.moveTo(x, totalH)
                        fillPath.lineTo(x, y)
                    } else {
                        wavePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                }
                fillPath.lineTo(totalW, totalH)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            accentPrimary.copy(alpha = if (isPlaying) 0.34f else 0.14f),
                            accentSecondary.copy(alpha = 0.02f)
                        )
                    )
                )
                if (isPlaying) {
                    drawPath(
                        path = wavePath,
                        color = accentPrimary.copy(alpha = 0.28f),
                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
                drawPath(
                    path = wavePath,
                    brush = Brush.horizontalGradient(listOf(accentPrimary, accentSecondary, accentPrimary)),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            MusicVisualizerStyle.MIRROR -> {
                val slotW = totalW / count
                val barW = (slotW * 0.58f).coerceAtLeast(2.5.dp.toPx())
                val radius = CornerRadius(barW / 2f, barW / 2f)
                val centerY = totalH / 2f
                for (i in 0 until count) {
                    val level = sampleLevel(i, count)
                    val barH = (totalH * level).coerceAtLeast(4.dp.toPx())
                    val x = i * slotW + (slotW - barW) * 0.5f
                    val top = (centerY - barH / 2f).coerceAtLeast(0f)
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                accentSecondary.copy(alpha = if (isPlaying) 0.95f else 0.42f),
                                accentPrimary.copy(alpha = if (isPlaying) 0.98f else 0.48f),
                                accentSecondary.copy(alpha = if (isPlaying) 0.95f else 0.42f)
                            ),
                            startY = top,
                            endY = top + barH
                        ),
                        topLeft = Offset(x, top),
                        size = Size(barW, barH),
                        cornerRadius = radius
                    )
                }
            }

            MusicVisualizerStyle.LED_DOTS -> {
                val cols = count.coerceAtMost(24)
                val rows = 6
                val slotW = totalW / cols
                val slotH = totalH / rows
                val dotW = (slotW * 0.66f).coerceAtLeast(2.5.dp.toPx())
                val dotH = (slotH * 0.66f).coerceAtLeast(2.dp.toPx())
                val dotRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())

                for (c in 0 until cols) {
                    val level = sampleLevel(c, cols)
                    val activeRows = (level * rows).roundToInt().coerceIn(1, rows)
                    val x = c * slotW + (slotW - dotW) * 0.5f
                    for (r in 0 until rows) {
                        val lit = r < activeRows
                        val rowFromTop = rows - 1 - r
                        val y = rowFromTop * slotH + (slotH - dotH) * 0.5f
                        val isPeak = r >= rows - 2
                        val dotColor = when {
                            !lit -> accentPrimary.copy(alpha = 0.12f)
                            isPeak -> accentSecondary.copy(alpha = if (isPlaying) 0.98f else 0.45f)
                            else -> accentPrimary.copy(alpha = if (isPlaying) 0.92f else 0.42f)
                        }
                        drawRoundRect(
                            color = dotColor,
                            topLeft = Offset(x, y),
                            size = Size(dotW, dotH),
                            cornerRadius = dotRadius
                        )
                    }
                }
            }

            MusicVisualizerStyle.PULSE_RING -> {
                val centerX = totalW / 2f
                val centerY = totalH / 2f
                val bassImpulse = if (isPlaying) {
                    val s = abs(sin(phaseRad * 1.65f))
                    (0.32f + 0.68f * s * bassBoostFactor).coerceIn(0.25f, 1f)
                } else {
                    0.22f
                }

                // Symmetric radiating wings + central bass halo
                val halfWings = (count / 2).coerceAtLeast(8)
                val wingSpan = (totalW - 28.dp.toPx()).coerceAtLeast(24f) / 2f
                val slotW = wingSpan / halfWings
                val barW = (slotW * 0.58f).coerceAtLeast(2.dp.toPx())
                val radius = CornerRadius(barW / 2f, barW / 2f)

                for (i in 0 until halfWings) {
                    val distFrac = i.toFloat() / (halfWings - 1).coerceAtLeast(1)
                    val level = (sampleLevel(i, halfWings) * (1f - distFrac * 0.35f)).coerceIn(0.14f, 1f)
                    val barH = (totalH * level).coerceAtLeast(4.dp.toPx())
                    val top = (centerY - barH / 2f).coerceAtLeast(0f)
                    val rightX = centerX + 12.dp.toPx() + i * slotW
                    val leftX = centerX - 12.dp.toPx() - i * slotW - barW
                    val barColor = if (i % 2 == 0) accentPrimary else accentSecondary
                    val alpha = if (isPlaying) 0.90f - distFrac * 0.25f else 0.38f

                    drawRoundRect(
                        color = barColor.copy(alpha = alpha),
                        topLeft = Offset(rightX, top),
                        size = Size(barW, barH),
                        cornerRadius = radius
                    )
                    drawRoundRect(
                        color = barColor.copy(alpha = alpha),
                        topLeft = Offset(leftX, top),
                        size = Size(barW, barH),
                        cornerRadius = radius
                    )
                }

                val coreRadius = (minOf(totalH, 48.dp.toPx()) * 0.42f * (0.65f + 0.35f * bassImpulse))
                    .coerceAtLeast(5.dp.toPx())
                drawCircle(
                    color = accentSecondary.copy(alpha = if (isPlaying) 0.28f else 0.14f),
                    radius = coreRadius * 1.45f,
                    center = Offset(centerX, centerY)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentSecondary, accentPrimary),
                        center = Offset(centerX, centerY),
                        radius = coreRadius
                    ),
                    radius = coreRadius,
                    center = Offset(centerX, centerY)
                )
            }
        }
    }
}

@Composable
fun LyricsPanel(
    lyricsState: LyricsUiState,
    media: MediaPlayerUiState,
    isPlaying: Boolean,
    isMaximized: Boolean,
    visualizerStyle: MusicVisualizerStyle = MusicVisualizerStyle.BARS,
    equalizer: CarEqualizerUiState? = null,
    onGrantNotificationAccess: () -> Unit,
    onOpenMusicApp: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lyricsTrackKey = (lyricsState as? LyricsUiState.Available)?.trackKey
    var activeLineIndex by remember(lyricsTrackKey) { mutableIntStateOf(0) }
    var fallbackStepIndex by remember(lyricsTrackKey) { mutableIntStateOf(0) }

    LaunchedEffect(
        isMaximized,
        isPlaying,
        lyricsTrackKey,
        (lyricsState as? LyricsUiState.Available)?.lines?.size,
        (lyricsState as? LyricsUiState.Available)?.isSynced,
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
                        color = MaterialTheme.colorScheme.primary,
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
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                            )
                        }
                    }

                    is LyricsUiState.Available -> {
                        val safeIndex = activeLineIndex.coerceIn(0, lyricsState.lines.lastIndex.coerceAtLeast(0))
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
                                val uniformFontSp = remember(panelMaxW, panelMaxH) {
                                    minOf(panelMaxW.value * 0.084f, panelMaxH.value * 0.21f)
                                        .coerceIn(20f, 32f)
                                }
                                val translationFontSp = remember(uniformFontSp) {
                                    (uniformFontSp * 0.64f).coerceIn(13f, 22f)
                                }
                                val uniformLyricStyle = remember(uniformFontSp) {
                                    TextStyle(
                                        fontFamily = FontFamily.SansSerif,
                                        fontWeight = FontWeight.Black,
                                        fontSize = uniformFontSp.sp,
                                        lineHeight = (uniformFontSp * 1.16f).sp,
                                        letterSpacing = (-0.2).sp
                                    )
                                }
                                val translatedLyricStyle = remember(translationFontSp) {
                                    TextStyle(
                                        fontFamily = FontFamily.SansSerif,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = translationFontSp.sp,
                                        lineHeight = (translationFontSp * 1.22f).sp,
                                        shadow = Shadow(
                                            color = Color.Black.copy(alpha = 0.55f),
                                            offset = Offset(0f, 1.5f),
                                            blurRadius = 6f
                                        )
                                    )
                                }

                                AnimatedContent(
                                    targetState = safeIndex,
                                    transitionSpec = {
                                        (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 4 })
                                            .togetherWith(
                                                fadeOut(tween(160)) + slideOutVertically(tween(160)) { -it / 4 }
                                            )
                                    },
                                    label = "single_line_lyric",
                                    modifier = Modifier.fillMaxWidth()
                                ) { lineIdx ->
                                    val lineText = lyricsState.lines.getOrNull(lineIdx)?.text.orEmpty()
                                    val translatedText = if (!lyricsState.isAlreadySpanish) {
                                        lyricsState.translatedLines.getOrNull(lineIdx).orEmpty().trim()
                                    } else {
                                        ""
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = lineText,
                                            style = uniformLyricStyle,
                                            color = if (isIntroPending) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            },
                                            textAlign = TextAlign.Center,
                                            maxLines = 3,
                                            softWrap = true,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("lyrics_single_line")
                                        )

                                        when {
                                            translatedText.isNotEmpty() -> {
                                                Text(
                                                    text = translatedText,
                                                    style = translatedLyricStyle,
                                                    color = Color.White,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 3,
                                                    softWrap = true,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("lyrics_translated_line")
                                                )
                                            }
                                            lyricsState.isTranslating -> {
                                                Text(
                                                    text = stringResource(R.string.lyrics_translating),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = Color.White.copy(alpha = 0.75f),
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("lyrics_translating_label")
                                                )
                                            }
                                            lyricsState.translationError != null -> {
                                                Text(
                                                    text = lyricsState.translationError,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.error,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("lyrics_translation_error_label")
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            MusicSpectrumVisualizer(
                                isPlaying = isPlaying,
                                style = visualizerStyle,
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
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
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
                                style = visualizerStyle,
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
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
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
                                style = visualizerStyle,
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
