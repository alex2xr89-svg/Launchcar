package com.example.launcher

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.roundToInt

enum class EqualizerPreset(val id: String) {
    FLAT("flat"),
    BASS("bass"),
    VOCAL("vocal"),
    ROCK("rock"),
    POP("pop"),
    JAZZ("jazz"),
    ELECTRONIC("electronic"),
    CUSTOM("custom");

    companion object {
        val SELECTABLE_PRESETS: List<EqualizerPreset> = listOf(
            FLAT,
            BASS,
            VOCAL,
            ROCK,
            POP,
            JAZZ,
            ELECTRONIC
        )

        fun fromId(id: String?): EqualizerPreset =
            entries.firstOrNull { it.id == id } ?: FLAT
    }
}

data class CarEqualizerUiState(
    val isEnabled: Boolean = true,
    val presetId: String = EqualizerPreset.FLAT.id,
    val bandLevelsMb: List<Int> = List(5) { 0 },
    val bandCenterFreqsHz: List<Int> = CarEqualizerRepository.DEFAULT_BAND_FREQUENCIES_HZ,
    val minLevelMb: Int = CarEqualizerRepository.DEFAULT_MIN_LEVEL_MB,
    val maxLevelMb: Int = CarEqualizerRepository.DEFAULT_MAX_LEVEL_MB,
    val bassBoostPercent: Int = 0,
    val isHardwareAttached: Boolean = false
)

class CarEqualizerRepository {

    private var hardwareEq: Equalizer? = null
    private var hardwareBassBoost: BassBoost? = null

    private val _eqState = MutableStateFlow(CarEqualizerUiState())
    val eqState: StateFlow<CarEqualizerUiState> = _eqState.asStateFlow()

    init {
        attachAudioEffectsIfNeeded()
    }

    fun applyConfig(
        enabled: Boolean,
        presetId: String,
        bandLevelsMb: List<Int>,
        bassBoostPercent: Int
    ) {
        attachAudioEffectsIfNeeded()
        val current = _eqState.value
        val count = current.bandCenterFreqsHz.size
        val clampedLevels = normalizeBandList(
            raw = bandLevelsMb,
            expectedCount = count,
            minMb = current.minLevelMb,
            maxMb = current.maxLevelMb
        )
        val clampedBass = bassBoostPercent.coerceIn(0, 100)
        val resolvedPreset = EqualizerPreset.fromId(presetId).id

        pushToHardware(
            enabled = enabled,
            bandLevelsMb = clampedLevels,
            bassBoostPercent = clampedBass
        )

        _eqState.value = current.copy(
            isEnabled = enabled,
            presetId = resolvedPreset,
            bandLevelsMb = clampedLevels,
            bassBoostPercent = clampedBass
        )
    }

    fun setEnabled(enabled: Boolean) {
        val current = _eqState.value
        applyConfig(
            enabled = enabled,
            presetId = current.presetId,
            bandLevelsMb = current.bandLevelsMb,
            bassBoostPercent = current.bassBoostPercent
        )
    }

    fun selectPreset(preset: EqualizerPreset) {
        val current = _eqState.value
        val nextBands = if (preset == EqualizerPreset.CUSTOM) {
            current.bandLevelsMb
        } else {
            computePresetBands(
                preset = preset,
                bandFreqsHz = current.bandCenterFreqsHz,
                minMb = current.minLevelMb,
                maxMb = current.maxLevelMb
            )
        }
        val nextBass = when (preset) {
            EqualizerPreset.FLAT -> 0
            EqualizerPreset.BASS -> 45
            EqualizerPreset.ELECTRONIC -> 35
            EqualizerPreset.ROCK -> 25
            EqualizerPreset.POP -> 15
            EqualizerPreset.JAZZ -> 15
            EqualizerPreset.VOCAL -> 0
            EqualizerPreset.CUSTOM -> current.bassBoostPercent
        }
        applyConfig(
            enabled = true,
            presetId = preset.id,
            bandLevelsMb = nextBands,
            bassBoostPercent = nextBass
        )
    }

    fun cyclePreset(): EqualizerPreset {
        val current = EqualizerPreset.fromId(_eqState.value.presetId)
        val cycleOrder = EqualizerPreset.SELECTABLE_PRESETS
        val currentIndex = cycleOrder.indexOf(current)
        val next = if (currentIndex < 0) {
            cycleOrder.first()
        } else {
            cycleOrder[(currentIndex + 1) % cycleOrder.size]
        }
        selectPreset(next)
        return next
    }

    fun setBandLevel(bandIndex: Int, levelMb: Int) {
        val current = _eqState.value
        if (bandIndex !in current.bandLevelsMb.indices) return
        val clamped = clampBandLevel(levelMb, current.minLevelMb, current.maxLevelMb)
        val updated = current.bandLevelsMb.toMutableList()
        updated[bandIndex] = clamped

        applyConfig(
            enabled = current.isEnabled,
            presetId = EqualizerPreset.CUSTOM.id,
            bandLevelsMb = updated,
            bassBoostPercent = current.bassBoostPercent
        )
    }

    fun setBassBoostPercent(percent: Int) {
        val current = _eqState.value
        applyConfig(
            enabled = current.isEnabled,
            presetId = current.presetId,
            bandLevelsMb = current.bandLevelsMb,
            bassBoostPercent = percent.coerceIn(0, 100)
        )
    }

    fun resetFlat() {
        val current = _eqState.value
        applyConfig(
            enabled = true,
            presetId = EqualizerPreset.FLAT.id,
            bandLevelsMb = List(current.bandCenterFreqsHz.size) { 0 },
            bassBoostPercent = 0
        )
    }

    private fun attachAudioEffectsIfNeeded() {
        if (hardwareEq == null) {
            val eq = runCatching { Equalizer(0, 0) }.getOrNull()
            if (eq != null) {
                val range = runCatching { eq.bandLevelRange }.getOrNull()
                val numBands = runCatching { eq.numberOfBands.toInt() }.getOrDefault(0)
                if (range != null && range.size >= 2 && numBands in 3..10) {
                    val minMb = range[0].toInt().coerceAtMost(-300)
                    val maxMb = range[1].toInt().coerceAtLeast(300)
                    val freqs = (0 until numBands).map { idx ->
                        runCatching { (eq.getCenterFreq(idx.toShort()) / 1000).coerceAtLeast(20) }
                            .getOrDefault(DEFAULT_BAND_FREQUENCIES_HZ.getOrElse(idx) { 1000 })
                    }
                    hardwareEq = eq
                    val existing = _eqState.value
                    _eqState.value = existing.copy(
                        bandCenterFreqsHz = freqs,
                        bandLevelsMb = normalizeBandList(existing.bandLevelsMb, numBands, minMb, maxMb),
                        minLevelMb = minMb,
                        maxLevelMb = maxMb,
                        isHardwareAttached = true
                    )
                } else {
                    runCatching { eq.release() }
                }
            }
        }

        if (hardwareBassBoost == null) {
            val bass = runCatching { BassBoost(0, 0) }.getOrNull()
            if (bass != null) {
                val supported = runCatching { bass.strengthSupported }.getOrDefault(false)
                if (supported) {
                    hardwareBassBoost = bass
                } else {
                    runCatching { bass.release() }
                }
            }
        }
    }

    private fun pushToHardware(
        enabled: Boolean,
        bandLevelsMb: List<Int>,
        bassBoostPercent: Int
    ) {
        hardwareEq?.let { eq ->
            runCatching {
                eq.enabled = enabled
                val count = eq.numberOfBands.toInt().coerceAtMost(bandLevelsMb.size)
                for (band in 0 until count) {
                    eq.setBandLevel(band.toShort(), bandLevelsMb[band].toShort())
                }
            }
        }
        hardwareBassBoost?.let { bass ->
            runCatching {
                bass.enabled = enabled && bassBoostPercent > 0
                val strength = ((bassBoostPercent.coerceIn(0, 100)) * 10).toShort()
                bass.setStrength(strength)
            }
        }
    }

    fun release() {
        runCatching { hardwareEq?.release() }
        hardwareEq = null
        runCatching { hardwareBassBoost?.release() }
        hardwareBassBoost = null
    }

    companion object {
        const val DEFAULT_MIN_LEVEL_MB = -1500
        const val DEFAULT_MAX_LEVEL_MB = 1500

        val DEFAULT_BAND_FREQUENCIES_HZ = listOf(60, 230, 910, 3600, 14000)

        private val REFERENCE_BAND_FREQS_HZ = listOf(60, 230, 910, 3600, 14000)

        private val PRESET_NORMALIZED_CURVES: Map<EqualizerPreset, List<Float>> = mapOf(
            EqualizerPreset.FLAT to listOf(0f, 0f, 0f, 0f, 0f),
            EqualizerPreset.BASS to listOf(0.60f, 0.35f, 0.0f, -0.10f, 0.08f),
            EqualizerPreset.VOCAL to listOf(-0.22f, 0.08f, 0.45f, 0.38f, 0.10f),
            EqualizerPreset.ROCK to listOf(0.42f, 0.18f, -0.12f, 0.28f, 0.48f),
            EqualizerPreset.POP to listOf(-0.10f, 0.24f, 0.38f, 0.25f, -0.08f),
            EqualizerPreset.JAZZ to listOf(0.28f, 0.18f, -0.08f, 0.22f, 0.34f),
            EqualizerPreset.ELECTRONIC to listOf(0.52f, 0.24f, -0.18f, 0.20f, 0.44f),
            EqualizerPreset.CUSTOM to listOf(0f, 0f, 0f, 0f, 0f)
        )

        fun clampBandLevel(levelMb: Int, minMb: Int, maxMb: Int): Int =
            levelMb.coerceIn(minMb, maxMb)

        fun normalizeBandList(
            raw: List<Int>,
            expectedCount: Int,
            minMb: Int,
            maxMb: Int
        ): List<Int> = List(expectedCount.coerceAtLeast(1)) { idx ->
            clampBandLevel(raw.getOrElse(idx) { 0 }, minMb, maxMb)
        }

        fun computePresetBands(
            preset: EqualizerPreset,
            bandFreqsHz: List<Int>,
            minMb: Int,
            maxMb: Int
        ): List<Int> {
            val curve = PRESET_NORMALIZED_CURVES[preset] ?: PRESET_NORMALIZED_CURVES.getValue(EqualizerPreset.FLAT)
            if (bandFreqsHz.size == curve.size) {
                return curve.map { factor ->
                    val target = if (factor >= 0f) factor * maxMb else factor * abs(minMb)
                    clampBandLevel(target.roundToInt(), minMb, maxMb)
                }
            }

            // Log-frequency interpolation for stereo HALs with != 5 bands
            val refLogs = REFERENCE_BAND_FREQS_HZ.map { ln(it.toDouble()) }
            return bandFreqsHz.map { freq ->
                val fLog = ln(freq.coerceAtLeast(20).toDouble())
                val factor = interpolateLogCurve(fLog, refLogs, curve)
                val target = if (factor >= 0f) factor * maxMb else factor * abs(minMb)
                clampBandLevel(target.roundToInt(), minMb, maxMb)
            }
        }

        private fun interpolateLogCurve(
            targetLog: Double,
            refLogs: List<Double>,
            values: List<Float>
        ): Float {
            if (targetLog <= refLogs.first()) return values.first()
            if (targetLog >= refLogs.last()) return values.last()
            for (i in 0 until refLogs.size - 1) {
                val x0 = refLogs[i]
                val x1 = refLogs[i + 1]
                if (targetLog in x0..x1) {
                    val t = ((targetLog - x0) / (x1 - x0)).toFloat().coerceIn(0f, 1f)
                    return values[i] + (values[i + 1] - values[i]) * t
                }
            }
            return 0f
        }

        fun serializeBandLevels(levels: List<Int>): String =
            levels.joinToString(",")

        fun deserializeBandLevels(
            raw: String,
            expectedCount: Int,
            minMb: Int,
            maxMb: Int
        ): List<Int> {
            if (raw.isBlank()) return List(expectedCount.coerceAtLeast(1)) { 0 }
            val parsed = raw.split(",").mapNotNull { it.trim().toIntOrNull() }
            return normalizeBandList(parsed, expectedCount, minMb, maxMb)
        }

        fun formatFrequencyLabel(hz: Int): String = when {
            hz >= 1000 -> {
                val khz = hz / 1000f
                if (khz % 1f == 0f) "${khz.toInt()} kHz" else "${((khz * 10f).roundToInt() / 10f)} kHz"
            }
            else -> "$hz Hz"
        }

        fun formatFrequencyCompact(hz: Int): String = when {
            hz >= 1000 -> {
                val khz = hz / 1000f
                if (khz % 1f == 0f) "${khz.toInt()}k" else "${((khz * 10f).roundToInt() / 10f)}k"
            }
            else -> "$hz"
        }

        fun formatDbLabel(mb: Int): String {
            val db = mb / 100.0
            val roundedHalf = (db * 2.0).roundToInt() / 2.0
            val whole = roundedHalf.toInt()
            return when {
                abs(roundedHalf) < 0.05 -> "0 dB"
                roundedHalf % 1.0 == 0.0 -> if (whole > 0) "+$whole dB" else "$whole dB"
                else -> if (roundedHalf > 0) "+$roundedHalf dB" else "$roundedHalf dB"
            }
        }

        fun formatDbCompact(mb: Int): String {
            val db = (mb / 100.0).roundToInt()
            return when {
                db > 0 -> "+$db"
                else -> "$db"
            }
        }
    }
}
