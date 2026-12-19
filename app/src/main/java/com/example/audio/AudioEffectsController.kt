package com.example.audio

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

/**
 * Safely manages hardware audio effects (5-band Equalizer, BassBoost, Virtualizer)
 * bound to ExoPlayer's audio session ID, gracefully falling back if unsupported by the device.
 */
object AudioEffectsController {
    private val _state = MutableStateFlow(AudioEffectState())
    val state: StateFlow<AudioEffectState> = _state.asStateFlow()

    private var attachedSessionId: Int = 0
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loadedPrefs = false

    private fun ensureLoaded(context: Context?) {
        if (!loadedPrefs && context != null) {
            loadedPrefs = true
            _state.value = AudioLibraryPrefs.loadEqState(context)
        }
    }

    fun attachToSession(context: Context, sessionId: Int) {
        ensureLoaded(context)
        if (sessionId <= 0 || sessionId == attachedSessionId) return
        release()
        attachedSessionId = sessionId

        var eqAvailable = false
        var labels = _state.value.bandLabels
        var bandCount = 5

        runCatching {
            val eq = Equalizer(0, sessionId)
            equalizer = eq
            eqAvailable = true
            bandCount = eq.numberOfBands.toInt().coerceIn(3, 10)
            labels = (0 until bandCount).map { idx ->
                val hz = eq.getCenterFreq(idx.toShort()) / 1000
                if (hz >= 1000) {
                    if (hz % 1000 == 0) "${hz / 1000}kHz" else String.format("%.1fk", hz / 1000f)
                } else {
                    "${hz}Hz"
                }
            }
        }
        runCatching {
            bassBoost = BassBoost(0, sessionId)
        }
        runCatching {
            virtualizer = Virtualizer(0, sessionId)
        }

        _state.update { cur ->
            val resizedBands = if (cur.bandLevels.size == bandCount) {
                cur.bandLevels
            } else {
                List(bandCount) { i ->
                    cur.bandLevels.getOrElse(
                        ((i.toFloat() / bandCount) * cur.bandLevels.size).toInt().coerceIn(0, cur.bandLevels.lastIndex)
                    ) { 0f }
                }
            }
            cur.copy(
                available = eqAvailable || bassBoost != null || virtualizer != null,
                bandLabels = labels,
                bandLevels = resizedBands
            )
        }
        applyAllEffects()
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        _state.update { it.copy(enabled = enabled) }
        applyAllEffects()
        AudioLibraryPrefs.saveEqState(context, _state.value)
    }

    fun applyPreset(context: Context, preset: EqPreset) {
        ensureLoaded(context)
        val targetCount = _state.value.bandLevels.size.coerceAtLeast(1)
        val mappedGains = List(targetCount) { i ->
            val srcIdx = ((i.toFloat() / targetCount) * preset.bandGains.size).toInt()
                .coerceIn(0, preset.bandGains.lastIndex)
            preset.bandGains[srcIdx]
        }
        _state.update {
            it.copy(
                enabled = true,
                preset = preset,
                bandLevels = mappedGains,
                bassBoost = preset.bassBoost,
                virtualizer = preset.virtualizer
            )
        }
        applyAllEffects()
        AudioLibraryPrefs.saveEqState(context, _state.value)
    }

    fun setBandLevel(context: Context, bandIndex: Int, normalizedGain: Float) {
        ensureLoaded(context)
        val clamped = normalizedGain.coerceIn(-1f, 1f)
        _state.update { cur ->
            if (bandIndex !in cur.bandLevels.indices) cur
            else {
                val updated = cur.bandLevels.toMutableList().also { it[bandIndex] = clamped }
                cur.copy(enabled = true, preset = EqPreset.CUSTOM, bandLevels = updated)
            }
        }
        applyAllEffects()
        AudioLibraryPrefs.saveEqState(context, _state.value)
    }

    fun setBassBoost(context: Context, amount: Float) {
        ensureLoaded(context)
        _state.update {
            it.copy(enabled = true, preset = EqPreset.CUSTOM, bassBoost = amount.coerceIn(0f, 1f))
        }
        applyAllEffects()
        AudioLibraryPrefs.saveEqState(context, _state.value)
    }

    fun setVirtualizer(context: Context, amount: Float) {
        ensureLoaded(context)
        _state.update {
            it.copy(enabled = true, preset = EqPreset.CUSTOM, virtualizer = amount.coerceIn(0f, 1f))
        }
        applyAllEffects()
        AudioLibraryPrefs.saveEqState(context, _state.value)
    }

    private fun applyAllEffects() {
        val cur = _state.value
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = cur.enabled
                val range = eq.bandLevelRange
                if (range.size >= 2) {
                    val minMb = range[0].toInt()
                    val maxMb = range[1].toInt()
                    val bands = eq.numberOfBands.toInt()
                    for (i in 0 until bands) {
                        val norm = cur.bandLevels.getOrElse(i) { 0f }.coerceIn(-1f, 1f)
                        val level = if (norm >= 0f) {
                            (norm * maxMb).roundToInt()
                        } else {
                            (-norm * minMb).roundToInt()
                        }.coerceIn(minMb, maxMb)
                        eq.setBandLevel(i.toShort(), level.toShort())
                    }
                }
            }
        }
        runCatching {
            bassBoost?.let { bb ->
                bb.enabled = cur.enabled && cur.bassBoost > 0.01f
                if (bb.strengthSupported) {
                    bb.setStrength((cur.bassBoost * 1000f).roundToInt().coerceIn(0, 1000).toShort())
                }
            }
        }
        runCatching {
            virtualizer?.let { v ->
                v.enabled = cur.enabled && cur.virtualizer > 0.01f
                if (v.strengthSupported) {
                    v.setStrength((cur.virtualizer * 1000f).roundToInt().coerceIn(0, 1000).toShort())
                }
            }
        }
    }

    fun release() {
        attachedSessionId = 0
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
    }
}
