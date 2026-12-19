package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.launcher.OfflinePackStatus
import com.example.launcher.VoiceAssistantUiState
import com.example.launcher.VoiceChatEntry
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun VoiceAssistantOverlay(
    state: VoiceAssistantUiState,
    onDismiss: () -> Unit,
    onToggleMic: () -> Unit,
    onSubmitText: (String) -> Unit,
    onToggleTts: () -> Unit,
    onSetAssistantName: (String) -> Unit = {},
    onSetWakeWordEnabled: (Boolean) -> Unit = {},
    onSetOfflineOnly: (Boolean) -> Unit = {},
    onDownloadSpanishPack: () -> Unit = {},
    onInstallSpanishTts: () -> Unit = {},
    onClearHistory: () -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by remember { mutableStateOf("") }
    var showVoiceConfig by remember { mutableStateOf(false) }
    var nameDraft by remember(state.assistantName) { mutableStateOf(state.assistantName) }
    val listState = rememberLazyListState()

    val quickChips = listOf(
        stringResource(R.string.voice_ai_chip_neon_green),
        stringResource(R.string.voice_ai_chip_next_song),
        stringResource(R.string.voice_ai_chip_weather),
        stringResource(R.string.voice_ai_chip_maps),
        stringResource(R.string.voice_ai_chip_eq_rock),
        stringResource(R.string.voice_ai_chip_reset_trip)
    )

    LaunchedEffect(state.history.size, state.isThinking) {
        if (state.history.isNotEmpty()) {
            listState.animateScrollToItem(state.history.lastIndex)
        }
    }

    val statusText = when {
        state.isListening -> stringResource(R.string.voice_ai_status_listening)
        state.isThinking -> stringResource(R.string.voice_ai_status_thinking)
        state.isSpeaking -> stringResource(R.string.voice_ai_status_speaking)
        state.isWakeWordActive -> stringResource(R.string.voice_ai_wake_active_badge, state.assistantName)
        else -> stringResource(R.string.voice_ai_status_ready)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.58f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .testTag("voice_ai_backdrop"),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
            tonalElevation = 8.dp,
            border = BorderStroke(
                width = 1.2.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                    )
                )
            ),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("voice_ai_panel")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header with glowing orb + title + status + quick controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    VoiceOrbVisual(
                        isActive = state.isListening || state.isThinking || state.isSpeaking,
                        rmsLevel = state.rmsDb,
                        modifier = Modifier.size(44.dp)
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.assistantName.equals("Velo", ignoreCase = true)) {
                                stringResource(R.string.voice_ai_title)
                            } else {
                                state.assistantName
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (state.isListening || state.isThinking || state.isSpeaking || state.isWakeWordActive) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.88f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1
                        )
                    }

                    IconButton(
                        onClick = { showVoiceConfig = !showVoiceConfig },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("voice_ai_settings_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = stringResource(R.string.voice_ai_settings_toggle_cd),
                            tint = if (showVoiceConfig || state.wakeWordEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    IconButton(
                        onClick = onToggleTts,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("voice_ai_tts_toggle")
                    ) {
                        Icon(
                            imageVector = if (state.ttsEnabled) {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            },
                            contentDescription = stringResource(
                                if (state.ttsEnabled) R.string.voice_ai_tts_on_cd
                                else R.string.voice_ai_tts_off_cd
                            ),
                            tint = if (state.ttsEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    if (state.history.isNotEmpty()) {
                        IconButton(
                            onClick = onClearHistory,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("voice_ai_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.voice_ai_clear_cd),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("voice_ai_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.voice_ai_close_cd),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Inline custom name & hands-free wake word configuration
                AnimatedVisibility(visible = showVoiceConfig) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voice_ai_config_panel")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = nameDraft,
                                    onValueChange = { if (it.length <= 24) nameDraft = it },
                                    singleLine = true,
                                    label = { Text(stringResource(R.string.voice_ai_name_title)) },
                                    placeholder = { Text(stringResource(R.string.voice_ai_name_hint)) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("voice_ai_name_input")
                                )
                                Button(
                                    onClick = { onSetAssistantName(nameDraft) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("voice_ai_name_save_button")
                                ) {
                                    Text(stringResource(R.string.voice_ai_name_save))
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = stringResource(R.string.voice_ai_wake_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.voice_ai_wake_desc,
                                            state.assistantName
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = state.wakeWordEnabled,
                                    onCheckedChange = onSetWakeWordEnabled,
                                    modifier = Modifier.testTag("voice_ai_wake_switch")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = stringResource(R.string.voice_ai_offline_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.voice_ai_offline_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = state.offlineOnly,
                                    onCheckedChange = onSetOfflineOnly,
                                    modifier = Modifier.testTag("voice_ai_offline_switch")
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                            val packs = state.spanishPacks
                            val sttReady = packs.sttStatus == OfflinePackStatus.INSTALLED
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.voice_ai_pack_title),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val hintText = when {
                                        packs.sttStatus == OfflinePackStatus.DOWNLOADING -> {
                                            val pct = packs.sttDownloadPercent
                                            if (pct != null) stringResource(R.string.voice_ai_pack_downloading_pct, pct)
                                            else stringResource(R.string.voice_ai_pack_downloading)
                                        }
                                        sttReady && packs.ttsInstalled ->
                                            stringResource(R.string.voice_ai_pack_installed)
                                        !sttReady ->
                                            stringResource(R.string.voice_ai_pack_missing)
                                        else ->
                                            stringResource(R.string.voice_ai_tts_pack_missing)
                                    }
                                    Text(
                                        text = hintText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2
                                    )
                                }
                                when {
                                    packs.sttStatus == OfflinePackStatus.DOWNLOADING -> {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    !sttReady -> {
                                        FilledTonalButton(
                                            onClick = onDownloadSpanishPack,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("overlay_btn_download_spanish_pack")
                                        ) {
                                            Text(
                                                text = stringResource(R.string.voice_ai_pack_download_button),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    !packs.ttsInstalled -> {
                                        FilledTonalButton(
                                            onClick = onInstallSpanishTts,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("overlay_btn_install_spanish_tts")
                                        ) {
                                            Text(
                                                text = stringResource(R.string.voice_ai_tts_pack_button),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    else -> {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = stringResource(R.string.voice_ai_pack_installed),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Audio-reactive waveform while listening / thinking / speaking
                AnimatedVisibility(
                    visible = state.isListening || state.isThinking || state.isSpeaking,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VoiceWaveformBar(
                            isListening = state.isListening,
                            isThinking = state.isThinking,
                            isSpeaking = state.isSpeaking,
                            rmsDb = state.rmsDb,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                        )
                        if (state.partialTranscript.isNotBlank()) {
                            Text(
                                text = "“${state.partialTranscript}”",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("voice_ai_partial_transcript")
                            )
                        }
                    }
                }

                // Error banner (real Firebase AI or microphone errors)
                AnimatedVisibility(visible = !state.errorMessage.isNullOrBlank()) {
                    val errorMsg = state.errorMessage.orEmpty()
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voice_ai_error_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = errorMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onClearError,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("voice_ai_dismiss_error")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.chat_dismiss_cd),
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Conversation feed or empty welcome state
                if (state.history.isEmpty() && !state.isThinking) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.voice_ai_empty_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.voice_ai_empty_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 190.dp)
                            .testTag("voice_ai_history_list")
                    ) {
                        items(state.history, key = { it.id }) { entry ->
                            VoiceHistoryRow(entry = entry)
                        }
                        if (state.isThinking) {
                            item(key = "thinking_row") {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(vertical = 4.dp)
                                ) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.voice_ai_status_thinking),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick voice command suggestion chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(quickChips) { suggestion ->
                        Surface(
                            onClick = { onSubmitText(suggestion) },
                            enabled = !state.isThinking,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("voice_ai_chip_${suggestion.hashCode()}")
                        ) {
                            Text(
                                text = suggestion,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                // Command input bar: big Mic button + text field + send
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = onToggleMic,
                        shape = CircleShape,
                        color = if (state.isListening) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        tonalElevation = 4.dp,
                        modifier = Modifier
                            .size(54.dp)
                            .testTag("voice_ai_mic_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (state.isListening) {
                                    Icons.Rounded.Stop
                                } else {
                                    Icons.Rounded.Mic
                                },
                                contentDescription = stringResource(
                                    if (state.isListening) R.string.voice_ai_mic_stop_cd
                                    else R.string.voice_ai_mic_start_cd
                                ),
                                tint = if (state.isListening) {
                                    MaterialTheme.colorScheme.onError
                                } else {
                                    MaterialTheme.colorScheme.onPrimary
                                },
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        singleLine = true,
                        enabled = !state.isThinking,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.voice_ai_input_hint),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                val cmd = inputText.trim()
                                if (cmd.isNotEmpty() && !state.isThinking) {
                                    inputText = ""
                                    onSubmitText(cmd)
                                }
                            }
                        ),
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("voice_ai_text_input")
                    )

                    Surface(
                        onClick = {
                            val cmd = inputText.trim()
                            if (cmd.isNotEmpty() && !state.isThinking) {
                                inputText = ""
                                onSubmitText(cmd)
                            }
                        },
                        enabled = inputText.isNotBlank() && !state.isThinking,
                        shape = CircleShape,
                        color = if (inputText.isNotBlank() && !state.isThinking) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        },
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("voice_ai_send_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = stringResource(R.string.voice_ai_send_cd),
                                tint = if (inputText.isNotBlank() && !state.isThinking) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                },
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceHistoryRow(entry: VoiceChatEntry) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // User bubble (aligned end)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = entry.userText,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }

        // Assistant reply bubble
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start
        ) {
            Surface(
                color = if (entry.isError) {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = 0.8.dp,
                    color = if (entry.isError) {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    }
                )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = entry.assistantReply,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (entry.isError) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    if (entry.executedLabels.isNotEmpty() || entry.isLocalOffline) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (entry.isLocalOffline) {
                                item(key = "local_badge") {
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.voice_ai_offline_badge),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            items(entry.executedLabels) { badge ->
                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        0.8.dp,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = badge,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1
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

@Composable
private fun VoiceOrbVisual(
    isActive: Boolean,
    rmsLevel: Float,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val infiniteTransition = rememberInfiniteTransition(label = "voice_orb_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_scale"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = (minOf(size.width, size.height) / 2f)
            val glowFactor = if (isActive) (pulse + rmsLevel * 0.25f).coerceAtMost(1.15f) else 0.78f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = if (isActive) 0.55f else 0.28f),
                        secondary.copy(alpha = if (isActive) 0.2f else 0.08f),
                        primary.copy(alpha = 0f)
                    )
                ),
                radius = radius * glowFactor
            )
            drawCircle(
                brush = Brush.linearGradient(listOf(primary, secondary)),
                radius = radius * 0.66f
            )
        }
        Icon(
            imageVector = if (isActive) Icons.Rounded.GraphicEq else Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
        )
    }
}

@Composable
private fun VoiceWaveformBar(
    isListening: Boolean,
    isThinking: Boolean,
    isSpeaking: Boolean,
    rmsDb: Float,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val infiniteTransition = rememberInfiniteTransition(label = "voice_wave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isThinking) 1300 else 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Canvas(modifier = modifier) {
        val barCount = 24
        val barGap = 4.dp.toPx()
        val totalGap = barGap * (barCount - 1)
        val barWidth = ((size.width - totalGap) / barCount).coerceAtLeast(2.dp.toPx())
        val centerY = size.height / 2f
        val maxHeight = size.height * 0.92f
        val minHeight = 4.dp.toPx()

        for (i in 0 until barCount) {
            val norm = i.toFloat() / (barCount - 1)
            val envelope = sin(norm * PI).toFloat()
            val wave = abs(sin(phase + i * 0.55f))
            val energy = when {
                isListening -> (0.28f + rmsDb * 0.72f) * wave
                isSpeaking -> 0.65f * wave
                else -> 0.35f * wave
            }
            val barH = (minHeight + (maxHeight - minHeight) * envelope * energy).coerceAtMost(maxHeight)
            val x = i * (barWidth + barGap)
            val y = centerY - barH / 2f
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(primary, secondary)),
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
