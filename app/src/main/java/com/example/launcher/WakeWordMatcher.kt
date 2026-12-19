package com.example.launcher

import java.text.Normalizer
import java.util.Locale

sealed interface WakeWordMatch {
    data object NotMatched : WakeWordMatch
    data class Matched(val command: String) : WakeWordMatch
}

/**
 * Accent- and punctuation-insensitive wake-word matcher for hands-free voice activation.
 * Pure Kotlin so it runs identically on Android and JVM unit tests.
 */
object WakeWordMatcher {

    const val DEFAULT_NAME = "Velo"
    private const val MAX_NAME_LENGTH = 24

    private val LEADING_PREFIXES = setOf(
        "oye", "hey", "hola", "ok", "okay", "dime", "mira", "buenos", "buenas", "dias", "tardes", "noches"
    )

    fun sanitizeName(raw: String): String {
        val cleaned = raw.trim().replace(Regex("\\s+"), " ")
        return if (cleaned.isBlank()) DEFAULT_NAME else cleaned.take(MAX_NAME_LENGTH).trim()
    }

    fun normalize(raw: String): String {
        val nfd = Normalizer.normalize(raw.lowercase(Locale.getDefault()), Normalizer.Form.NFD)
        return nfd
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun extractCommand(transcript: String, wakeName: String): WakeWordMatch {
        val cleanName = sanitizeName(wakeName)
        val normName = normalize(cleanName)
        if (normName.isBlank()) return WakeWordMatch.NotMatched

        val rawTrimmed = transcript.trim()
        if (rawTrimmed.isEmpty()) return WakeWordMatch.NotMatched

        val nameTokens = normName.split(' ').filter { it.isNotBlank() }
        val rawTokens = rawTrimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
        val normTokens = rawTokens.map { normalize(it) }

        if (normTokens.size < nameTokens.size) return WakeWordMatch.NotMatched

        // Allow optional polite/greeting prefix tokens before the wake word (up to 3 words).
        val maxStart = (normTokens.size - nameTokens.size).coerceAtMost(3)
        for (start in 0..maxStart) {
            if (start > 0 && normTokens[start - 1] !in LEADING_PREFIXES && start > 1) {
                continue
            }
            var matches = true
            for (j in nameTokens.indices) {
                if (normTokens[start + j] != nameTokens[j]) {
                    matches = false
                    break
                }
            }
            if (matches) {
                val commandStartIndex = start + nameTokens.size
                val command = if (commandStartIndex < rawTokens.size) {
                    rawTokens.subList(commandStartIndex, rawTokens.size)
                        .joinToString(" ")
                        .trimStart(',', '.', ';', ':', '-', ' ', '¡', '¿')
                        .trim()
                } else {
                    ""
                }
                return WakeWordMatch.Matched(command)
            }
        }
        return WakeWordMatch.NotMatched
    }
}
