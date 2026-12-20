package com.example.launcher

import android.content.ComponentCallbacks2
import android.util.Log
import android.util.LruCache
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

private const val TAG = "LyricsTranslateAI"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_LINES_PER_BATCH = 50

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

data class LyricsTranslationResult(
    val isAlreadySpanish: Boolean,
    val translatedLines: List<String>
)

class LyricsTranslationRepository {

    private val cache = LruCache<String, LyricsTranslationResult>(8)

    private val translationSchema = Schema.obj(
        properties = mapOf(
            "isAlreadySpanish" to Schema.boolean(
                description = "true si la mayoría de la letra ya está en español; false si está en otro idioma y requiere traducción."
            ),
            "translations" to Schema.array(
                items = Schema.string(),
                description = "Lista de líneas traducidas al español natural, en el mismo orden y con exactamente la misma cantidad de elementos que la entrada. Si isAlreadySpanish es true, devuelve una lista vacía."
            )
        )
    )

    private val systemInstructionContent: Content = content("system") {
        text(
            "Eres un traductor experto de letras de canciones al español natural y fiel al significado. " +
                "Recibirás un arreglo numerado de versos de una canción. " +
                "Si la canción ya está principalmente en español, marca isAlreadySpanish=true y deja translations vacío. " +
                "Si está en otro idioma (inglés, japonés, coreano, portugués, francés, italiano, etc.), " +
                "marca isAlreadySpanish=false y traduce CADA verso al español natural manteniendo exactamente " +
                "el mismo número de elementos en translations y el mismo orden (1 a 1). " +
                "No combines ni elimines versos, no agregues numeración ni notas extra."
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = translationSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemInstructionContent
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW keeps latency low safely.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    fun getCached(trackKey: String): LyricsTranslationResult? = cache.get(trackKey)

    fun evict(trackKey: String) {
        cache.remove(trackKey)
    }

    fun trimMemory(level: Int) {
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN ||
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW
        ) {
            cache.evictAll()
        }
    }

    fun clearCache() {
        cache.evictAll()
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
            Log.w(TAG, "Primary translation model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary translation model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun translateLyricsToSpanish(
        trackKey: String,
        originalLines: List<String>,
        forceRefresh: Boolean = false
    ): LyricsTranslationResult {
        if (originalLines.isEmpty()) {
            return LyricsTranslationResult(isAlreadySpanish = true, translatedLines = emptyList())
        }
        if (!forceRefresh) {
            cache.get(trackKey)?.let { cached ->
                if (cached.isAlreadySpanish || cached.translatedLines.size == originalLines.size) {
                    return cached
                }
            }
        }

        val batches = originalLines.chunked(MAX_LINES_PER_BATCH)
        val allTranslations = ArrayList<String>(originalLines.size)
        var detectedSpanish = false

        for ((batchIdx, batch) in batches.withIndex()) {
            val prompt = buildBatchPrompt(batch)
            val rawJson = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }
            if (rawJson.isBlank()) {
                throw IllegalStateException("La traducción no devolvió contenido.")
            }
            val parsed = parseTranslationJson(rawJson, batch.size)
            if (batchIdx == 0 && parsed.isAlreadySpanish) {
                detectedSpanish = true
                break
            }
            allTranslations.addAll(parsed.translatedLines)
        }

        val result = if (detectedSpanish) {
            LyricsTranslationResult(isAlreadySpanish = true, translatedLines = emptyList())
        } else {
            LyricsTranslationResult(
                isAlreadySpanish = false,
                translatedLines = normalizeTranslatedLines(allTranslations, originalLines.size)
            )
        }
        cache.put(trackKey, result)
        return result
    }

    private fun buildBatchPrompt(lines: List<String>): String = buildString {
        append("Traduce exactamente ").append(lines.size)
            .append(" líneas de canción al español natural. ")
            .append("Devuelve un arreglo 'translations' de exactamente ").append(lines.size)
            .append(" elementos alineados 1 a 1:\n")
        lines.forEachIndexed { idx, line ->
            append(idx + 1).append(". ").append(line).append('\n')
        }
    }

    companion object {
        fun parseTranslationJson(rawJson: String, expectedCount: Int): LyricsTranslationResult {
            val json = JSONObject(rawJson)
            val isAlreadySpanish = json.optBoolean("isAlreadySpanish", false)
            if (isAlreadySpanish) {
                return LyricsTranslationResult(isAlreadySpanish = true, translatedLines = emptyList())
            }
            val arr = json.optJSONArray("translations")
                ?: throw IllegalStateException("Formato de traducción inválido.")
            val list = ArrayList<String>(arr.length())
            for (i in 0 until arr.length()) {
                list.add(arr.optString(i).trim())
            }
            return LyricsTranslationResult(
                isAlreadySpanish = false,
                translatedLines = normalizeTranslatedLines(list, expectedCount)
            )
        }

        fun normalizeTranslatedLines(lines: List<String>, expectedCount: Int): List<String> {
            if (expectedCount <= 0) return emptyList()
            if (lines.size == expectedCount) return lines
            return if (lines.size > expectedCount) {
                lines.take(expectedCount)
            } else {
                lines + List(expectedCount - lines.size) { "" }
            }
        }
    }
}
