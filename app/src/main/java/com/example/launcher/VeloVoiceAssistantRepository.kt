package com.example.launcher

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "VeloVoiceAI"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class VoiceAction(
    val type: String,
    val value: String = "",
    val summary: String = ""
)

data class VoiceAssistantPlan(
    val reply: String,
    val actions: List<VoiceAction> = emptyList()
)

data class VoiceChatEntry(
    val id: Long,
    val userText: String,
    val assistantReply: String,
    val executedLabels: List<String> = emptyList(),
    val isError: Boolean = false,
    val isLocalOffline: Boolean = false
)

data class VoiceAssistantUiState(
    val isOpen: Boolean = false,
    val isListening: Boolean = false,
    val isThinking: Boolean = false,
    val isSpeaking: Boolean = false,
    val ttsEnabled: Boolean = true,
    val hasMicPermission: Boolean = false,
    val isSpeechAvailable: Boolean = true,
    val assistantName: String = WakeWordMatcher.DEFAULT_NAME,
    val wakeWordEnabled: Boolean = false,
    val isWakeWordActive: Boolean = false,
    val offlineOnly: Boolean = false,
    val spanishPacks: SpanishVoicePacksState = SpanishVoicePacksState(),
    val partialTranscript: String = "",
    val rmsDb: Float = 0f,
    val errorMessage: String? = null,
    val history: List<VoiceChatEntry> = emptyList()
)

class VeloVoiceAssistantRepository {

    private val conversationHistory = mutableListOf<Content>()

    private val assistantSchema = Schema.obj(
        properties = mapOf(
            "reply" to Schema.string(
                description = "Respuesta breve, clara y natural en español (máximo 2 oraciones, pensada para leerse en voz alta mientras el usuario conduce)."
            ),
            "actions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "type" to Schema.enumeration(
                            values = SUPPORTED_ACTION_TYPES,
                            description = "Tipo exacto de acción a ejecutar en Velo."
                        ),
                        "value" to Schema.string(
                            description = "Valor exacto para la acción (clave de tema/color/tarjeta/preset, destino del mapa, nombre de app, número entero como cadena, etc.). Usa cadena vacía si no aplica."
                        ),
                        "summary" to Schema.string(
                            description = "Etiqueta corta de confirmación en español para mostrar en un chip (ej. 'Color: Verde Neón')."
                        )
                    )
                ),
                description = "Lista de acciones a ejecutar en orden. Déjala vacía si el usuario solo hace una pregunta informativa."
            )
        )
    )

    private val systemInstructionContent: Content = content("system") {
        text(SYSTEM_PROMPT)
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = assistantSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemInstructionContent
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun interpretCommand(
        userText: String,
        dashboardContext: String,
        assistantName: String = WakeWordMatcher.DEFAULT_NAME
    ): VoiceAssistantPlan {
        val cleanName = WakeWordMatcher.sanitizeName(assistantName)
        val turnPrompt = buildString {
            append("TU NOMBRE ACTUAL ES: ").append(cleanName)
                .append(" (si el usuario pregunta cómo te llamas, responde con este nombre).\n")
            append("ESTADO ACTUAL DEL TABLERO VELO:\n")
            append(dashboardContext)
            append("\n\nORDEN O PREGUNTA DEL USUARIO:\n")
            append(userText.trim())
        }

        val rawJson = runWithFallback { model ->
            val chat = model.startChat(history = conversationHistory.toList())
            val buffer = StringBuilder()
            chat.sendMessageStream(turnPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("El asistente no devolvió respuesta.")
        }

        val plan = parsePlanJson(rawJson)

        conversationHistory.add(content("user") { text(userText.trim()) })
        conversationHistory.add(content("model") { text(plan.reply) })
        while (conversationHistory.size > MAX_HISTORY_MESSAGES) {
            conversationHistory.removeAt(0)
        }
        return plan
    }

    fun clearHistory() {
        conversationHistory.clear()
    }

    companion object {
        private const val MAX_HISTORY_MESSAGES = 12

        val SUPPORTED_ACTION_TYPES: List<String> = listOf(
            // Media & volume
            "play_pause",
            "next",
            "prev",
            "rewind_10",
            "forward_10",
            "load_lyrics",
            "open_music",
            "volume_up",
            "volume_down",
            "toggle_mute",
            // Maps & navigation
            "search_maps",
            "clear_map_route",
            "toggle_map_layer",
            "center_map",
            "open_navigation",
            // Odometer
            "reset_trip",
            "set_odometer_mode",
            "set_odometer_bg",
            // Theme & appearance
            "set_theme",
            "set_accent",
            "set_background",
            "set_visualizer",
            "set_card_opacity",
            "set_ui_scale",
            "set_clock_24h",
            "set_show_icons",
            // Cards & layout
            "show_card",
            "hide_card",
            "reset_cards",
            // Equalizer
            "set_eq_enabled",
            "set_eq_preset",
            "set_eq_bass",
            // Photos
            "next_photo",
            "toggle_photos_paused",
            "set_photo_interval",
            // Navigation & system
            "open_settings",
            "close_settings",
            "open_drawer",
            "go_home",
            "open_messages",
            "clear_notifications",
            "read_notifications",
            "search_apps",
            "launch_app",
            "launch_android_auto",
            "open_dialer",
            "open_camera",
            "open_bluetooth_settings",
            "refresh_weather"
        )

        fun parsePlanJson(rawJson: String): VoiceAssistantPlan {
            val json = JSONObject(rawJson)
            val reply = json.optString("reply").trim().ifBlank { "Listo." }
            val actionsArray = json.optJSONArray("actions")
            val actions = buildList {
                if (actionsArray != null) {
                    for (i in 0 until actionsArray.length()) {
                        val obj = actionsArray.optJSONObject(i) ?: continue
                        val type = obj.optString("type").trim()
                        if (type.isBlank()) continue
                        add(
                            VoiceAction(
                                type = type,
                                value = obj.optString("value").trim(),
                                summary = obj.optString("summary").trim()
                            )
                        )
                    }
                }
            }
            return VoiceAssistantPlan(reply = reply, actions = actions)
        }

        private const val SYSTEM_PROMPT = """
Eres Velo, el asistente automotriz de voz integrado en el autoestéreo Velo Launcher.
Tu trabajo es entender órdenes naturales en español (o inglés) para controlar TODO el tablero del autoestéreo y responder preguntas breves de conducción con el contexto actual.

REGLAS ESTRICTAS:
- Responde siempre en español natural, directo y muy breve (máximo 1 o 2 oraciones, aptas para leerse en voz alta al volante).
- Puedes incluir varias acciones en "actions" si el usuario pide varias cosas en una sola frase.
- Si el usuario solo pregunta información que ya está en el estado actual (hora, clima, velocidad, canción, batería, mensajes), responde con el dato exacto y deja "actions" vacío.
- No inventes acciones fuera del esquema. Usa exactamente los valores permitidos:

VALORES PERMITIDOS:
- set_theme: "oled", "dark", "light"
- set_accent: "normal_teal", "normal_blue", "normal_amber", "normal_emerald", "normal_crimson", "normal_violet", "normal_gold", "normal_ice", "neon_cyan", "neon_lime", "neon_magenta", "neon_orange", "neon_purple", "neon_red", "neon_blue", "neon_gold", "neon_green"
  (Si piden "verde neón" usa "neon_green". Si piden "azul neón/eléctrico" usa "neon_blue". Si piden "rojo neón" usa "neon_red". Si piden "oro/dorado neón" usa "neon_gold". Si piden "púrpura/morado neón" usa "neon_purple".)
- set_background: "theme_glow", "midnight_circuit", "carbon_amber", "aurora_drive", "minimal_horizon", "cyber_grid", "carbon_mesh"
- set_visualizer: "bars", "wave", "mirror", "led_dots", "pulse_ring"
- set_card_opacity: entero de "0" (totalmente transparente) a "100" (sólido). Nota: si dicen "transparencia 40%", opacity es "60".
- set_ui_scale: entero de "55" a "125" (100 es normal).
- set_clock_24h / set_show_icons / set_eq_enabled: "true" o "false"
- set_odometer_mode: "tech_glow" (Turbo Neón), "analog" (Analógico), "digital", "hud_arc" (Arco HUD), "minimal_split" (Minimal), "rally_twin" (Rally Doble)
- set_odometer_bg: "system", "black", "white", "midnight_blue", "graphite", "crimson", "emerald", "purple"
- show_card / hide_card: "player", "maps", "android_auto", "odometer", "notifications", "equalizer", "clock", "photos"
- set_eq_preset: "flat", "bass", "vocal", "rock", "pop", "jazz", "electronic"
- set_eq_bass: entero de "0" a "100"
- set_photo_interval: entero de segundos (mínimo "3")
- search_maps: texto del destino (ej. "gasolinera", "CDMX", "Av. Reforma 100")
- search_apps: texto de búsqueda
- launch_app: nombre exacto o paquete de la app tomada de la lista de apps instaladas en el estado actual.
- Para leer los mensajes/notificaciones recientes en voz alta, usa "read_notifications" y resume lo que aparezca en el estado actual.
"""
    }
}
