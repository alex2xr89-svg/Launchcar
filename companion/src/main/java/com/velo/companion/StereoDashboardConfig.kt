package com.velo.companion

import androidx.compose.ui.graphics.Color

enum class StereoThemeOption(val key: String, val label: String) {
    OLED("oled", "OLED Negro"),
    DARK("dark", "Oscuro"),
    LIGHT("light", "Claro");

    companion object {
        fun fromKey(key: String?): StereoThemeOption =
            entries.firstOrNull { it.key == key } ?: OLED
    }
}

enum class StereoAccentOption(
    val key: String,
    val label: String,
    val previewColor: Color,
    val isNeon: Boolean = false
) {
    NORMAL_TEAL("normal_teal", "Turquesa", Color(0xFF2DD4BF)),
    NORMAL_BLUE("normal_blue", "Azul", Color(0xFF38BDF8)),
    NORMAL_AMBER("normal_amber", "Ámbar", Color(0xFFF59E0B)),
    NORMAL_EMERALD("normal_emerald", "Esmeralda", Color(0xFF34D399)),
    NORMAL_CRIMSON("normal_crimson", "Carmesí", Color(0xFFFB7185)),
    NORMAL_VIOLET("normal_violet", "Violeta", Color(0xFFA78BFA)),
    NORMAL_GOLD("normal_gold", "Dorado", Color(0xFFFACC15)),
    NORMAL_ICE("normal_ice", "Hielo", Color(0xFF67E8F9)),
    NEON_GREEN("neon_green", "Verde Neón", Color(0xFF00FF66), true),
    NEON_CYAN("neon_cyan", "Cian Neón", Color(0xFF00F5FF), true),
    NEON_LIME("neon_lime", "Lima Neón", Color(0xFFB8FF00), true),
    NEON_MAGENTA("neon_magenta", "Magenta Neón", Color(0xFFFF2EF5), true),
    NEON_ORANGE("neon_orange", "Naranja Neón", Color(0xFFFF6B00), true),
    NEON_PURPLE("neon_purple", "Púrpura Neón", Color(0xFFBF00FF), true),
    NEON_RED("neon_red", "Rojo Neón", Color(0xFFFF1E56), true),
    NEON_BLUE("neon_blue", "Azul Neón", Color(0xFF00A3FF), true),
    NEON_GOLD("neon_gold", "Oro Neón", Color(0xFFFFD500), true);

    companion object {
        fun fromKey(key: String?): StereoAccentOption =
            entries.firstOrNull { it.key == key } ?: NORMAL_TEAL
    }
}

enum class StereoBackgroundOption(val key: String, val label: String) {
    THEME_GLOW("theme_glow", "Brillo Tema"),
    MIDNIGHT_CIRCUIT("midnight_circuit", "Circuito"),
    CARBON_AMBER("carbon_amber", "Carbono Ámbar"),
    AURORA_DRIVE("aurora_drive", "Aurora"),
    MINIMAL_HORIZON("minimal_horizon", "Horizonte"),
    CYBER_GRID("cyber_grid", "Rejilla Cyber"),
    CARBON_MESH("carbon_mesh", "Malla Carbono"),
    CUSTOM_PHOTO("custom_photo", "Foto Propia");

    companion object {
        fun fromKey(key: String?): StereoBackgroundOption =
            entries.firstOrNull { it.key == key } ?: THEME_GLOW
    }
}

enum class StereoVisualizerOption(val key: String, val label: String) {
    BARS("bars", "Barras"),
    WAVE("wave", "Onda"),
    MIRROR("mirror", "Espejo"),
    LED_DOTS("led_dots", "Puntos LED"),
    PULSE_RING("pulse_ring", "Anillo Pulso");

    companion object {
        fun fromKey(key: String?): StereoVisualizerOption =
            entries.firstOrNull { it.key == key } ?: BARS
    }
}

enum class StereoOdometerModeOption(val key: String, val label: String) {
    TECH_GLOW("tech_glow", "Turbo Neón"),
    ANALOG("analog", "Analógico"),
    DIGITAL("digital", "Digital"),
    HUD_ARC("hud_arc", "Arco HUD"),
    MINIMAL_SPLIT("minimal_split", "Minimal"),
    RALLY_TWIN("rally_twin", "Rally");

    companion object {
        fun fromKey(key: String?): StereoOdometerModeOption =
            entries.firstOrNull { it.key == key } ?: TECH_GLOW
    }
}

enum class StereoOdometerBgOption(val key: String, val label: String, val previewColor: Color) {
    SYSTEM("system", "Sistema", Color(0xFF101926)),
    BLACK("black", "Negro", Color(0xFF000000)),
    WHITE("white", "Blanco", Color(0xFFF5F7FA)),
    MIDNIGHT_BLUE("midnight_blue", "Azul Noche", Color(0xFF0A1D3D)),
    GRAPHITE("graphite", "Grafito", Color(0xFF232931)),
    CRIMSON("crimson", "Carmesí", Color(0xFF330C16)),
    EMERALD("emerald", "Esmeralda", Color(0xFF0B2E22)),
    PURPLE("purple", "Púrpura", Color(0xFF261240));

    companion object {
        fun fromKey(key: String?): StereoOdometerBgOption =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class StereoGpsSourceOption(val key: String, val label: String) {
    PHONE_PRIORITY("phone_priority", "Teléfono prio."),
    PHONE_ONLY("phone_only", "Solo teléfono"),
    CAR_LOCAL("car_local", "GPS estéreo");

    companion object {
        fun fromKey(key: String?): StereoGpsSourceOption =
            entries.firstOrNull { it.key == key } ?: PHONE_PRIORITY
    }
}

enum class StereoAaLaunchOption(val key: String, val label: String) {
    FULLSCREEN("fullscreen", "Pantalla completa"),
    SPLIT_SCREEN("split_screen", "Pantalla dividida");

    companion object {
        fun fromKey(key: String?): StereoAaLaunchOption =
            entries.firstOrNull { it.key == key } ?: FULLSCREEN
    }
}

enum class StereoEqPresetOption(val key: String, val label: String) {
    FLAT("flat", "Plano"),
    BASS("bass", "Bajos"),
    VOCAL("vocal", "Vocal"),
    ROCK("rock", "Rock"),
    POP("pop", "Pop"),
    JAZZ("jazz", "Jazz"),
    ELECTRONIC("electronic", "Electrónica");

    companion object {
        fun fromKey(key: String?): StereoEqPresetOption =
            entries.firstOrNull { it.key == key } ?: FLAT
    }
}

data class StereoDashboardConfig(
    val themeMode: String = StereoThemeOption.OLED.key,
    val accentStyle: String = StereoAccentOption.NORMAL_TEAL.key,
    val backgroundStyle: String = StereoBackgroundOption.THEME_GLOW.key,
    val visualizerStyle: String = StereoVisualizerOption.BARS.key,
    val cardOpacity: Float = 1.0f,
    val uiScale: Float = 1.0f,
    val odometerMode: String = StereoOdometerModeOption.TECH_GLOW.key,
    val odometerBg: String = StereoOdometerBgOption.SYSTEM.key,
    val use24HourClock: Boolean = true,
    val showIcons: Boolean = true,
    val autoLaunchSingle: Boolean = false,
    val startOnBoot: Boolean = true,
    val gpsSourceMode: String = StereoGpsSourceOption.PHONE_PRIORITY.key,
    val aaLaunchMode: String = StereoAaLaunchOption.FULLSCREEN.key,
    val aaPackage: String = "",
    val showPlayer: Boolean = true,
    val showMaps: Boolean = true,
    val showAndroidAuto: Boolean = true,
    val showOdometer: Boolean = true,
    val showNotifications: Boolean = true,
    val showEqualizer: Boolean = true,
    val showClock: Boolean = true,
    val showPhotos: Boolean = true,
    val photoIntervalSeconds: Int = 10,
    val photosPaused: Boolean = false,
    val eqEnabled: Boolean = true,
    val eqPreset: String = StereoEqPresetOption.FLAT.key,
    val eqBassBoost: Int = 0
) {
    fun toSettingPairs(): List<Pair<String, String>> = listOf(
        VeloLinkProtocol.KEY_THEME_MODE to themeMode,
        VeloLinkProtocol.KEY_ACCENT_STYLE to accentStyle,
        VeloLinkProtocol.KEY_BACKGROUND_STYLE to backgroundStyle,
        VeloLinkProtocol.KEY_VISUALIZER_STYLE to visualizerStyle,
        VeloLinkProtocol.KEY_CARD_OPACITY to String.format(java.util.Locale.US, "%.2f", cardOpacity.coerceIn(0f, 1f)),
        VeloLinkProtocol.KEY_UI_SCALE to String.format(java.util.Locale.US, "%.2f", uiScale.coerceIn(0.55f, 1.25f)),
        VeloLinkProtocol.KEY_ODOMETER_MODE to odometerMode,
        VeloLinkProtocol.KEY_ODOMETER_BG to odometerBg,
        VeloLinkProtocol.KEY_USE_24H_CLOCK to use24HourClock.toString(),
        VeloLinkProtocol.KEY_SHOW_ICONS to showIcons.toString(),
        VeloLinkProtocol.KEY_AUTO_LAUNCH_SINGLE to autoLaunchSingle.toString(),
        VeloLinkProtocol.KEY_START_ON_BOOT to startOnBoot.toString(),
        VeloLinkProtocol.KEY_GPS_SOURCE_MODE to gpsSourceMode,
        VeloLinkProtocol.KEY_AA_LAUNCH_MODE to aaLaunchMode,
        VeloLinkProtocol.KEY_AA_PACKAGE to aaPackage,
        VeloLinkProtocol.KEY_SHOW_PLAYER to showPlayer.toString(),
        VeloLinkProtocol.KEY_SHOW_MAPS to showMaps.toString(),
        VeloLinkProtocol.KEY_SHOW_ANDROID_AUTO to showAndroidAuto.toString(),
        VeloLinkProtocol.KEY_SHOW_ODOMETER to showOdometer.toString(),
        VeloLinkProtocol.KEY_SHOW_NOTIFICATIONS to showNotifications.toString(),
        VeloLinkProtocol.KEY_SHOW_EQUALIZER to showEqualizer.toString(),
        VeloLinkProtocol.KEY_SHOW_CLOCK to showClock.toString(),
        VeloLinkProtocol.KEY_SHOW_PHOTOS to showPhotos.toString(),
        VeloLinkProtocol.KEY_PHOTO_INTERVAL to photoIntervalSeconds.coerceIn(3, 120).toString(),
        VeloLinkProtocol.KEY_PHOTOS_PAUSED to photosPaused.toString(),
        VeloLinkProtocol.KEY_EQ_ENABLED to eqEnabled.toString(),
        VeloLinkProtocol.KEY_EQ_PRESET to eqPreset,
        VeloLinkProtocol.KEY_EQ_BASS_BOOST to eqBassBoost.coerceIn(0, 100).toString()
    )

    fun withKeyValue(key: String, value: String): StereoDashboardConfig {
        val boolVal = value.equals("true", ignoreCase = true) || value == "1"
        return when (key) {
            VeloLinkProtocol.KEY_THEME_MODE -> copy(themeMode = StereoThemeOption.fromKey(value).key)
            VeloLinkProtocol.KEY_ACCENT_STYLE -> copy(accentStyle = StereoAccentOption.fromKey(value).key)
            VeloLinkProtocol.KEY_BACKGROUND_STYLE -> copy(backgroundStyle = StereoBackgroundOption.fromKey(value).key)
            VeloLinkProtocol.KEY_VISUALIZER_STYLE -> copy(visualizerStyle = StereoVisualizerOption.fromKey(value).key)
            VeloLinkProtocol.KEY_CARD_OPACITY -> copy(cardOpacity = (value.toFloatOrNull() ?: cardOpacity).coerceIn(0f, 1f))
            VeloLinkProtocol.KEY_UI_SCALE -> copy(uiScale = (value.toFloatOrNull() ?: uiScale).coerceIn(0.55f, 1.25f))
            VeloLinkProtocol.KEY_ODOMETER_MODE -> copy(odometerMode = StereoOdometerModeOption.fromKey(value).key)
            VeloLinkProtocol.KEY_ODOMETER_BG -> copy(odometerBg = StereoOdometerBgOption.fromKey(value).key)
            VeloLinkProtocol.KEY_USE_24H_CLOCK -> copy(use24HourClock = boolVal)
            VeloLinkProtocol.KEY_SHOW_ICONS -> copy(showIcons = boolVal)
            VeloLinkProtocol.KEY_AUTO_LAUNCH_SINGLE -> copy(autoLaunchSingle = boolVal)
            VeloLinkProtocol.KEY_START_ON_BOOT -> copy(startOnBoot = boolVal)
            VeloLinkProtocol.KEY_GPS_SOURCE_MODE -> copy(gpsSourceMode = StereoGpsSourceOption.fromKey(value).key)
            VeloLinkProtocol.KEY_AA_LAUNCH_MODE -> copy(aaLaunchMode = StereoAaLaunchOption.fromKey(value).key)
            VeloLinkProtocol.KEY_AA_PACKAGE -> copy(aaPackage = value.trim())
            VeloLinkProtocol.KEY_SHOW_PLAYER -> copy(showPlayer = boolVal)
            VeloLinkProtocol.KEY_SHOW_MAPS -> copy(showMaps = boolVal)
            VeloLinkProtocol.KEY_SHOW_ANDROID_AUTO -> copy(showAndroidAuto = boolVal)
            VeloLinkProtocol.KEY_SHOW_ODOMETER -> copy(showOdometer = boolVal)
            VeloLinkProtocol.KEY_SHOW_NOTIFICATIONS -> copy(showNotifications = boolVal)
            VeloLinkProtocol.KEY_SHOW_EQUALIZER -> copy(showEqualizer = boolVal)
            VeloLinkProtocol.KEY_SHOW_CLOCK -> copy(showClock = boolVal)
            VeloLinkProtocol.KEY_SHOW_PHOTOS -> copy(showPhotos = boolVal)
            VeloLinkProtocol.KEY_PHOTO_INTERVAL -> copy(photoIntervalSeconds = (value.toIntOrNull() ?: photoIntervalSeconds).coerceIn(3, 120))
            VeloLinkProtocol.KEY_PHOTOS_PAUSED -> copy(photosPaused = boolVal)
            VeloLinkProtocol.KEY_EQ_ENABLED -> copy(eqEnabled = boolVal)
            VeloLinkProtocol.KEY_EQ_PRESET -> copy(eqPreset = value.ifBlank { StereoEqPresetOption.FLAT.key })
            VeloLinkProtocol.KEY_EQ_BASS_BOOST -> copy(eqBassBoost = (value.toIntOrNull() ?: eqBassBoost).coerceIn(0, 100))
            else -> this
        }
    }
}
