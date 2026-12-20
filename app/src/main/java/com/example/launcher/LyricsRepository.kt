package com.example.launcher

import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import kotlin.math.roundToLong

data class LyricLine(
    val timestampMs: Long?,
    val text: String
)

sealed interface LyricsUiState {
    data object Idle : LyricsUiState
    data class Loading(val trackKey: String) : LyricsUiState
    data class Available(
        val trackKey: String,
        val lines: List<LyricLine>,
        val isSynced: Boolean,
        val source: String,
        val translatedLines: List<String> = emptyList(),
        val isTranslating: Boolean = false,
        val isAlreadySpanish: Boolean = false,
        val translationError: String? = null
    ) : LyricsUiState
    data class NotFound(val trackKey: String) : LyricsUiState
    data class Error(val trackKey: String) : LyricsUiState
}

data class NormalizedTrackQuery(
    val artist: String,
    val title: String
)

class LyricsRepository {

    private val cache = LruCache<String, LyricsUiState>(6)

    fun trimMemory(level: Int) {
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN ||
            level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW
        ) {
            cache.evictAll()
        }
    }

    fun clearCache() {
        cache.evictAll()
    }

    suspend fun fetchLyrics(
        rawTitle: String?,
        rawArtist: String?,
        rawAlbum: String?,
        durationMs: Long,
        forceRefresh: Boolean = false
    ): LyricsUiState {
        val trackKey = buildTrackKey(rawTitle, rawArtist)
        if (trackKey.isEmpty()) return LyricsUiState.Idle

        if (!forceRefresh) {
            cache.get(trackKey)?.let { cached ->
                if (cached !is LyricsUiState.Error) return cached
            }
        }

        val query = normalizeTrackQuery(rawTitle.orEmpty(), rawArtist.orEmpty())
        if (query.title.isBlank()) {
            return LyricsUiState.NotFound(trackKey)
        }

        val result = withContext(Dispatchers.IO) {
            fetchFromProviders(
                trackKey = trackKey,
                query = query,
                album = rawAlbum?.trim().orEmpty(),
                durationSec = (durationMs / 1000L).takeIf { it > 0L }
            )
        }

        if (result is LyricsUiState.Available || result is LyricsUiState.NotFound) {
            cache.put(trackKey, result)
        }
        return result
    }

    private fun fetchFromProviders(
        trackKey: String,
        query: NormalizedTrackQuery,
        album: String,
        durationSec: Long?
    ): LyricsUiState {
        var hadNetworkError = false

        // 1. LRCLIB exact match (returns synced LRC + plain lyrics)
        if (query.artist.isNotBlank()) {
            val params = buildString {
                append("track_name=").append(urlEncode(query.title))
                append("&artist_name=").append(urlEncode(query.artist))
                if (album.isNotBlank()) {
                    append("&album_name=").append(urlEncode(album))
                }
                if (durationSec != null) {
                    append("&duration=").append(durationSec)
                }
            }
            when (val response = httpGet("https://lrclib.net/api/get?$params")) {
                is HttpResult.Success -> {
                    parseLrcLibObject(trackKey, JSONObject(response.body))?.let { return it }
                }
                is HttpResult.NetworkFailure -> hadNetworkError = true
                HttpResult.NotFound -> Unit
            }
        }

        // 2. LRCLIB search fallback (great for YouTube video titles with channel names)
        val searchTerm = listOf(query.artist, query.title)
            .filter { it.isNotBlank() }
            .joinToString(" ")
        if (searchTerm.isNotBlank()) {
            when (val response = httpGet("https://lrclib.net/api/search?q=${urlEncode(searchTerm)}")) {
                is HttpResult.Success -> {
                    val array = JSONArray(response.body)
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        val parsed = parseLrcLibObject(trackKey, obj)
                        if (parsed != null) return parsed
                    }
                }
                is HttpResult.NetworkFailure -> hadNetworkError = true
                HttpResult.NotFound -> Unit
            }
        }

        // 3. Secondary plain-lyrics fallback via lyrics.ovh
        if (query.artist.isNotBlank()) {
            val encodedArtist = urlEncodePathSegment(query.artist)
            val encodedTitle = urlEncodePathSegment(query.title)
            when (val response = httpGet("https://api.lyrics.ovh/v1/$encodedArtist/$encodedTitle")) {
                is HttpResult.Success -> {
                    val json = JSONObject(response.body)
                    val lyrics = json.optString("lyrics").trim()
                    if (lyrics.isNotEmpty()) {
                        val lines = parsePlainLyrics(lyrics)
                        if (lines.isNotEmpty()) {
                            return LyricsUiState.Available(
                                trackKey = trackKey,
                                lines = lines,
                                isSynced = false,
                                source = "Lyrics.ovh"
                            )
                        }
                    }
                }
                is HttpResult.NetworkFailure -> hadNetworkError = true
                HttpResult.NotFound -> Unit
            }
        }

        return if (hadNetworkError) LyricsUiState.Error(trackKey) else LyricsUiState.NotFound(trackKey)
    }

    private fun parseLrcLibObject(trackKey: String, obj: JSONObject): LyricsUiState.Available? {
        if (obj.optBoolean("instrumental", false)) return null
        val synced = obj.optString("syncedLyrics").takeIf { it.isNotBlank() && it != "null" }
        if (synced != null) {
            val parsedLines = parseSyncedLrc(synced)
            if (parsedLines.isNotEmpty()) {
                return LyricsUiState.Available(
                    trackKey = trackKey,
                    lines = parsedLines,
                    isSynced = true,
                    source = "LRCLIB"
                )
            }
        }
        val plain = obj.optString("plainLyrics").takeIf { it.isNotBlank() && it != "null" }
        if (plain != null) {
            val parsedLines = parsePlainLyrics(plain)
            if (parsedLines.isNotEmpty()) {
                return LyricsUiState.Available(
                    trackKey = trackKey,
                    lines = parsedLines,
                    isSynced = false,
                    source = "LRCLIB"
                )
            }
        }
        return null
    }

    private fun httpGet(urlString: String): HttpResult {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", "VeloCarLauncher/1.0 (Android)")
                setRequestProperty("Accept", "application/json")
            }
            val code = connection.responseCode
            when (code) {
                in 200..299 -> {
                    val body = BufferedReader(InputStreamReader(connection.inputStream, StandardCharsets.UTF_8)).use {
                        it.readText()
                    }
                    HttpResult.Success(body)
                }
                404 -> HttpResult.NotFound
                else -> HttpResult.NetworkFailure
            }
        } catch (_: Exception) {
            HttpResult.NetworkFailure
        } finally {
            connection?.disconnect()
        }
    }

    private fun urlEncode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    private fun urlEncodePathSegment(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")

    private sealed interface HttpResult {
        data class Success(val body: String) : HttpResult
        data object NotFound : HttpResult
        data object NetworkFailure : HttpResult
    }

    companion object {
        private val LRC_LINE_REGEX = Regex("""^((?:\[\d{1,3}:\d{2}(?:[.:]\d{1,3})?])+)(.*)$""")
        private val LRC_TAG_REGEX = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
        private val YOUTUBE_TAG_REGEX = Regex(
            """(\(|\[)[^(\[\])]*?(official|video|audio|lyric|lyrics|letra|hd|4k|hq|visualizer|music video|en vivo|live|remaster|explicit)[^(\[\])]*?(\)|\])""",
            RegexOption.IGNORE_CASE
        )
        private val FEAT_REGEX = Regex("""(\(|\[)?\b(feat\.?|ft\.?|con)\b[^)\]]*(\)|\])?""", RegexOption.IGNORE_CASE)
        private val TOPIC_SUFFIX_REGEX = Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE)
        private val VEVO_SUFFIX_REGEX = Regex("""vevo$""", RegexOption.IGNORE_CASE)

        fun buildTrackKey(title: String?, artist: String?): String {
            val cleanTitle = title?.trim().orEmpty()
            if (cleanTitle.isEmpty()) return ""
            val cleanArtist = artist?.trim().orEmpty()
            return "$cleanArtist|$cleanTitle"
        }

        fun normalizeTrackQuery(rawTitle: String, rawArtist: String): NormalizedTrackQuery {
            var title = cleanTitleSegment(rawTitle)
            var artist = cleanArtistSegment(rawArtist)

            // YouTube titles often embed "Artist - Song Title"
            val dashParts = title.split(" - ", limit = 2)
            if (dashParts.size == 2) {
                val left = dashParts[0].trim()
                val right = dashParts[1].trim()
                if (left.isNotEmpty() && right.isNotEmpty()) {
                    if (artist.isBlank() ||
                        artist.equals(left, ignoreCase = true) ||
                        artist.contains("YouTube", ignoreCase = true)
                    ) {
                        artist = left
                        title = right
                    }
                }
            }

            title = cleanTitleSegment(title)
            return NormalizedTrackQuery(artist = artist, title = title)
        }

        private fun cleanTitleSegment(input: String): String {
            var s = input.trim()
            if (s.contains("|")) {
                s = s.substringBefore("|").trim()
            }
            s = YOUTUBE_TAG_REGEX.replace(s, " ")
            s = FEAT_REGEX.replace(s, " ")
            return s.replace(Regex("""\s{2,}"""), " ").trim()
        }

        private fun cleanArtistSegment(input: String): String {
            var s = input.trim()
            s = TOPIC_SUFFIX_REGEX.replace(s, "")
            s = VEVO_SUFFIX_REGEX.replace(s, "")
            s = FEAT_REGEX.replace(s, " ")
            return s.replace(Regex("""\s{2,}"""), " ").trim()
        }

        fun parseSyncedLrc(raw: String): List<LyricLine> {
            val result = mutableListOf<LyricLine>()
            for (rawLine in raw.lines()) {
                val trimmed = rawLine.trim()
                if (trimmed.isEmpty()) continue
                val match = LRC_LINE_REGEX.matchEntire(trimmed) ?: continue
                val tagsPart = match.groupValues[1]
                val lyricText = match.groupValues[2].trim()
                if (lyricText.isEmpty()) continue

                val timestamps = LRC_TAG_REGEX.findAll(tagsPart).mapNotNull { tag ->
                    val min = tag.groupValues[1].toLongOrNull() ?: return@mapNotNull null
                    val sec = tag.groupValues[2].toLongOrNull() ?: return@mapNotNull null
                    val fracStr = tag.groupValues[3]
                    val ms = when (fracStr.length) {
                        0 -> 0L
                        1 -> fracStr.toLong() * 100L
                        2 -> fracStr.toLong() * 10L
                        else -> fracStr.take(3).toLong()
                    }
                    (min * 60_000L) + (sec * 1_000L) + ms
                }.toList()

                timestamps.forEach { ts ->
                    result.add(LyricLine(timestampMs = ts, text = lyricText))
                }
            }
            return result.sortedBy { it.timestampMs ?: 0L }
        }

        fun parsePlainLyrics(raw: String): List<LyricLine> {
            return raw.lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { LyricLine(timestampMs = null, text = it) }
        }

        fun findActiveLineIndex(lines: List<LyricLine>, positionMs: Long): Int {
            if (lines.isEmpty()) return -1
            var active = -1
            for (i in lines.indices) {
                val ts = lines[i].timestampMs ?: continue
                if (ts <= positionMs + 350L) {
                    active = i
                } else {
                    break
                }
            }
            return active
        }

        fun resolveSingleLineIndex(
            lines: List<LyricLine>,
            isSynced: Boolean,
            positionMs: Long,
            durationMs: Long,
            fallbackStepIndex: Int = 0
        ): Int {
            if (lines.isEmpty()) return -1
            if (isSynced) {
                val active = findActiveLineIndex(lines, positionMs)
                return if (active >= 0) active else 0
            }
            if (durationMs > 0L) {
                val clampedPos = positionMs.coerceIn(0L, durationMs)
                val fraction = clampedPos.toFloat() / durationMs.toFloat()
                return (fraction * (lines.size - 1)).toInt().coerceIn(0, lines.lastIndex)
            }
            return fallbackStepIndex.coerceIn(0, lines.lastIndex)
        }
    }
}
