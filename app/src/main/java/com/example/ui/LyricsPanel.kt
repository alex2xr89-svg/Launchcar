package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.basicMarquee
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.launcher.LyricsRepository
import com.example.launcher.LyricsUiState
import com.example.launcher.MediaPlayerUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
fun LyricsPanel(
    lyricsState: LyricsUiState,
    media: MediaPlayerUiState,
    isPlaying: Boolean,
    isMaximized: Boolean,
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
                        modifier = Modifier.testTag("lyrics_refresh_button")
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

                        BoxWithConstraints(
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
                            contentAlignment = Alignment.Center
                        ) {
                            val density = LocalDensity.current
                            val textMeasurer = rememberTextMeasurer()
                            val horizontalPadPx = with(density) { 8.dp.roundToPx() }
                            val verticalPadPx = with(density) { 6.dp.roundToPx() }
                            val availableWidthPx =
                                (constraints.maxWidth - horizontalPadPx * 2).coerceAtLeast(1)
                            val availableHeightPx =
                                (constraints.maxHeight - verticalPadPx * 2).coerceAtLeast(1)
                            val baseStyle = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold
                            )
                            val maxSp = (maxHeight.value * 0.72f).coerceIn(18f, 84f)
                            val minSp = 12f.coerceAtMost(maxSp)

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
                                val (fittedFontSp, needsMarquee) = remember(
                                    lineText,
                                    availableWidthPx,
                                    availableHeightPx,
                                    maxSp,
                                    minSp,
                                    baseStyle
                                ) {
                                    if (lineText.isBlank()) {
                                        maxSp to false
                                    } else {
                                        var low = minSp
                                        var high = maxSp
                                        var best = minSp
                                        repeat(9) {
                                            val mid = (low + high) * 0.5f
                                            val measured = textMeasurer.measure(
                                                text = lineText,
                                                style = baseStyle.copy(
                                                    fontSize = mid.sp,
                                                    lineHeight = (mid * 1.15f).sp
                                                ),
                                                softWrap = false,
                                                maxLines = 1
                                            )
                                            if (measured.size.width <= availableWidthPx &&
                                                measured.size.height <= availableHeightPx
                                            ) {
                                                best = mid
                                                low = mid
                                            } else {
                                                high = mid
                                            }
                                        }
                                        val minMeasured = textMeasurer.measure(
                                            text = lineText,
                                            style = baseStyle.copy(
                                                fontSize = minSp.sp,
                                                lineHeight = (minSp * 1.15f).sp
                                            ),
                                            softWrap = false,
                                            maxLines = 1
                                        )
                                        best to (minMeasured.size.width > availableWidthPx)
                                    }
                                }

                                Text(
                                    text = lineText,
                                    style = baseStyle.copy(
                                        fontSize = fittedFontSp.sp,
                                        lineHeight = (fittedFontSp * 1.15f).sp
                                    ),
                                    color = if (isIntroPending) {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp)
                                        .then(
                                            if (needsMarquee) {
                                                Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .testTag("lyrics_single_line")
                                )
                            }
                        }
                    }

                    is LyricsUiState.NotFound,
                    is LyricsUiState.Error -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(horizontal = 16.dp)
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
                    }

                    is LyricsUiState.Idle -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(horizontal = 16.dp)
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
                    }
                }
            }
        }
    }
}
