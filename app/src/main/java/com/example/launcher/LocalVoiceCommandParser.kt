package com.example.launcher

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.util.Locale

/**
 * Deterministic, zero-internet Spanish voice command parser for core Velo stereo controls
 * and live dashboard questions. Returns null for open-ended queries so Gemini can handle
 * them when online.
 */
object LocalVoiceCommandParser {

    fun isInternetAvailable(context: Context): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }.getOrDefault(false)
    }

    fun parse(rawText: String, state: LauncherUiState): VoiceAssistantPlan? {
        val norm = WakeWordMatcher.normalize(rawText)
        if (norm.isBlank()) return null

        // 1. Live informational questions (answered from current dashboard telemetry)
        parseQuestion(norm, state)?.let { return it }

        val actions = mutableListOf<VoiceAction>()
        val replyParts = mutableListOf<String>()

        // 2. Navigation / maps destination commands (high priority because they carry free text)
        parseMapsCommand(rawText, norm)?.let { (action, reply) ->
            actions.add(action)
            replyParts.add(reply)
            return VoiceAssistantPlan(reply = reply, actions = actions)
        }

        // 3. Explicit app launch / search ("abre spotify", "abre youtube", etc.)
        parseAppLaunch(norm, state)?.let { (action, reply) ->
            actions.add(action)
            replyParts.add(reply)
            return VoiceAssistantPlan(reply = reply, actions = actions)
        }

        // 4. Media controls
        when {
            containsAny(norm, "siguiente cancion", "proxima cancion", "otra cancion", "cambia cancion", "cambia de cancion", "pasa cancion", "siguiente pista", "siguiente") -> {
                actions.add(VoiceAction("next", "", "Siguiente canción"))
                replyParts.add("Siguiente canción")
            }
            containsAny(norm, "cancion anterior", "pista anterior", "anterior", "regresa la cancion", "atras cancion") -> {
                actions.add(VoiceAction("prev", "", "Canción anterior"))
                replyParts.add("Canción anterior")
            }
            containsAny(norm, "retrocede", "atrasa") -> {
                actions.add(VoiceAction("rewind_10", "", "Retroceder 10 s"))
                replyParts.add("Retrocediendo 10 segundos")
            }
            containsAny(norm, "adelanta") -> {
                actions.add(VoiceAction("forward_10", "", "Adelantar 10 s"))
                replyParts.add("Adelantando 10 segundos")
            }
            containsAny(norm, "muestra la letra", "pon la letra", "ver letra", "letra de la cancion", "letra") -> {
                actions.add(VoiceAction("load_lyrics", "", "Letra"))
                replyParts.add("Buscando la letra")
            }
            containsAny(
                norm,
                "reproduce", "pon musica", "pon la musica", "pon play", "play",
                "pausa", "pausar", "deten la musica", "para la musica", "reanuda la musica", "pause"
            ) -> {
                actions.add(VoiceAction("play_pause", "", "Reproducir / Pausar"))
                replyParts.add("Listo")
            }
        }

        // 5. Volume controls
        when {
            containsAny(norm, "quita el silencio", "activa el sonido", "desmutea", "silencia", "silenciar", "silencio", "mute", "mutear") -> {
                actions.add(VoiceAction("toggle_mute", "", "Silenciar / Activar"))
                replyParts.add("Audio alternado")
            }
            containsAny(norm, "sube el volumen", "sube volumen", "subir volumen", "mas volumen", "mas fuerte", "subele") -> {
                actions.add(VoiceAction("volume_up", "", "Subir volumen"))
                replyParts.add("Subiendo el volumen")
            }
            containsAny(norm, "baja el volumen", "baja volumen", "bajar volumen", "menos volumen", "mas bajo", "bajale") -> {
                actions.add(VoiceAction("volume_down", "", "Bajar volumen"))
                replyParts.add("Bajando el volumen")
            }
        }

        // 6. Theme & colors
        parseTheme(norm)?.let { (key, label) ->
            actions.add(VoiceAction("set_theme", key, "Tema: $label"))
            replyParts.add("Tema $label")
        }
        parseAccent(norm)?.let { (key, label) ->
            actions.add(VoiceAction("set_accent", key, "Color: $label"))
            replyParts.add("Color $label")
        }
        parseBackground(norm)?.let { (key, label) ->
            actions.add(VoiceAction("set_background", key, "Fondo: $label"))
            replyParts.add("Fondo $label")
        }
        parseVisualizer(norm)?.let { (key, label) ->
            actions.add(VoiceAction("set_visualizer", key, "Visualizador: $label"))
            replyParts.add("Visualizador $label")
        }

        // 7. Odometer
        if (containsAny(norm, "reinicia viaje", "reiniciar viaje", "reinicia el viaje", "borra viaje", "reset viaje", "poner viaje en cero", "viaje a cero")) {
            actions.add(VoiceAction("reset_trip", "", "Reiniciar viaje"))
            replyParts.add("Viaje reiniciado")
        }
        parseOdometerMode(norm)?.let { (key, label) ->
            actions.add(VoiceAction("set_odometer_mode", key, "Odómetro: $label"))
            replyParts.add("Odómetro $label")
        }
        if (containsAny(norm, "fondo odometro", "fondo del odometro", "odometro fondo")) {
            parseOdometerBg(norm)?.let { (key, label) ->
                actions.add(VoiceAction("set_odometer_bg", key, "Fondo odómetro: $label"))
                replyParts.add("Fondo del odómetro $label")
            }
        }

        // 8. Card opacity & UI scale & clock format
        val numberInText = extractFirstInt(norm)
        when {
            containsAny(norm, "transparencia") && numberInText != null -> {
                val opacity = (100 - numberInText.coerceIn(0, 100))
                actions.add(VoiceAction("set_card_opacity", opacity.toString(), "Opacidad: $opacity%"))
                replyParts.add("Transparencia al ${numberInText.coerceIn(0, 100)}%")
            }
            containsAny(norm, "opacidad") && numberInText != null -> {
                val opacity = numberInText.coerceIn(0, 100)
                actions.add(VoiceAction("set_card_opacity", opacity.toString(), "Opacidad: $opacity%"))
                replyParts.add("Opacidad al $opacity%")
            }
            containsAny(norm, "tarjetas transparentes") -> {
                actions.add(VoiceAction("set_card_opacity", "40", "Opacidad: 40%"))
                replyParts.add("Tarjetas transparentes")
            }
            containsAny(norm, "tarjetas solidas", "tarjetas opacas") -> {
                actions.add(VoiceAction("set_card_opacity", "100", "Opacidad: 100%"))
                replyParts.add("Tarjetas sólidas")
            }
            containsAny(norm, "24 horas", "formato 24") -> {
                actions.add(VoiceAction("set_clock_24h", "true", "Reloj 24 h"))
                replyParts.add("Reloj en 24 horas")
            }
            containsAny(norm, "12 horas", "formato 12") -> {
                actions.add(VoiceAction("set_clock_24h", "false", "Reloj 12 h"))
                replyParts.add("Reloj en 12 horas")
            }
        }

        // 9. Equalizer
        parseEqualizer(norm, numberInText, state)?.let { (eqActions, eqReply) ->
            actions.addAll(eqActions)
            replyParts.add(eqReply)
        }

        // 10. Photos
        when {
            containsAny(norm, "siguiente foto", "cambia foto", "otra foto") -> {
                actions.add(VoiceAction("next_photo", "", "Siguiente foto"))
                replyParts.add("Siguiente foto")
            }
            containsAny(norm, "pausa fotos", "pausar fotos", "reanuda fotos", "reanudar fotos") -> {
                actions.add(VoiceAction("toggle_photos_paused", "", "Fotos"))
                replyParts.add("Presentación alternada")
            }
            containsAny(norm, "fotos cada") && numberInText != null -> {
                val secs = numberInText.coerceAtLeast(3)
                actions.add(VoiceAction("set_photo_interval", secs.toString(), "Fotos cada ${secs}s"))
                replyParts.add("Fotos cada $secs segundos")
            }
        }

        // 11. Cards visibility
        parseCardVisibility(norm)?.let { (action, reply) ->
            actions.add(action)
            replyParts.add(reply)
        }
        if (containsAny(norm, "restaura tarjetas", "restaurar tarjetas", "reinicia diseno", "restaura diseno", "restaurar diseno")) {
            actions.add(VoiceAction("reset_cards", "", "Restaurar tarjetas"))
            replyParts.add("Tarjetas y diseño restaurados")
        }

        // 12. System & screen navigation
        when {
            containsAny(norm, "cierra ajustes", "cerrar ajustes", "sal de ajustes") -> {
                actions.add(VoiceAction("close_settings", "", "Cerrar ajustes"))
                replyParts.add("Cerrando ajustes")
            }
            containsAny(norm, "abre ajustes", "abrir ajustes", "ajustes", "configuracion") -> {
                actions.add(VoiceAction("open_settings", "", "Ajustes"))
                replyParts.add("Abriendo ajustes")
            }
            containsAny(norm, "todas las apps", "abre aplicaciones", "abrir aplicaciones", "cajon de apps", "aplicaciones") -> {
                actions.add(VoiceAction("open_drawer", "", "Aplicaciones"))
                replyParts.add("Abriendo aplicaciones")
            }
            containsAny(norm, "ve al inicio", "ir al inicio", "pantalla principal", "volver al inicio", "inicio") -> {
                actions.add(VoiceAction("go_home", "", "Inicio"))
                replyParts.add("Volviendo al inicio")
            }
            containsAny(norm, "limpia mensajes", "borra mensajes", "borra notificaciones", "limpia notificaciones") -> {
                actions.add(VoiceAction("clear_notifications", "", "Limpiar avisos"))
                replyParts.add("Notificaciones limpiadas")
            }
            containsAny(norm, "abre mensajes", "ver mensajes", "abrir mensajes", "ver notificaciones", "abre notificaciones") -> {
                actions.add(VoiceAction("open_messages", "", "Mensajes"))
                replyParts.add("Abriendo mensajes")
            }
            containsAny(norm, "abre android auto", "android auto") -> {
                actions.add(VoiceAction("launch_android_auto", "", "Android Auto"))
                replyParts.add("Abriendo Android Auto")
            }
            containsAny(norm, "abre telefono", "abrir telefono", "marcador", "llamar") -> {
                actions.add(VoiceAction("open_dialer", "", "Teléfono"))
                replyParts.add("Abriendo teléfono")
            }
            containsAny(norm, "abre camara", "abrir camara", "camara") -> {
                actions.add(VoiceAction("open_camera", "", "Cámara"))
                replyParts.add("Abriendo cámara")
            }
            containsAny(norm, "abre bluetooth", "ajustes bluetooth", "configuracion bluetooth", "bluetooth") -> {
                actions.add(VoiceAction("open_bluetooth_settings", "", "Bluetooth"))
                replyParts.add("Abriendo Bluetooth")
            }
            containsAny(norm, "actualiza clima", "actualizar clima") -> {
                actions.add(VoiceAction("refresh_weather", "", "Actualizar clima"))
                replyParts.add("Actualizando clima")
            }
            containsAny(norm, "quita ruta", "cancela ruta", "borra ruta", "quitar ruta") -> {
                actions.add(VoiceAction("clear_map_route", "", "Quitar ruta"))
                replyParts.add("Ruta quitada")
            }
            containsAny(norm, "vista satelite", "cambia mapa", "capa del mapa", "modo satelite") -> {
                actions.add(VoiceAction("toggle_map_layer", "", "Capa de mapa"))
                replyParts.add("Cambiando vista del mapa")
            }
            containsAny(norm, "centra mapa", "centrar mapa", "mi ubicacion") -> {
                actions.add(VoiceAction("center_map", "", "Mi ubicación"))
                replyParts.add("Centrando en tu ubicación")
            }
            containsAny(norm, "navegacion externa", "abre navegacion") -> {
                actions.add(VoiceAction("open_navigation", "", "Navegación"))
                replyParts.add("Abriendo navegación")
            }
        }

        if (actions.isEmpty()) return null
        val reply = replyParts.distinct().joinToString(", ") + "."
        return VoiceAssistantPlan(reply = reply, actions = actions)
    }

    private fun parseQuestion(norm: String, state: LauncherUiState): VoiceAssistantPlan? {
        return when {
            containsAny(norm, "que hora es", "dime la hora", "hora actual") -> {
                VoiceAssistantPlan("Son las ${state.clockText}.")
            }
            containsAny(norm, "que dia es", "que fecha es", "fecha de hoy") -> {
                VoiceAssistantPlan("Hoy es ${state.dateText}.")
            }
            containsAny(norm, "a que velocidad", "cual es mi velocidad", "que velocidad llevo", "cuanto voy") -> {
                VoiceAssistantPlan("Vas a ${state.odometer.speedKmh.toInt()} kilómetros por hora.")
            }
            containsAny(norm, "cuantos kilometros", "cuanto llevo de viaje", "distancia del viaje") -> {
                val trip = String.format(Locale.US, "%.1f", state.odometer.tripDistanceKm)
                VoiceAssistantPlan("Llevas $trip kilómetros en este viaje.")
            }
            containsAny(norm, "como esta el clima", "que temperatura", "cuantos grados") -> {
                VoiceAssistantPlan("La temperatura actual registrada es de ${state.weather.tempCelsius} grados Celsius.")
            }
            containsAny(norm, "que cancion", "que suena", "que musica suena", "que estoy escuchando") -> {
                val title = state.media.trackTitle
                if (!title.isNullOrBlank()) {
                    val artist = state.media.trackArtist.orEmpty()
                    val by = if (artist.isNotBlank()) " de $artist" else ""
                    VoiceAssistantPlan("Suena $title$by.")
                } else {
                    VoiceAssistantPlan("No hay ninguna canción reproduciéndose.")
                }
            }
            containsAny(norm, "cuanta bateria", "nivel de bateria", "porcentaje de bateria") -> {
                val phonePct = state.phoneBattery?.percent?.takeIf { it >= 0 }
                val carPct = state.batteryPercent.takeIf { it >= 0 }
                val msg = when {
                    phonePct != null && carPct != null -> "El teléfono tiene $phonePct% y el estéreo $carPct%."
                    phonePct != null -> "Tu teléfono tiene $phonePct% de batería."
                    carPct != null -> "El estéreo tiene $carPct% de batería."
                    else -> "No tengo lectura de batería en este momento."
                }
                VoiceAssistantPlan(msg)
            }
            containsAny(norm, "tengo mensajes", "lee mis mensajes", "leer mensajes", "cuantos mensajes", "notificaciones") -> {
                val count = state.chatNotifications.size
                if (count == 0) {
                    VoiceAssistantPlan("No tienes mensajes sin leer.")
                } else {
                    val first = state.chatNotifications.first()
                    VoiceAssistantPlan(
                        reply = "Tienes $count mensajes. El último es de ${first.sender} en ${first.app.displayName}: ${first.message}",
                        actions = listOf(VoiceAction("read_notifications", "", "Leer mensajes"))
                    )
                }
            }
            containsAny(norm, "como te llamas", "cual es tu nombre", "quien eres") -> {
                VoiceAssistantPlan("Me llamo ${state.settings.assistantName}, tu asistente en Velo.")
            }
            else -> null
        }
    }

    private fun parseMapsCommand(raw: String, norm: String): Pair<VoiceAction, String>? {
        val prefixes = listOf(
            "llevame a ",
            "busca en mapas ",
            "buscar en mapas ",
            "busca ",
            "buscar ",
            "ruta a ",
            "navega a ",
            "ir a "
        )
        for (prefix in prefixes) {
            if (norm.startsWith(prefix)) {
                val rest = norm.removePrefix(prefix).trim()
                if (rest.isBlank()) continue
                // Skip if user meant "buscar app ..."
                if (rest.startsWith("app ") || rest.startsWith("aplicacion ")) continue
                val cleanDest = raw.trim().substringAfter(' ', missingDelimiterValue = rest)
                    .let { if (prefix.contains("mapas") || prefix.contains("llevame")) rest else rest }
                    .replaceFirstChar { it.titlecase(Locale.getDefault()) }
                return VoiceAction("search_maps", cleanDest, "Mapa: $cleanDest") to
                    "Buscando $cleanDest en mapas."
            }
        }
        return null
    }

    private fun parseAppLaunch(norm: String, state: LauncherUiState): Pair<VoiceAction, String>? {
        val prefixes = listOf("abre ", "abrir ", "inicia ", "ejecuta ")
        for (prefix in prefixes) {
            if (!norm.startsWith(prefix)) continue
            val query = norm.removePrefix(prefix).trim()
            if (query.isBlank()) continue
            val match = state.allVisibleApps.firstOrNull { app ->
                app.normalizedLabel == query || app.normalizedLabel.contains(query)
            }
            if (match != null) {
                return VoiceAction("launch_app", match.label, "Abrir ${match.label}") to
                    "Abriendo ${match.label}."
            }
        }
        return null
    }

    private fun parseTheme(norm: String): Pair<String, String>? = when {
        containsAny(norm, "oled", "negro puro") -> "oled" to "OLED"
        containsAny(norm, "modo oscuro", "tema oscuro", "grafito oscuro", "oscuro") -> "dark" to "Oscuro"
        containsAny(norm, "modo claro", "tema claro", "modo dia", "tema blanco", "papel claro") -> "light" to "Claro"
        else -> null
    }

    private fun parseAccent(norm: String): Pair<String, String>? = when {
        containsAny(norm, "verde neon") -> "neon_green" to "Verde Neón"
        containsAny(norm, "azul neon", "azul electrico") -> "neon_blue" to "Azul Eléctrico"
        containsAny(norm, "rojo neon") -> "neon_red" to "Rojo Neón"
        containsAny(norm, "oro neon", "dorado neon") -> "neon_gold" to "Oro Neón"
        containsAny(norm, "purpura", "morado neon") -> "neon_purple" to "Púrpura Neón"
        containsAny(norm, "cian", "cyan") -> "neon_cyan" to "Cian Neón"
        containsAny(norm, "lima") -> "neon_lime" to "Lima Neón"
        containsAny(norm, "magenta", "rosa neon") -> "neon_magenta" to "Magenta Neón"
        containsAny(norm, "naranja") -> "neon_orange" to "Naranja Neón"
        containsAny(norm, "turquesa", "teal") -> "normal_teal" to "Turquesa"
        containsAny(norm, "esmeralda") -> "normal_emerald" to "Esmeralda"
        containsAny(norm, "carmesi") -> "normal_crimson" to "Carmesí"
        containsAny(norm, "violeta") -> "normal_violet" to "Violeta"
        containsAny(norm, "ambar") -> "normal_amber" to "Ámbar"
        containsAny(norm, "dorado", "oro") -> "normal_gold" to "Dorado"
        containsAny(norm, "hielo") -> "normal_ice" to "Hielo"
        containsAny(norm, "color azul", "pon azul") -> "normal_blue" to "Azul"
        containsAny(norm, "color verde", "pon verde") -> "neon_green" to "Verde Neón"
        else -> null
    }

    private fun parseBackground(norm: String): Pair<String, String>? = when {
        containsAny(norm, "circuito nocturno", "circuito") -> "midnight_circuit" to "Circuito Nocturno"
        containsAny(norm, "carbono ambar") -> "carbon_amber" to "Carbono Ámbar"
        containsAny(norm, "aurora") -> "aurora_drive" to "Aurora"
        containsAny(norm, "horizonte") -> "minimal_horizon" to "Horizonte"
        containsAny(norm, "malla cyber", "cyber") -> "cyber_grid" to "Malla Cyber"
        containsAny(norm, "fibra oscura", "fibra") -> "carbon_mesh" to "Fibra Oscura"
        containsAny(norm, "resplandor") -> "theme_glow" to "Resplandor"
        else -> null
    }

    private fun parseVisualizer(norm: String): Pair<String, String>? = when {
        containsAny(norm, "visualizador barras", "modo barras") -> "bars" to "Barras"
        containsAny(norm, "visualizador onda", "modo onda") -> "wave" to "Onda"
        containsAny(norm, "visualizador espejo", "modo espejo") -> "mirror" to "Espejo"
        containsAny(norm, "visualizador led", "modo led", "leds") -> "led_dots" to "LEDs"
        containsAny(norm, "visualizador pulso", "modo pulso") -> "pulse_ring" to "Pulso"
        else -> null
    }

    private fun parseOdometerMode(norm: String): Pair<String, String>? = when {
        containsAny(norm, "turbo neon") -> "tech_glow" to "Turbo Neón"
        containsAny(norm, "odometro analogico", "analogico") -> "analog" to "Analógico"
        containsAny(norm, "odometro digital") -> "digital" to "Digital"
        containsAny(norm, "arco hud", "hud") -> "hud_arc" to "Arco HUD"
        containsAny(norm, "minimal") -> "minimal_split" to "Minimal"
        containsAny(norm, "rally") -> "rally_twin" to "Rally Doble"
        else -> null
    }

    private fun parseOdometerBg(norm: String): Pair<String, String>? = when {
        containsAny(norm, "blanco") -> "white" to "Blanco"
        containsAny(norm, "negro") -> "black" to "Negro"
        containsAny(norm, "azul") -> "midnight_blue" to "Azul"
        containsAny(norm, "grafito") -> "graphite" to "Grafito"
        containsAny(norm, "rojo") -> "crimson" to "Rojo"
        containsAny(norm, "verde") -> "emerald" to "Verde"
        containsAny(norm, "purpura", "morado") -> "purple" to "Púrpura"
        containsAny(norm, "sistema") -> "system" to "Sistema"
        else -> null
    }

    private fun parseEqualizer(
        norm: String,
        number: Int?,
        state: LauncherUiState
    ): Pair<List<VoiceAction>, String>? {
        val list = mutableListOf<VoiceAction>()
        val parts = mutableListOf<String>()
        when {
            containsAny(norm, "apaga ecualizador", "desactiva ecualizador", "apaga el ecualizador") -> {
                list.add(VoiceAction("set_eq_enabled", "false", "EQ apagado"))
                parts.add("Ecualizador apagado")
            }
            containsAny(norm, "enciende ecualizador", "activa ecualizador", "enciende el ecualizador") -> {
                list.add(VoiceAction("set_eq_enabled", "true", "EQ encendido"))
                parts.add("Ecualizador encendido")
            }
        }
        val preset = when {
            containsAny(norm, "ecualizador rock", "eq rock", "modo rock", "pon rock") -> "rock" to "Rock"
            containsAny(norm, "ecualizador pop", "eq pop", "modo pop", "pon pop") -> "pop" to "Pop"
            containsAny(norm, "ecualizador jazz", "eq jazz", "modo jazz", "pon jazz") -> "jazz" to "Jazz"
            containsAny(norm, "ecualizador electro", "eq electro", "electronica") -> "electronic" to "Electro"
            containsAny(norm, "ecualizador vocal", "ecualizador voz", "eq voz") -> "vocal" to "Voz"
            containsAny(norm, "ecualizador graves", "eq graves", "mas bajos") -> "bass" to "Graves"
            containsAny(norm, "ecualizador plano", "eq plano", "modo plano") -> "flat" to "Plano"
            else -> null
        }
        if (preset != null) {
            list.add(VoiceAction("set_eq_preset", preset.first, "EQ: ${preset.second}"))
            parts.add("Ecualizador en ${preset.second}")
        }
        if (containsAny(norm, "graves", "bajos")) {
            when {
                number != null && preset == null -> {
                    val lvl = number.coerceIn(0, 100)
                    list.add(VoiceAction("set_eq_bass", lvl.toString(), "Graves: $lvl%"))
                    parts.add("Graves al $lvl%")
                }
                containsAny(norm, "sube graves", "sube los graves", "mas graves") -> {
                    val lvl = (state.equalizer.bassBoostPercent + 20).coerceIn(0, 100)
                    list.add(VoiceAction("set_eq_bass", lvl.toString(), "Graves: $lvl%"))
                    parts.add("Graves al $lvl%")
                }
                containsAny(norm, "baja graves", "baja los graves", "menos graves") -> {
                    val lvl = (state.equalizer.bassBoostPercent - 20).coerceIn(0, 100)
                    list.add(VoiceAction("set_eq_bass", lvl.toString(), "Graves: $lvl%"))
                    parts.add("Graves al $lvl%")
                }
            }
        }
        return if (list.isEmpty()) null else list to parts.joinToString(", ")
    }

    private fun parseCardVisibility(norm: String): Pair<VoiceAction, String>? {
        val show = containsAny(norm, "muestra", "mostrar", "activa", "activar", "pon la tarjeta")
        val hide = containsAny(norm, "oculta", "ocultar", "quita", "quitar", "esconde", "desactiva")
        if (!show && !hide) return null
        val target = when {
            containsAny(norm, "reproductor") -> "player" to "Reproductor"
            containsAny(norm, "mapa", "mapas") -> "maps" to "Mapas"
            containsAny(norm, "android auto") -> "android_auto" to "Android Auto"
            containsAny(norm, "odometro", "velocimetro") -> "odometer" to "Odómetro"
            containsAny(norm, "notificaciones", "chats") -> "notifications" to "Notificaciones"
            containsAny(norm, "ecualizador") -> "equalizer" to "Ecualizador"
            containsAny(norm, "reloj") -> "clock" to "Reloj"
            containsAny(norm, "fotos") -> "photos" to "Fotos"
            else -> return null
        }
        val actionType = if (show) "show_card" else "hide_card"
        val verb = if (show) "Mostrando" else "Ocultando"
        return VoiceAction(actionType, target.first, "$verb ${target.second}") to
            "$verb ${target.second}"
    }

    private fun containsAny(norm: String, vararg phrases: String): Boolean =
        phrases.any { norm.contains(it) }

    private fun extractFirstInt(norm: String): Int? =
        Regex("\\b(\\d{1,3})\\b").find(norm)?.groupValues?.get(1)?.toIntOrNull()
}
