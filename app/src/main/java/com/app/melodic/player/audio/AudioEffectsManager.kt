package com.app.melodic.player.audio

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import com.app.melodic.player.data.CatalogData
import com.app.melodic.player.model.AudioEngineSettings
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.roundToInt

class AudioEffectsManager {
    private var currentSessionId: Int = 0
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var lastSettings: AudioEngineSettings = AudioEngineSettings()

    fun attachToSession(sessionId: Int) {
        if (sessionId <= 0 || sessionId == currentSessionId) return
        release()
        currentSessionId = sessionId
        equalizer = runCatching { Equalizer(0, sessionId) }.getOrNull()
        bassBoost = runCatching { BassBoost(0, sessionId) }.getOrNull()
        virtualizer = runCatching { Virtualizer(0, sessionId) }.getOrNull()
        loudnessEnhancer = runCatching { LoudnessEnhancer(sessionId) }.getOrNull()
        applySettings(lastSettings)
    }

    fun applySettings(settings: AudioEngineSettings) {
        lastSettings = settings
        val eq = equalizer
        if (eq != null) {
            runCatching {
                eq.enabled = settings.eqEnabled
                val bands = eq.numberOfBands.toInt()
                val range = eq.bandLevelRange
                val minMb = range[0].toInt()
                val maxMb = range[1].toInt()
                val gains = if (settings.eqGainsDb.size == 32) settings.eqGainsDb else List(32) { 0f }

                for (b in 0 until bands) {
                    val centerHz = eq.getCenterFreq(b.toShort()) / 1000f
                    val gainDb = sampleCurveAtHz(gains, centerHz) + settings.preampDb
                    val targetMb = (gainDb * 100f).roundToInt().coerceIn(minMb, maxMb).toShort()
                    eq.setBandLevel(b.toShort(), targetMb)
                }
            }
        }

        bassBoost?.let { bb ->
            runCatching {
                val strength = settings.bassBoostStrength.coerceIn(0, 1000).toShort()
                bb.enabled = strength > 0
                if (bb.strengthSupported) bb.setStrength(strength)
            }
        }

        virtualizer?.let { vz ->
            runCatching {
                val strength = settings.virtualizerStrength.coerceIn(0, 1000).toShort()
                vz.enabled = strength > 0
                if (vz.strengthSupported) vz.setStrength(strength)
            }
        }

        loudnessEnhancer?.let { le ->
            runCatching {
                val gainMb = settings.loudnessGainMb.coerceIn(0, 1200)
                le.enabled = gainMb > 0
                le.setTargetGain(gainMb)
            }
        }
    }

    private fun sampleCurveAtHz(gains32: List<Float>, targetHz: Float): Float {
        val freqs = CatalogData.EQ_FREQUENCIES
        val logTarget = ln(targetHz.coerceIn(freqs.first(), freqs.last()))
        var nearestIdx = 0
        var bestDist = Float.MAX_VALUE
        for (i in freqs.indices) {
            val d = abs(ln(freqs[i]) - logTarget)
            if (d < bestDist) {
                bestDist = d
                nearestIdx = i
            }
        }
        return gains32.getOrElse(nearestIdx) { 0f }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
        currentSessionId = 0
    }
}
