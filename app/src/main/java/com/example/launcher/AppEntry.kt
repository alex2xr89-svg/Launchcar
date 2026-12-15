package com.example.launcher

import java.text.Normalizer

data class AppEntry(
    val packageName: String,
    val activityName: String,
    val label: String,
    val isSystemApp: Boolean
) {
    val normalizedLabel: String = normalizeText(label)

    val sectionLetter: Char = run {
        val first = normalizedLabel.firstOrNull()?.uppercaseChar() ?: '#'
        if (first in 'A'..'Z') first else '#'
    }

    val uniqueKey: String get() = "$packageName/$activityName"

    companion object {
        private val DIACRITICS_REGEX = "\\p{InCombiningDiacriticalMarks}+".toRegex()

        fun normalizeText(input: String): String {
            val normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
            return DIACRITICS_REGEX.replace(normalized, "").lowercase().trim()
        }
    }
}
