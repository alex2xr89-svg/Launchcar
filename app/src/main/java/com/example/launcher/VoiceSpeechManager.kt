package com.example.launcher

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

data class SpeechEngineState(
    val isAvailable: Boolean = true,
    val isListening: Boolean = false,
    val isWakeWordActive: Boolean = false,
    val isSpeaking: Boolean = false,
    val partialTranscript: String = "",
    val rmsDb: Float = 0f,
    val lastError: String? = null
)

private enum class ListenMode {
    IDLE,
    ACTIVE_COMMAND,
    PASSIVE_WAKE
}

class VoiceSpeechManager(
    context: Context,
    private val onFinalTranscript: (String) -> Unit,
    private val onWakeWordDetected: (String) -> Unit = {},
    private val onTtsReady: (TextToSpeech?) -> Unit = {}
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private var listenMode: ListenMode = ListenMode.IDLE
    private var wakeName: String = WakeWordMatcher.DEFAULT_NAME
    private var wakeWordEnabled: Boolean = false
    private var preferOffline: Boolean = false
    private var isForeground: Boolean = false
    private var isThinking: Boolean = false
    private var hasMicPermission: Boolean = false
    private var wakeHandledThisCycle: Boolean = false
    private var pendingAfterSpeak: (() -> Unit)? = null

    private val restartWakeRunnable = Runnable {
        if (shouldRunPassiveWake()) {
            beginListeningInternal(ListenMode.PASSIVE_WAKE)
        }
    }

    private val _state = MutableStateFlow(
        SpeechEngineState(
            isAvailable = runCatching { SpeechRecognizer.isRecognitionAvailable(appContext) }
                .getOrDefault(false)
        )
    )
    val state: StateFlow<SpeechEngineState> = _state.asStateFlow()

    init {
        initTts()
    }

    private fun initTts() {
        runCatching {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts ?: return@TextToSpeech
                    val spanishLocale = Locale.forLanguageTag("es-MX")
                    val res = engine.setLanguage(spanishLocale)
                    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine.setLanguage(Locale.forLanguageTag("es-ES"))
                    }
                    engine.setSpeechRate(1.04f)
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _state.update { it.copy(isSpeaking = true) }
                        }

                        override fun onDone(utteranceId: String?) {
                            mainHandler.post {
                                _state.update { it.copy(isSpeaking = false) }
                                val followUp = pendingAfterSpeak
                                pendingAfterSpeak = null
                                if (followUp != null) {
                                    followUp()
                                } else {
                                    scheduleWakeRestart(400L)
                                }
                            }
                        }

                        private fun handleSpeechError() {
                            mainHandler.post {
                                _state.update { it.copy(isSpeaking = false) }
                                val followUp = pendingAfterSpeak
                                pendingAfterSpeak = null
                                if (followUp != null) {
                                    followUp()
                                } else {
                                    scheduleWakeRestart(500L)
                                }
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            handleSpeechError()
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            handleSpeechError()
                        }
                    })
                    ttsReady = true
                    mainHandler.post { onTtsReady(engine) }
                }
            }
        }
    }

    fun getTtsEngine(): TextToSpeech? = if (ttsReady) tts else null

    fun setPreferOffline(prefer: Boolean) {
        mainHandler.post {
            this.preferOffline = prefer
        }
    }

    fun configureWakeWord(
        name: String,
        enabled: Boolean,
        hasMicPermission: Boolean
    ) {
        mainHandler.post {
            this.wakeName = WakeWordMatcher.sanitizeName(name)
            this.wakeWordEnabled = enabled
            this.hasMicPermission = hasMicPermission
            if (shouldRunPassiveWake()) {
                if (listenMode == ListenMode.IDLE) {
                    beginListeningInternal(ListenMode.PASSIVE_WAKE)
                }
            } else if (listenMode == ListenMode.PASSIVE_WAKE) {
                stopInternal(clearError = false)
            }
            updateWakeActiveFlag()
        }
    }

    fun setForegroundActive(active: Boolean) {
        mainHandler.post {
            isForeground = active
            if (active) {
                if (shouldRunPassiveWake() && listenMode == ListenMode.IDLE) {
                    scheduleWakeRestart(350L)
                }
            } else {
                mainHandler.removeCallbacks(restartWakeRunnable)
                pendingAfterSpeak = null
                if (listenMode != ListenMode.IDLE) {
                    stopInternal(clearError = false)
                }
                stopSpeakingInternal()
            }
            updateWakeActiveFlag()
        }
    }

    fun setThinking(thinking: Boolean) {
        mainHandler.post {
            isThinking = thinking
            if (thinking) {
                mainHandler.removeCallbacks(restartWakeRunnable)
                if (listenMode == ListenMode.PASSIVE_WAKE) {
                    stopInternal(clearError = false)
                }
            } else if (shouldRunPassiveWake() && !_state.value.isSpeaking && listenMode == ListenMode.IDLE) {
                scheduleWakeRestart(450L)
            }
            updateWakeActiveFlag()
        }
    }

    private fun shouldRunPassiveWake(): Boolean =
        wakeWordEnabled &&
            isForeground &&
            hasMicPermission &&
            !isThinking &&
            !_state.value.isSpeaking &&
            _state.value.isAvailable

    private fun updateWakeActiveFlag() {
        val active = wakeWordEnabled && isForeground && hasMicPermission && _state.value.isAvailable
        _state.update { it.copy(isWakeWordActive = active) }
    }

    private fun scheduleWakeRestart(delayMs: Long) {
        mainHandler.removeCallbacks(restartWakeRunnable)
        if (shouldRunPassiveWake() && listenMode == ListenMode.IDLE) {
            mainHandler.postDelayed(restartWakeRunnable, delayMs)
        }
    }

    fun startListening() {
        mainHandler.post {
            mainHandler.removeCallbacks(restartWakeRunnable)
            pendingAfterSpeak = null
            stopSpeakingInternal()
            beginListeningInternal(ListenMode.ACTIVE_COMMAND)
        }
    }

    private fun beginListeningInternal(mode: ListenMode) {
        val available = runCatching {
            SpeechRecognizer.isRecognitionAvailable(appContext)
        }.getOrDefault(false)
        if (!available) {
            listenMode = ListenMode.IDLE
            _state.update {
                it.copy(
                    isAvailable = false,
                    isListening = false,
                    isWakeWordActive = false,
                    lastError = if (mode == ListenMode.ACTIVE_COMMAND) {
                        "Este dispositivo no tiene servicio de voz disponible. Puedes escribir tu orden abajo."
                    } else {
                        null
                    }
                )
            }
            return
        }

        if (speechRecognizer == null) {
            speechRecognizer = runCatching {
                SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                    setRecognitionListener(recognitionListener)
                }
            }.getOrNull()
        }
        val recognizer = speechRecognizer ?: run {
            listenMode = ListenMode.IDLE
            _state.update {
                it.copy(
                    isAvailable = false,
                    isListening = false,
                    isWakeWordActive = false,
                    lastError = if (mode == ListenMode.ACTIVE_COMMAND) {
                        "No se pudo iniciar el micrófono. Puedes escribir tu orden abajo."
                    } else {
                        null
                    }
                )
            }
            return
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-MX")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "es")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
            if (preferOffline || !LocalVoiceCommandParser.isInternetAvailable(appContext)) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
            if (mode == ListenMode.PASSIVE_WAKE) {
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
            }
        }

        listenMode = mode
        wakeHandledThisCycle = false
        _state.update {
            it.copy(
                isAvailable = true,
                isListening = mode == ListenMode.ACTIVE_COMMAND,
                partialTranscript = if (mode == ListenMode.ACTIVE_COMMAND) "" else it.partialTranscript,
                rmsDb = if (mode == ListenMode.ACTIVE_COMMAND) 0f else it.rmsDb,
                lastError = if (mode == ListenMode.ACTIVE_COMMAND) null else it.lastError
            )
        }
        updateWakeActiveFlag()
        runCatching { recognizer.cancel() }
        runCatching { recognizer.startListening(intent) }.onFailure { err ->
            listenMode = ListenMode.IDLE
            if (mode == ListenMode.ACTIVE_COMMAND) {
                _state.update {
                    it.copy(
                        isListening = false,
                        lastError = err.localizedMessage ?: "No se pudo iniciar la escucha."
                    )
                }
            } else {
                scheduleWakeRestart(1200L)
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            pendingAfterSpeak = null
            if (listenMode == ListenMode.ACTIVE_COMMAND) {
                stopInternal(clearError = false)
                scheduleWakeRestart(500L)
            }
        }
    }

    private fun stopInternal(clearError: Boolean) {
        listenMode = ListenMode.IDLE
        runCatching { speechRecognizer?.cancel() }
        _state.update {
            it.copy(
                isListening = false,
                rmsDb = 0f,
                lastError = if (clearError) null else it.lastError
            )
        }
    }

    fun speak(text: String, onComplete: (() -> Unit)? = null) {
        if (text.isBlank()) {
            onComplete?.invoke()
            return
        }
        mainHandler.post {
            mainHandler.removeCallbacks(restartWakeRunnable)
            if (listenMode == ListenMode.PASSIVE_WAKE) {
                stopInternal(clearError = false)
            }
            if (!ttsReady) {
                onComplete?.invoke()
                scheduleWakeRestart(400L)
                return@post
            }
            pendingAfterSpeak = onComplete
            val utteranceId = "velo_${System.currentTimeMillis()}"
            val result = runCatching {
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            }.getOrDefault(TextToSpeech.ERROR)
            if (result == TextToSpeech.ERROR) {
                pendingAfterSpeak = null
                onComplete?.invoke()
                scheduleWakeRestart(400L)
            }
        }
    }

    fun stopSpeaking() {
        mainHandler.post {
            pendingAfterSpeak = null
            stopSpeakingInternal()
            scheduleWakeRestart(450L)
        }
    }

    private fun stopSpeakingInternal() {
        runCatching { tts?.stop() }
        _state.update { it.copy(isSpeaking = false) }
    }

    fun clearError() {
        _state.update { it.copy(lastError = null) }
    }

    fun release() {
        mainHandler.post {
            mainHandler.removeCallbacks(restartWakeRunnable)
            pendingAfterSpeak = null
            listenMode = ListenMode.IDLE
            runCatching {
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
                speechRecognizer = null
            }
            runCatching {
                tts?.stop()
                tts?.shutdown()
                tts = null
            }
            ttsReady = false
        }
    }

    private val recognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            if (listenMode == ListenMode.ACTIVE_COMMAND) {
                _state.update { it.copy(isListening = true, lastError = null) }
            }
        }

        override fun onBeginningOfSpeech() {}

        override fun onRmsChanged(rmsdB: Float) {
            if (listenMode == ListenMode.ACTIVE_COMMAND) {
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                _state.update { it.copy(rmsDb = normalized) }
            }
        }

        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {
            if (listenMode == ListenMode.ACTIVE_COMMAND) {
                _state.update { it.copy(isListening = false, rmsDb = 0f) }
            }
        }

        override fun onError(error: Int) {
            val mode = listenMode
            listenMode = ListenMode.IDLE
            if (mode == ListenMode.PASSIVE_WAKE) {
                _state.update { it.copy(isListening = false, rmsDb = 0f) }
                when (error) {
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                        hasMicPermission = false
                        updateWakeActiveFlag()
                    }
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                    SpeechRecognizer.ERROR_CLIENT -> scheduleWakeRestart(350L)
                    else -> scheduleWakeRestart(1200L)
                }
                return
            }

            val message = when (error) {
                SpeechRecognizer.ERROR_NO_MATCH -> "No alcancé a escucharte. Intenta hablar de nuevo."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No detecté voz. Toca el micrófono para intentar otra vez."
                SpeechRecognizer.ERROR_AUDIO -> "Error al acceder al micrófono."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Necesito permiso de micrófono para escucharte."
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Sin conexión para reconocimiento de voz."
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "El micrófono está ocupado, intenta en un segundo."
                SpeechRecognizer.ERROR_CLIENT -> null
                else -> "Error de voz ($error). Puedes escribir tu orden abajo."
            }
            _state.update {
                it.copy(
                    isListening = false,
                    rmsDb = 0f,
                    lastError = message
                )
            }
            scheduleWakeRestart(900L)
        }

        override fun onResults(results: Bundle?) {
            val mode = listenMode
            listenMode = ListenMode.IDLE
            val best = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()?.trim().orEmpty()
            _state.update { it.copy(isListening = false, partialTranscript = "", rmsDb = 0f) }

            if (mode == ListenMode.PASSIVE_WAKE) {
                if (!wakeHandledThisCycle && best.isNotBlank()) {
                    when (val match = WakeWordMatcher.extractCommand(best, wakeName)) {
                        is WakeWordMatch.Matched -> {
                            wakeHandledThisCycle = true
                            onWakeWordDetected(match.command)
                            return
                        }
                        WakeWordMatch.NotMatched -> Unit
                    }
                }
                scheduleWakeRestart(350L)
                return
            }

            if (best.isNotBlank()) {
                onFinalTranscript(best)
            } else {
                scheduleWakeRestart(400L)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()?.trim().orEmpty()
            if (partial.isBlank()) return

            if (listenMode == ListenMode.ACTIVE_COMMAND) {
                _state.update { it.copy(partialTranscript = partial) }
            } else if (listenMode == ListenMode.PASSIVE_WAKE && !wakeHandledThisCycle) {
                // Fast wake-word trigger on exact bare name call only; wait for final results if a command follows
                val match = WakeWordMatcher.extractCommand(partial, wakeName)
                if (match is WakeWordMatch.Matched && match.command.isBlank()) {
                    // Only wait briefly if user keeps talking, handled cleanly onResults for commands
                    return
                }
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }
}
