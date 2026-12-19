package com.example.launcher

import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.example.ui.DashboardCard
import com.example.ui.theme.LauncherAccentStyle
import com.example.ui.theme.LauncherBackgroundStyle
import com.example.ui.theme.LauncherThemeMode
import com.example.ui.theme.MusicVisualizerStyle
import java.util.Locale

sealed interface VoiceNavigationEvent {
    data object OpenSettings : VoiceNavigationEvent
    data object CloseSettings : VoiceNavigationEvent
    data object OpenDrawer : VoiceNavigationEvent
    data object GoHome : VoiceNavigationEvent
    data object OpenMessages : VoiceNavigationEvent
}

object VoiceCommandContextBuilder {
    fun build(state: LauncherUiState): String {
        val s = state.settings
        val visibleCards = DashboardCard.entries
            .filter { s.isCardVisible(it) }
            .joinToString(",") { it.name.lowercase(Locale.US) }
        val hiddenCards = DashboardCard.entries
            .filterNot { s.isCardVisible(it) }
            .joinToString(",") { it.name.lowercase(Locale.US) }
        val playingInfo = if (!state.media.trackTitle.isNullOrBlank()) {
            val status = if (state.media.isPlaying) "reproduciendo" else "en pausa"
            "${state.media.trackTitle} - ${state.media.trackArtist.orEmpty()} ($status)"
        } else {
            "ninguna"
        }
        val notificationsSummary = if (state.chatNotifications.isEmpty()) {
            "0 sin leer"
        } else {
            val recent = state.chatNotifications.take(3).joinToString(" | ") {
                "${it.app.displayName}: ${it.sender}: ${it.message}"
            }
            "${state.chatNotifications.size} sin leer ($recent)"
        }
        val appsList = state.allVisibleApps
            .take(50)
            .joinToString(", ") { it.label }

        val phoneBat = state.phoneBattery?.percent?.takeIf { it >= 0 }?.let { "$it%" } ?: "desconocida"
        val carBat = state.batteryPercent.takeIf { it >= 0 }?.let { "$it%" } ?: "desconocida"

        return buildString(512) {
            append("Hora: ").append(state.clockText).append(" · Fecha: ").append(state.dateText).append('\n')
            append("Clima: ").append(state.weather.tempCelsius).append("°C\n")
            append("Velocidad actual: ").append(state.odometer.speedKmh.toInt()).append(" km/h · Viaje: ")
                .append(String.format(Locale.US, "%.1f", state.odometer.tripDistanceKm)).append(" km · Total: ")
                .append(String.format(Locale.US, "%.1f", state.odometer.totalDistanceKm)).append(" km\n")
            append("Música: ").append(playingInfo).append(" · Volumen: ")
                .append(state.audio.volumePercent).append('%')
                .append(if (state.audio.isMuted) " (silenciado)" else "").append('\n')
            append("Ecualizador: ").append(if (state.equalizer.isEnabled) "encendido" else "apagado")
                .append(", preset=").append(state.equalizer.presetId)
                .append(", graves=").append(state.equalizer.bassBoostPercent).append("%\n")
            append("Tema: ").append(s.themeMode.storageKey)
                .append(" · Color: ").append(s.accentStyle.storageKey)
                .append(" · Fondo: ").append(s.backgroundStyle.storageKey)
                .append(" · Visualizador: ").append(s.musicVisualizerStyle.storageKey).append('\n')
            append("Opacidad tarjetas: ").append((s.cardOpacity * 100).toInt()).append("% · Escala UI: ")
                .append((s.uiScale * 100).toInt()).append("% · Reloj 24h: ").append(s.use24HourClock).append('\n')
            append("Odómetro: modo=").append(s.odometerDisplayMode.storageKey)
                .append(", fondo=").append(s.odometerBackgroundStyle.storageKey).append('\n')
            append("Tarjetas visibles: [").append(visibleCards).append("] · ocultas: [").append(hiddenCards).append("]\n")
            append("Batería estéreo: ").append(carBat).append(" · Batería teléfono: ").append(phoneBat).append('\n')
            append("Mensajes: ").append(notificationsSummary).append('\n')
            if (appsList.isNotBlank()) {
                append("Apps instaladas: ").append(appsList)
            }
        }
    }
}

object VoicePermissionHelper {
    fun hasMicPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
}

object VoiceCardMapper {
    fun parseCard(raw: String): DashboardCard? = when (raw.lowercase(Locale.US).trim()) {
        "player", "reproductor", "musica", "música" -> DashboardCard.PLAYER
        "maps", "mapa", "mapas", "google_maps" -> DashboardCard.MAPS
        "android_auto", "androidauto", "aa" -> DashboardCard.ANDROID_AUTO
        "odometer", "odometro", "odómetro", "velocimetro", "velocímetro" -> DashboardCard.ODOMETER
        "notifications", "notificaciones", "mensajes", "chats" -> DashboardCard.NOTIFICATIONS
        "equalizer", "ecualizador", "eq" -> DashboardCard.EQUALIZER
        "clock", "reloj", "hora" -> DashboardCard.CLOCK
        "photos", "fotos", "galeria", "galería" -> DashboardCard.PHOTOS
        else -> null
    }

    fun parseTheme(raw: String): LauncherThemeMode? = when (raw.lowercase(Locale.US).trim()) {
        "oled", "negro", "black" -> LauncherThemeMode.OLED
        "dark", "oscuro", "grafito" -> LauncherThemeMode.DARK
        "light", "claro", "blanco", "dia", "día" -> LauncherThemeMode.LIGHT
        else -> LauncherThemeMode.entries.firstOrNull { it.storageKey == raw.lowercase(Locale.US).trim() }
    }

    fun parseAccent(raw: String): LauncherAccentStyle? =
        LauncherAccentStyle.entries.firstOrNull { it.storageKey == raw.lowercase(Locale.US).trim() }

    fun parseBackground(raw: String): LauncherBackgroundStyle? =
        LauncherBackgroundStyle.entries.firstOrNull { it.storageKey == raw.lowercase(Locale.US).trim() }

    fun parseVisualizer(raw: String): MusicVisualizerStyle? =
        MusicVisualizerStyle.entries.firstOrNull { it.storageKey == raw.lowercase(Locale.US).trim() }

    fun parseOdometerMode(raw: String): OdometerDisplayMode? =
        OdometerDisplayMode.entries.firstOrNull { it.storageKey == raw.lowercase(Locale.US).trim() }

    fun parseOdometerBg(raw: String): OdometerBackgroundStyle? =
        OdometerBackgroundStyle.entries.firstOrNull { it.storageKey == raw.lowercase(Locale.US).trim() }

    fun parseEqPreset(raw: String): EqualizerPreset? =
        EqualizerPreset.entries.firstOrNull { it.id == raw.lowercase(Locale.US).trim() }
}
