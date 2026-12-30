package com.jeiziproductions.yipyip.otaku.core.player

import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.roundToInt
import kotlin.math.tanh

/**
 * Active audio amplification engine selected for the current playback session.
 * At most one engine amplifies audio at a time to prevent double-boosting.
 */
enum class VolumeBoostMode {
    NONE,
    PCM_PROCESSOR,
    LOUDNESS_ENHANCER,
    UNSUPPORTED
}

/**
 * Pure, testable logic for continuous 0%–200% player volume & software gain mapping.
 *
 * - 0%–100%: maps to Android STREAM_MUSIC hardware volume steps (1.0x gain / 0 mB boost).
 * - 100%–200% (only when [boostEnabled] and amplification is supported): keeps hardware volume
 *   at max and applies bounded linear gain (`percent / 100`, up to `2.0x` with soft peak limiting)
 *   via Media3's PCM [VolumeBoostAudioProcessor], or falls back to logarithmic gain
 *   (`20 * log10(percent / 100) * 100` mB, ~+602 mB at 200%) via Android's LoudnessEnhancer.
 */
object VolumeBoostLogic {
    const val MIN_PERCENT = 0f
    const val NORMAL_MAX_PERCENT = 100f
    const val BOOST_MAX_PERCENT = 200f

    const val UNITY_LINEAR_GAIN = 1.0f
    const val MAX_LINEAR_GAIN = 2.0f
    const val SOFT_CLIP_THRESHOLD = 0.85f

    // 20 * log10(2.0) * 100 ≈ 602 mB (~2x linear amplitude; bounded to avoid severe clipping).
    const val MAX_GAIN_MB = 602

    fun effectiveMaxPercent(boostEnabled: Boolean, boostAvailable: Boolean = true): Float =
        if (boostEnabled && boostAvailable) BOOST_MAX_PERCENT else NORMAL_MAX_PERCENT

    fun clampNormalizedPercent(
        percent: Float,
        boostEnabled: Boolean,
        boostAvailable: Boolean = true
    ): Float = percent.coerceIn(MIN_PERCENT, effectiveMaxPercent(boostEnabled, boostAvailable))

    fun computeHardwareVolumeStep(normalizedPercent: Float, maxHardwareStep: Int): Int {
        val safeMax = maxHardwareStep.coerceAtLeast(1)
        val normalFraction = (normalizedPercent.coerceIn(MIN_PERCENT, NORMAL_MAX_PERCENT) / NORMAL_MAX_PERCENT)
        return (normalFraction * safeMax).roundToInt().coerceIn(0, safeMax)
    }

    /**
     * Converts normalized volume percentage into linear PCM gain multiplier.
     * Always returns 1.0f when [boostEnabled] is false or [normalizedPercent] <= 100%.
     */
    fun computeLinearGain(normalizedPercent: Float, boostEnabled: Boolean): Float {
        if (!boostEnabled) return UNITY_LINEAR_GAIN
        val clamped = normalizedPercent.coerceIn(MIN_PERCENT, BOOST_MAX_PERCENT)
        if (clamped <= NORMAL_MAX_PERCENT) return UNITY_LINEAR_GAIN
        return (clamped / NORMAL_MAX_PERCENT).coerceIn(UNITY_LINEAR_GAIN, MAX_LINEAR_GAIN)
    }

    /**
     * Smooth soft-knee limiter for boosted PCM samples.
     * Samples inside [-0.85, 0.85] pass untouched; peaks above the threshold are
     * smoothly compressed toward ±1.0 via tanh to avoid harsh digital clipping.
     */
    fun applySoftClip(sample: Float): Float {
        val absSample = abs(sample)
        if (absSample <= SOFT_CLIP_THRESHOLD) return sample
        val excess = (absSample - SOFT_CLIP_THRESHOLD) / (1.0f - SOFT_CLIP_THRESHOLD)
        val compressed = SOFT_CLIP_THRESHOLD + (1.0f - SOFT_CLIP_THRESHOLD) * tanh(excess.toDouble()).toFloat()
        return if (sample >= 0f) compressed.coerceAtMost(1.0f) else (-compressed).coerceAtLeast(-1.0f)
    }

    /**
     * Selects a single active amplification mode (never combines PCM and LoudnessEnhancer).
     */
    fun resolveActiveBoostMode(
        boostEnabled: Boolean,
        pcmSupported: Boolean,
        enhancerSupported: Boolean
    ): VolumeBoostMode = when {
        !boostEnabled -> VolumeBoostMode.NONE
        pcmSupported -> VolumeBoostMode.PCM_PROCESSOR
        enhancerSupported -> VolumeBoostMode.LOUDNESS_ENHANCER
        else -> VolumeBoostMode.UNSUPPORTED
    }

    /**
     * Converts normalized volume percentage into LoudnessEnhancer target gain (millibels).
     * Always returns 0 when [boostEnabled] is false or [normalizedPercent] <= 100%.
     */
    fun computeBoostGainMb(normalizedPercent: Float, boostEnabled: Boolean): Int {
        if (!boostEnabled) return 0
        val clamped = normalizedPercent.coerceIn(MIN_PERCENT, BOOST_MAX_PERCENT)
        if (clamped <= NORMAL_MAX_PERCENT) return 0
        val linearRatio = clamped / NORMAL_MAX_PERCENT
        val db = 20.0 * log10(linearRatio.toDouble())
        return (db * 100.0).roundToInt().coerceIn(0, MAX_GAIN_MB)
    }

    /**
     * Normalized white base fill fraction (0f..1f) for the single continuous vertical volume bar.
     * - 0%–100%: fills proportionally (0f..1f).
     * - 101%–200% (when boost is enabled and available): remains at full height (1f) underneath
     *   the upward-growing red boost overlay.
     */
    fun computeBaseWhiteFillFraction(
        normalizedPercent: Float,
        boostEnabled: Boolean,
        boostAvailable: Boolean = true
    ): Float {
        val clamped = clampNormalizedPercent(normalizedPercent, boostEnabled, boostAvailable)
        return (clamped / NORMAL_MAX_PERCENT).coerceIn(0f, 1f)
    }

    /**
     * Normalized red boost overlay fraction (0f..1f) rendered from the bottom upward inside the
     * same continuous vertical volume bar.
     * - 0%–100% (or boost disabled/unavailable): 0f (pure white bar).
     * - 125% -> 0.25f, 150% -> 0.50f, 175% -> 0.75f, 200% -> 1.0f.
     */
    fun computeBoostRedOverlayFraction(
        normalizedPercent: Float,
        boostEnabled: Boolean,
        boostAvailable: Boolean = true
    ): Float {
        if (!boostEnabled || !boostAvailable) return 0f
        val clamped = clampNormalizedPercent(normalizedPercent, boostEnabled = true, boostAvailable = true)
        if (clamped <= NORMAL_MAX_PERCENT) return 0f
        return ((clamped - NORMAL_MAX_PERCENT) / (BOOST_MAX_PERCENT - NORMAL_MAX_PERCENT)).coerceIn(0f, 1f)
    }

    fun formatVolumeLabel(
        normalizedPercent: Float,
        boostEnabled: Boolean,
        boostAvailable: Boolean = true
    ): String {
        val clamped = clampNormalizedPercent(normalizedPercent, boostEnabled, boostAvailable)
        return "${clamped.roundToInt()}%"
    }

    fun computeStartingNormalizedPercent(
        hardwareVolumeStep: Int,
        maxHardwareStep: Int,
        activeBoostPercent: Float,
        boostEnabled: Boolean,
        boostAvailable: Boolean = true
    ): Float {
        if (boostEnabled && boostAvailable && activeBoostPercent > NORMAL_MAX_PERCENT) {
            return clampNormalizedPercent(activeBoostPercent, boostEnabled = true, boostAvailable = true)
        }
        val safeMax = maxHardwareStep.coerceAtLeast(1)
        return ((hardwareVolumeStep.coerceIn(0, safeMax).toFloat() / safeMax.toFloat()) * NORMAL_MAX_PERCENT)
            .coerceIn(MIN_PERCENT, NORMAL_MAX_PERCENT)
    }
}
