package com.example.launcher

import java.util.Locale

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

    data class PhotoUpload(
        val id: String,
        val jpegBase64: String,
        val clearFirst: Boolean = false,
        val isLast: Boolean = true
    ) : VeloLinkPacket

    data class RouteUpdate(
        val destinationName: String,
        val destLat: Double,
        val destLon: Double,
        val originLat: Double? = null,
        val originLon: Double? = null,
        val originName: String = "",
        val distanceMeters: Double = 0.0,
        val durationSeconds: Double = 0.0,
        val routeIndex: Int = 0,
        val label: String = "",
        val polyline: String = "",
        val clear: Boolean = false
    ) : VeloLinkPacket
}

/**
 * Compact, zero-allocation-overhead JSON-line wire protocol for Velo Phone <-> Car Stereo link.
 * Pure Kotlin so it runs identically on Android and JVM unit tests.
 */
object VeloLinkProtocol {

    const val ACTION_PLAY_PAUSE = "play_pause"
    const val ACTION_NEXT = "next"
    const val ACTION_PREV = "prev"
    const val ACTION_REWIND_10 = "rw10"
    const val ACTION_FORWARD_10 = "fw10"
    const val ACTION_SEEK = "seek"
    const val ACTION_GET_CONFIG = "get_cfg"
    const val ACTION_RESET_CARDS = "reset_cards"
    const val ACTION_CLEAR_PHOTOS = "clear_photos"
    const val ACTION_CLEAR_ROUTE = "clear_route"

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

        is VeloLinkPacket.PhotoUpload -> buildString(packet.jpegBase64.length + 96) {
            append("{\"t\":\"photo\"")
            appendStringField("id", packet.id)
            appendStringField("b64", packet.jpegBase64)
            append(",\"clr\":").append(packet.clearFirst)
            append(",\"last\":").append(packet.isLast)
            append('}')
        }

        is VeloLinkPacket.RouteUpdate -> buildString(packet.polyline.length + 180) {
            append("{\"t\":\"route\"")
            appendStringField("name", packet.destinationName)
            append(",\"dlat\":").append(String.format(Locale.US, "%.6f", packet.destLat))
            append(",\"dlon\":").append(String.format(Locale.US, "%.6f", packet.destLon))
            if (packet.originLat != null && packet.originLon != null) {
                append(",\"olat\":").append(String.format(Locale.US, "%.6f", packet.originLat))
                append(",\"olon\":").append(String.format(Locale.US, "%.6f", packet.originLon))
            }
            if (packet.originName.isNotEmpty()) {
                appendStringField("oname", packet.originName)
            }
            append(",\"dist\":").append(String.format(Locale.US, "%.1f", packet.distanceMeters.coerceAtLeast(0.0)))
            append(",\"dur\":").append(String.format(Locale.US, "%.1f", packet.durationSeconds.coerceAtLeast(0.0)))
            append(",\"idx\":").append(packet.routeIndex.coerceAtLeast(0))
            if (packet.label.isNotEmpty()) {
                appendStringField("lbl", packet.label)
            }
            if (packet.polyline.isNotEmpty()) {
                appendStringField("poly", packet.polyline)
            }
            append(",\"clr\":").append(packet.clear)
            append('}')
        }
    }

    fun decode(line: String): VeloLinkPacket? {
        val fields = parseFlatJson(line) ?: return null
        return when (fields["t"]) {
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

            "cmd" -> {
                val action = fields["act"].orEmpty()
                if (action.isBlank()) return null
                VeloLinkPacket.RemoteCommand(
                    action = action,
                    valueMs = fields["val"]?.toLongOrNull() ?: 0L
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

            "photo" -> {
                val id = fields["id"].orEmpty()
                val b64 = fields["b64"].orEmpty()
                if (id.isBlank() || b64.isBlank()) return null
                VeloLinkPacket.PhotoUpload(
                    id = id,
                    jpegBase64 = b64,
                    clearFirst = fields["clr"] == "true",
                    isLast = fields["last"] != "false"
                )
            }

            "route" -> {
                val clear = fields["clr"] == "true"
                val destLat = fields["dlat"]?.toDoubleOrNull() ?: if (clear) 0.0 else return null
                val destLon = fields["dlon"]?.toDoubleOrNull() ?: if (clear) 0.0 else return null
                if (!clear && (destLat !in -90.0..90.0 || destLon !in -180.0..180.0)) return null
                val originLat = fields["olat"]?.toDoubleOrNull()?.takeIf { it in -90.0..90.0 }
                val originLon = fields["olon"]?.toDoubleOrNull()?.takeIf { it in -180.0..180.0 }
                val name = fields["name"].orEmpty()
                if (!clear && name.isBlank()) return null
                VeloLinkPacket.RouteUpdate(
                    destinationName = name,
                    destLat = destLat,
                    destLon = destLon,
                    originLat = if (originLat != null && originLon != null) originLat else null,
                    originLon = if (originLat != null && originLon != null) originLon else null,
                    originName = fields["oname"].orEmpty(),
                    distanceMeters = (fields["dist"]?.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                    durationSeconds = (fields["dur"]?.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                    routeIndex = (fields["idx"]?.toIntOrNull() ?: 0).coerceAtLeast(0),
                    label = fields["lbl"].orEmpty(),
                    polyline = fields["poly"].orEmpty(),
                    clear = clear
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

        fun skipWs() {
            while (i < n && (s[i] == ' ' || s[i] == '\t' || s[i] == '\r' || s[i] == '\n')) i++
        }

        fun readString(): String? {
            if (i >= n || s[i] != '"') return null
            i++
            val sb = StringBuilder(32)
            while (i < n) {
                val ch = s[i++]
                if (ch == '"') return sb.toString()
                if (ch == '\\' && i < n) {
                    when (val esc = s[i++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> if (i + 4 <= n) {
                            val code = s.substring(i, i + 4).toIntOrNull(16)
                            if (code != null) sb.append(code.toChar())
                            i += 4
                        }
                        else -> sb.append(esc)
                    }
                } else {
                    sb.append(ch)
                }
            }
            return null
        }

        while (i < n) {
            skipWs()
            if (i >= n) break
            if (s[i] == ',') {
                i++
                continue
            }
            val key = readString() ?: return null
            skipWs()
            if (i >= n || s[i] != ':') return null
            i++
            skipWs()
            if (i >= n) return null
            val value = if (s[i] == '"') {
                readString() ?: return null
            } else {
                val start = i
                while (i < n && s[i] != ',' && s[i] != '}') i++
                s.substring(start, i).trim()
            }
            result[key] = value
        }
        return result
    }
}
