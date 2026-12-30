package com.jeiziproductions.yipyip.otaku.ui.player

import android.media.audiofx.AudioEffect
import android.media.audiofx.LoudnessEnhancer
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import com.jeiziproductions.yipyip.otaku.core.player.VolumeBoostLogic
import com.jeiziproductions.yipyip.otaku.core.player.VolumeBoostMode

/**
 * Lifecycle-safe volume boost controller coordinating a single active amplification engine:
 *
 * 1. Primary: [VolumeBoostAudioProcessor] (Media3 decoded PCM gain + soft limiter).
 *    Device-independent, smooth, and unaffected by OEM audio effect quirks.
 * 2. Fallback: Android [LoudnessEnhancer] attached to the ExoPlayer audio session,
 *    with strict `hasControl()` and `AudioEffect.SUCCESS` verification.
 *
 * Never enables both engines simultaneously so audio is never double-boosted.
 */
@OptIn(UnstableApi::class)
class OtakuVolumeBooster(
    private val pcmProcessor: VolumeBoostAudioProcessor? = null
) {
    private var enhancer: LoudnessEnhancer? = null
    private var attachedSessionId: Int = C.AUDIO_SESSION_ID_UNSET
    private var lastAppliedGainMb: Int = 0
    private var lastAppliedLinearGain: Float = VolumeBoostLogic.UNITY_LINEAR_GAIN

    var isEnhancerSupported: Boolean = false
        private set

    var activeMode: VolumeBoostMode = VolumeBoostMode.NONE
        private set

    val isBoostAvailable: Boolean
        get() = (pcmProcessor?.isFormatSupported == true) || isEnhancerSupported

    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId <= 0) return
        if (audioSessionId == attachedSessionId && enhancer != null) return
        releaseEnhancer()
        attachedSessionId = audioSessionId
        try {
            val fx = LoudnessEnhancer(audioSessionId)
            fx.setTargetGain(0)
            val enableStatus = fx.setEnabled(false)
            val hasControl = runCatching { fx.hasControl() }.getOrDefault(false)
            enhancer = fx
            lastAppliedGainMb = 0
            isEnhancerSupported = enableStatus == AudioEffect.SUCCESS && hasControl
            Log.d(
                TAG,
                "attachSession=$audioSessionId pcmSupported=${pcmProcessor?.isFormatSupported} " +
                    "enhancerInit=ok hasControl=$hasControl enableStatus=$enableStatus"
            )
        } catch (t: Throwable) {
            enhancer = null
            lastAppliedGainMb = 0
            isEnhancerSupported = false
            Log.d(TAG, "attachSession=$audioSessionId enhancerInit=unsupported reason=${t.javaClass.simpleName}")
        }
    }

    /**
     * Applies boost for the given normalized percentage (0–200%) using exactly one engine.
     * Returns the effective [VolumeBoostMode] actually applied.
     */
    fun applyPercent(normalizedPercent: Float, boostEnabled: Boolean): VolumeBoostMode {
        val pcmSupported = pcmProcessor?.isFormatSupported == true
        val mode = VolumeBoostLogic.resolveActiveBoostMode(
            boostEnabled = boostEnabled,
            pcmSupported = pcmSupported,
            enhancerSupported = isEnhancerSupported
        )
        activeMode = mode

        return when (mode) {
            VolumeBoostMode.NONE,
            VolumeBoostMode.UNSUPPORTED -> {
                resetProcessors()
                mode
            }
            VolumeBoostMode.PCM_PROCESSOR -> {
                // Ensure LoudnessEnhancer is completely off to avoid double-boosting.
                disableEnhancerIfNeeded()
                val linearGain = VolumeBoostLogic.computeLinearGain(normalizedPercent, boostEnabled = true)
                if (linearGain != lastAppliedLinearGain) {
                    pcmProcessor?.setGain(linearGain)
                    lastAppliedLinearGain = linearGain
                    Log.d(TAG, "apply mode=PCM_PROCESSOR gain=${linearGain}x session=$attachedSessionId")
                }
                mode
            }
            VolumeBoostMode.LOUDNESS_ENHANCER -> {
                pcmProcessor?.resetGain()
                lastAppliedLinearGain = VolumeBoostLogic.UNITY_LINEAR_GAIN
                val gainMb = VolumeBoostLogic.computeBoostGainMb(normalizedPercent, boostEnabled = true)
                val applied = applyEnhancerGainMb(gainMb)
                if (!applied) {
                    activeMode = VolumeBoostMode.UNSUPPORTED
                    VolumeBoostMode.UNSUPPORTED
                } else {
                    mode
                }
            }
        }
    }

    private fun applyEnhancerGainMb(gainMb: Int): Boolean {
        val fx = enhancer ?: return false
        val clamped = gainMb.coerceIn(0, VolumeBoostLogic.MAX_GAIN_MB)
        if (clamped == lastAppliedGainMb) return true
        return try {
            if (!fx.hasControl()) {
                isEnhancerSupported = false
                Log.d(TAG, "enhancer lost control session=$attachedSessionId")
                return false
            }
            fx.setTargetGain(clamped)
            val enableResult = fx.setEnabled(clamped > 0)
            val ok = enableResult == AudioEffect.SUCCESS
            if (ok) {
                lastAppliedGainMb = clamped
                Log.d(TAG, "apply mode=LOUDNESS_ENHANCER gainMb=$clamped enabled=${clamped > 0} session=$attachedSessionId")
            } else {
                isEnhancerSupported = false
                Log.d(TAG, "enhancer apply failed enableResult=$enableResult session=$attachedSessionId")
            }
            ok
        } catch (t: Throwable) {
            isEnhancerSupported = false
            Log.d(TAG, "enhancer apply exception reason=${t.javaClass.simpleName} session=$attachedSessionId")
            false
        }
    }

    private fun disableEnhancerIfNeeded() {
        val fx = enhancer ?: return
        if (lastAppliedGainMb == 0 && runCatching { !fx.enabled }.getOrDefault(true)) return
        try {
            fx.setTargetGain(0)
            fx.setEnabled(false)
            lastAppliedGainMb = 0
        } catch (_: Throwable) {
            // Best-effort disable when switching to PCM processor.
        }
    }

    private fun resetProcessors() {
        pcmProcessor?.resetGain()
        lastAppliedLinearGain = VolumeBoostLogic.UNITY_LINEAR_GAIN
        disableEnhancerIfNeeded()
    }

    fun reset() {
        activeMode = VolumeBoostMode.NONE
        resetProcessors()
    }

    private fun releaseEnhancer() {
        try {
            enhancer?.setEnabled(false)
            enhancer?.release()
        } catch (_: Throwable) {
            // Safe cleanup on audio route teardown.
        } finally {
            enhancer = null
            attachedSessionId = C.AUDIO_SESSION_ID_UNSET
            lastAppliedGainMb = 0
            isEnhancerSupported = false
        }
    }

    fun release() {
        reset()
        releaseEnhancer()
    }

    companion object {
        private const val TAG = "OtakuVolumeBoost"
    }
}
