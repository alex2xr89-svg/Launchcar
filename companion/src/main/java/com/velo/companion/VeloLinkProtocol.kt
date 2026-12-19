package com.velo.companion

import java.util.Locale
import java.util.UUID

enum class ChatAppType(val key: String, val displayName: String) {
    WHATSAPP("whatsapp", "WhatsApp"),
    MESSENGER("messenger", "Messenger"),
    FACEBOOK("facebook", "Facebook"),
    FACEBOOK_LITE("facebook_lite", "Facebook Lite");

    companion object {
        fun fromPackage(packageName: String?): ChatAppType? = when (packageName) {
            "com.whatsapp", "com.whatsapp.w4b" -> WHATSAPP
            "com.facebook.orca", "com.facebook.mlite" -> MESSENGER
            "com.facebook.katana" -> FACEBOOK
            "com.facebook.lite" -> FACEBOOK_LITE
            else -> null
        }

        fun fromKey(key: String?): ChatAppType =
            entries.firstOrNull { it.key == key } ?: WHATSAPP
    }
}

sealed interface VeloLinkPacket {
    data class MediaUpdate(
        val title: String,
        val artist: String,
        val album: String,
        val positionMs: Long,
        val durationMs: Long,
        val isPlaying: Boolean,
        val playbackSpeed: Float,
        val sourceApp: String,
        val artBase64: String? = null
    ) : VeloLinkPacket

    data class GpsUpdate(
        val latitude: Double,
        val longitude: Double,
        val speedKmh: Float,
        val accuracyMeters: Int,
        val timestampMs: Long
    ) : VeloLinkPacket

    data class ChatNotification(
        val id: String,
        val app: ChatAppType,
        val sender: String,
        val message: String,
        val timestampMs: Long
    ) : VeloLinkPacket

    data class RemoteCommand(
        val action: String,
        val valueMs: Long = 0L
    ) : VeloLinkPacket

    data class BatteryUpdate(
        val percent: Int,
        val isCharging: Boolean,
        val pluggedSource: String,
        val temperatureC: Float,
        val timestampMs: Long
    ) : VeloLinkPacket

    data class SettingUpdate(
        val key: String,
        val value: String
    ) : VeloLinkPacket
}

/**
 * Wire-compatible JSON-line protocol matching the Velo Car Stereo receiver.
 */
object VeloLinkProtocol {
    const val WIFI_PORT = 47471
    const val NSD_SERVICE_TYPE = "_velo._tcp."
    const val NSD_SERVICE_NAME = "VeloAuto"
    val VELO_BT_UUID: UUID = UUID.fromString("a9c6d2e0-7c4b-4b88-9b7a-5e2b8f64c101")

    const val ACTION_PLAY_PAUSE = "play_pause"
    const val ACTION_NEXT = "next"
    const val ACTION_PREV = "prev"
    const val ACTION_REWIND_10 = "rw10"
    const val ACTION_FORWARD_10 = "fw10"
    const val ACTION_SEEK = "seek"
    const val ACTION_GET_CONFIG = "get_cfg"
    const val ACTION_RESET_CARDS = "reset_cards"

    // Real-time dashboard configuration keys
    const val KEY_THEME_MODE = "theme_mode"
    const val KEY_ACCENT_STYLE = "accent_style"
    const val KEY_BACKGROUND_STYLE = "background_style"
    const val KEY_VISUALIZER_STYLE = "visualizer_style"
    const val KEY_CARD_OPACITY = "card_opacity"
    const val KEY_UI_SCALE = "ui_scale"
    const val KEY_ODOMETER_MODE = "odometer_mode"
    const val KEY_ODOMETER_BG = "odometer_bg"
    const val KEY_USE_24H_CLOCK = "use_24h_clock"
    const val KEY_SHOW_ICONS = "show_icons"
    const val KEY_AUTO_LAUNCH_SINGLE = "auto_launch_single"
    const val KEY_START_ON_BOOT = "start_on_boot"
    const val KEY_GPS_SOURCE_MODE = "gps_source_mode"
    const val KEY_AA_LAUNCH_MODE = "aa_launch_mode"
    const val KEY_AA_PACKAGE = "aa_package"
    const val KEY_SHOW_PLAYER = "show_player"
    const val KEY_SHOW_MAPS = "show_maps"
    const val KEY_SHOW_ANDROID_AUTO = "show_android_auto"
    const val KEY_SHOW_ODOMETER = "show_odometer"
    const val KEY_SHOW_NOTIFICATIONS = "show_notifications"
    const val KEY_SHOW_EQUALIZER = "show_equalizer"
    const val KEY_SHOW_CLOCK = "show_clock"
    const val KEY_SHOW_PHOTOS = "show_photos"
    const val KEY_PHOTO_INTERVAL = "photo_interval"
    const val KEY_PHOTOS_PAUSED = "photos_paused"
    const val KEY_EQ_ENABLED = "eq_enabled"
    const val KEY_EQ_PRESET = "eq_preset"
    const val KEY_EQ_BASS_BOOST = "eq_bass_boost"

    fun encode(packet: VeloLinkPacket): String = when (packet) {
        is VeloLinkPacket.MediaUpdate -> buildString(256) {
            append("{\"t\":\"media\"")
            appendStringField("title", packet.title)
            appendStringField("artist", packet.artist)
            appendStringField("album", packet.album)
            append(",\"pos\":").append(packet.positionMs)
            append(",\"dur\":").append(packet.durationMs)
            append(",\"play\":").append(packet.isPlaying)
            append(",\"spd\":").append(String.format(Locale.US, "%.2f", packet.playbackSpeed))
            appendStringField("src", packet.sourceApp)
            if (!packet.artBase64.isNullOrEmpty()) {
                appendStringField("art", packet.artBase64)
            }
            append('}')
        }

        is VeloLinkPacket.GpsUpdate -> buildString(128) {
            append("{\"t\":\"gps\"")
            append(",\"lat\":").append(String.format(Locale.US, "%.6f", packet.latitude))
            append(",\"lon\":").append(String.format(Locale.US, "%.6f", packet.longitude))
            append(",\"spd\":").append(String.format(Locale.US, "%.1f", packet.speedKmh))
            append(",\"acc\":").append(packet.accuracyMeters)
            append(",\"ts\":").append(packet.timestampMs)
            append('}')
        }

        is VeloLinkPacket.ChatNotification -> buildString(192) {
            append("{\"t\":\"chat\"")
            appendStringField("id", packet.id)
            appendStringField("app", packet.app.key)
            appendStringField("sender", packet.sender)
            appendStringField("msg", packet.message)
            append(",\"ts\":").append(packet.timestampMs)
            append('}')
        }

        is VeloLinkPacket.RemoteCommand -> buildString(64) {
            append("{\"t\":\"cmd\"")
            appendStringField("act", packet.action)
            append(",\"val\":").append(packet.valueMs)
            append('}')
        }

        is VeloLinkPacket.BatteryUpdate -> buildString(96) {
            append("{\"t\":\"bat\"")
            append(",\"pct\":").append(packet.percent.coerceIn(0, 100))
            append(",\"chg\":").append(packet.isCharging)
            appendStringField("src", packet.pluggedSource)
            append(",\"tmp\":").append(String.format(Locale.US, "%.1f", packet.temperatureC))
            append(",\"ts\":").append(packet.timestampMs)
            append('}')
        }

        is VeloLinkPacket.SettingUpdate -> buildString(80) {
            append("{\"t\":\"cfg\"")
            appendStringField("k", packet.key)
            appendStringField("v", packet.value)
            append('}')
        }
    }

    fun decode(line: String): VeloLinkPacket? {
        val fields = parseFlatJson(line) ?: return null
        return when (fields["t"]) {
            "cmd" -> {
                val action = fields["act"].orEmpty()
                if (action.isBlank()) return null
                VeloLinkPacket.RemoteCommand(
                    action = action,
                    valueMs = fields["val"]?.toLongOrNull() ?: 0L
                )
            }

            "media" -> VeloLinkPacket.MediaUpdate(
                title = fields["title"].orEmpty(),
                artist = fields["artist"].orEmpty(),
                album = fields["album"].orEmpty(),
                positionMs = fields["pos"]?.toLongOrNull() ?: 0L,
                durationMs = fields["dur"]?.toLongOrNull() ?: 0L,
                isPlaying = fields["play"] == "true",
                playbackSpeed = fields["spd"]?.toFloatOrNull() ?: 1f,
                sourceApp = fields["src"].orEmpty(),
                artBase64 = fields["art"]?.takeIf { it.isNotEmpty() }
            )

            "gps" -> {
                val lat = fields["lat"]?.toDoubleOrNull() ?: return null
                val lon = fields["lon"]?.toDoubleOrNull() ?: return null
                if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
                VeloLinkPacket.GpsUpdate(
                    latitude = lat,
                    longitude = lon,
                    speedKmh = (fields["spd"]?.toFloatOrNull() ?: 0f).coerceIn(0f, 350f),
                    accuracyMeters = (fields["acc"]?.toIntOrNull() ?: 15).coerceAtLeast(0),
                    timestampMs = fields["ts"]?.toLongOrNull() ?: 0L
                )
            }

            "chat" -> {
                val sender = fields["sender"].orEmpty()
                val msg = fields["msg"].orEmpty()
                if (sender.isBlank() || msg.isBlank()) return null
                VeloLinkPacket.ChatNotification(
                    id = fields["id"].orEmpty().ifBlank { "${sender}_${fields["ts"].orEmpty()}" },
                    app = ChatAppType.fromKey(fields["app"]),
                    sender = sender,
                    message = msg,
                    timestampMs = fields["ts"]?.toLongOrNull() ?: 0L
                )
            }

            "bat" -> {
                val pct = fields["pct"]?.toIntOrNull() ?: return null
                if (pct !in 0..100) return null
                VeloLinkPacket.BatteryUpdate(
                    percent = pct,
                    isCharging = fields["chg"] == "true",
                    pluggedSource = fields["src"].orEmpty().ifBlank { "none" },
                    temperatureC = fields["tmp"]?.toFloatOrNull() ?: 0f,
                    timestampMs = fields["ts"]?.toLongOrNull() ?: 0L
                )
            }

            "cfg" -> {
                val key = fields["k"].orEmpty()
                if (key.isBlank()) return null
                VeloLinkPacket.SettingUpdate(
                    key = key,
                    value = fields["v"].orEmpty()
                )
            }

            else -> null
        }
    }

    private fun StringBuilder.appendStringField(key: String, value: String) {
        append(",\"").append(key).append("\":\"")
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code >= 0x20) append(ch)
            }
        }
        append('"')
    }

    internal fun parseFlatJson(raw: String): Map<String, String>? {
        val s = raw.trim()
        if (s.length < 2 || s.first() != '{' || s.last() != '}') return null
        val result = HashMap<String, String>(10)
        var i = 1
        val n = s.length - 1
        while (i < n) {
            while (i < n && (s[i].isWhitespace() || s[i] == ',')) i++
            if (i >= n) break
            if (s[i] != '"') return null
            val (key, afterKey) = readJsonString(s, i) ?: return null
            i = afterKey
            while (i < n && s[i].isWhitespace()) i++
            if (i >= n || s[i] != ':') return null
            i++
            while (i < n && s[i].isWhitespace()) i++
            if (i >= n) return null
            val (value, afterVal) = if (s[i] == '"') {
                readJsonString(s, i) ?: return null
            } else {
                val start = i
                while (i < n && s[i] != ',' && s[i] != '}') i++
                s.substring(start, i).trim() to i
            }
            result[key] = value
            i = afterVal
        }
        return result
    }

    private fun readJsonString(s: String, startQuote: Int): Pair<String, Int>? {
        val sb = StringBuilder()
        var i = startQuote + 1
        val n = s.length
        while (i < n) {
            val ch = s[i]
            if (ch == '"') return sb.toString() to (i + 1)
            if (ch == '\\') {
                i++
                if (i >= n) return null
                when (s[i]) {
                    '"' -> sb.append('"')
                    '\\' -> sb.append('\\')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    '/' -> sb.append('/')
                    else -> sb.append(s[i])
                }
            } else {
                sb.append(ch)
            }
            i++
        }
        return null
    }
}
