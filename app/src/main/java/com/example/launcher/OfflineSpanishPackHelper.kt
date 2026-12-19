package com.example.launcher

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.ModelDownloadListener
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import java.util.concurrent.Executors

enum class OfflinePackStatus {
    UNKNOWN,
    CHECKING,
    INSTALLED,
    AVAILABLE_TO_DOWNLOAD,
    DOWNLOADING,
    UNSUPPORTED,
    ERROR
}

data class SpanishVoicePacksState(
    val sttStatus: OfflinePackStatus = OfflinePackStatus.UNKNOWN,
    val sttDownloadPercent: Int? = null,
    val sttInstalledLocale: String? = null,
    val ttsInstalled: Boolean = false,
    val statusMessage: String? = null
)

class OfflineSpanishPackManager(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()

    private val _state = MutableStateFlow(SpanishVoicePacksState())
    val state: StateFlow<SpanishVoicePacksState> = _state.asStateFlow()

    fun checkSpanishPacks(ttsEngine: TextToSpeech?) {
        val ttsOk = isSpanishTtsAvailable(ttsEngine)
        _state.update { it.copy(ttsInstalled = ttsOk) }

        val currentStatus = _state.value.sttStatus
        if (currentStatus == OfflinePackStatus.CHECKING || currentStatus == OfflinePackStatus.DOWNLOADING) {
            return
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            _state.update {
                it.copy(
                    sttStatus = OfflinePackStatus.UNSUPPORTED,
                    statusMessage = "En Android 12 o anterior, abre los ajustes de voz para descargar Español sin conexión."
                )
            }
            return
        }

        mainHandler.post {
            val available = runCatching {
                SpeechRecognizer.isRecognitionAvailable(appContext)
            }.getOrDefault(false)
            if (!available) {
                _state.update {
                    it.copy(
                        sttStatus = OfflinePackStatus.UNSUPPORTED,
                        statusMessage = "Este dispositivo no incluye servicio de reconocimiento de voz."
                    )
                }
                return@post
            }

            _state.update { it.copy(sttStatus = OfflinePackStatus.CHECKING, statusMessage = null) }
            val recognizer = runCatching { SpeechRecognizer.createSpeechRecognizer(appContext) }
                .getOrNull() ?: run {
                _state.update { it.copy(sttStatus = OfflinePackStatus.ERROR) }
                return@post
            }

            val intent = createSpanishIntent("es-MX")
            runCatching {
                recognizer.checkRecognitionSupport(
                    intent,
                    executor,
                    object : RecognitionSupportCallback {
                        override fun onSupportResult(recognitionSupport: RecognitionSupport) {
                            val installed = recognitionSupport.installedOnDeviceLanguages
                            val pending = recognitionSupport.pendingOnDeviceLanguages
                            val supported = recognitionSupport.supportedOnDeviceLanguages
                            val installedEs = installed.firstOrNull { isSpanishTag(it) }
                            val pendingEs = pending.firstOrNull { isSpanishTag(it) }
                            val supportedEs = supported.firstOrNull { isSpanishTag(it) }

                            val nextStatus = when {
                                installedEs != null -> OfflinePackStatus.INSTALLED
                                pendingEs != null -> OfflinePackStatus.DOWNLOADING
                                supportedEs != null -> OfflinePackStatus.AVAILABLE_TO_DOWNLOAD
                                else -> OfflinePackStatus.UNSUPPORTED
                            }
                            _state.update {
                                it.copy(
                                    sttStatus = nextStatus,
                                    sttInstalledLocale = installedEs ?: supportedEs,
                                    sttDownloadPercent = if (nextStatus == OfflinePackStatus.INSTALLED) 100 else it.sttDownloadPercent,
                                    statusMessage = when (nextStatus) {
                                        OfflinePackStatus.INSTALLED -> "Español sin conexión listo (${installedEs})."
                                        OfflinePackStatus.AVAILABLE_TO_DOWNLOAD -> "Paquete español disponible para descargar."
                                        OfflinePackStatus.DOWNLOADING -> "Descarga del paquete español en curso…"
                                        else -> "El motor de voz actual no reporta paquete español sin conexión."
                                    }
                                )
                            }
                            mainHandler.post { runCatching { recognizer.destroy() } }
                        }

                        override fun onError(error: Int) {
                            _state.update {
                                it.copy(
                                    sttStatus = OfflinePackStatus.UNSUPPORTED,
                                    statusMessage = "No se pudo consultar el paquete sin conexión (código $error)."
                                )
                            }
                            mainHandler.post { runCatching { recognizer.destroy() } }
                        }
                    }
                )
            }.onFailure {
                _state.update { it.copy(sttStatus = OfflinePackStatus.UNSUPPORTED) }
                runCatching { recognizer.destroy() }
            }
        }
    }

    fun downloadSpanishSttPack() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            openVoiceInputSettings()
            return
        }

        mainHandler.post {
            val recognizer = runCatching { SpeechRecognizer.createSpeechRecognizer(appContext) }
                .getOrNull() ?: run {
                openVoiceInputSettings()
                return@post
            }

            val tag = _state.value.sttInstalledLocale?.takeIf { isSpanishTag(it) } ?: "es-MX"
            val intent = createSpanishIntent(tag)
            _state.update {
                it.copy(
                    sttStatus = OfflinePackStatus.DOWNLOADING,
                    sttDownloadPercent = 0,
                    statusMessage = "Solicitando descarga de $tag…"
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                runCatching {
                    recognizer.triggerModelDownload(
                        intent,
                        executor,
                        object : ModelDownloadListener {
                            override fun onProgress(completedPercent: Int) {
                                _state.update {
                                    it.copy(
                                        sttStatus = OfflinePackStatus.DOWNLOADING,
                                        sttDownloadPercent = completedPercent.coerceIn(0, 100),
                                        statusMessage = "Descargando español: $completedPercent%"
                                    )
                                }
                            }

                            override fun onSuccess() {
                                _state.update {
                                    it.copy(
                                        sttStatus = OfflinePackStatus.INSTALLED,
                                        sttInstalledLocale = tag,
                                        sttDownloadPercent = 100,
                                        statusMessage = "Paquete español instalado para uso sin internet."
                                    )
                                }
                                mainHandler.post { runCatching { recognizer.destroy() } }
                            }

                            override fun onScheduled() {
                                _state.update {
                                    it.copy(
                                        sttStatus = OfflinePackStatus.DOWNLOADING,
                                        statusMessage = "Descarga programada por Android (se completará en segundo plano)."
                                    )
                                }
                                mainHandler.post { runCatching { recognizer.destroy() } }
                            }

                            override fun onError(error: Int) {
                                _state.update {
                                    it.copy(
                                        sttStatus = OfflinePackStatus.ERROR,
                                        statusMessage = "No se pudo descargar automáticamente (código $error). Puedes abrir ajustes de voz."
                                    )
                                }
                                mainHandler.post { runCatching { recognizer.destroy() } }
                            }
                        }
                    )
                }.onFailure {
                    runCatching { recognizer.destroy() }
                    openVoiceInputSettings()
                }
            } else {
                runCatching {
                    recognizer.triggerModelDownload(intent)
                    _state.update {
                        it.copy(
                            sttStatus = OfflinePackStatus.DOWNLOADING,
                            statusMessage = "Descarga de español iniciada en el sistema."
                        )
                    }
                }.onFailure {
                    openVoiceInputSettings()
                }
                mainHandler.postDelayed({ runCatching { recognizer.destroy() } }, 1500L)
            }
        }
    }

    fun installSpanishTtsData() {
        val intent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            appContext.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!launched) {
            openTtsSettings()
        }
    }

    fun openTtsSettings() {
        val intent = Intent("com.android.settings.TTS_SETTINGS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { appContext.startActivity(intent) }.onFailure {
            openVoiceInputSettings()
        }
    }

    fun openVoiceInputSettings() {
        val fallbackIntents = listOf(
            Intent("com.google.android.voicesearch.INSTALL_VOICE_SEARCH_DATA"),
            Intent(Settings.ACTION_INPUT_METHOD_SETTINGS),
            Intent(Settings.ACTION_LOCALE_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (intent in fallbackIntents) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val started = runCatching {
                appContext.startActivity(intent)
                true
            }.getOrDefault(false)
            if (started) return
        }
    }

    fun updateTtsAvailability(ttsEngine: TextToSpeech?) {
        _state.update { it.copy(ttsInstalled = isSpanishTtsAvailable(ttsEngine)) }
    }

    fun release() {
        executor.shutdown()
    }

    private fun isSpanishTtsAvailable(ttsEngine: TextToSpeech?): Boolean {
        val engine = ttsEngine ?: return false
        return runCatching {
            val mx = engine.isLanguageAvailable(Locale.forLanguageTag("es-MX"))
            val es = engine.isLanguageAvailable(Locale.forLanguageTag("es-ES"))
            mx >= TextToSpeech.LANG_AVAILABLE || es >= TextToSpeech.LANG_AVAILABLE
        }.getOrDefault(false)
    }

    private fun createSpanishIntent(languageTag: String): Intent =
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
        }

    private fun isSpanishTag(tag: String): Boolean {
        val lower = tag.lowercase(Locale.US)
        return lower == "es" || lower.startsWith("es-") || lower.startsWith("es_")
    }
}
