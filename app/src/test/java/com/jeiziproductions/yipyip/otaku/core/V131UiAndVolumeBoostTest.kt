package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.library.PlayerPreferences
import com.jeiziproductions.yipyip.otaku.core.player.VolumeBoostLogic
import com.jeiziproductions.yipyip.otaku.core.player.VolumeBoostMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class V131UiAndVolumeBoostTest {

    @Test
    fun `default volume boost preference is enabled for fresh installations`() {
        assertTrue(PlayerPreferences().volumeBoostEnabled)
    }

    @Test
    fun `boost disabled clamps strictly at 100 percent and zero gain`() {
        assertEquals(100f, VolumeBoostLogic.clampNormalizedPercent(150f, boostEnabled = false), 0.001f)
        assertEquals(0, VolumeBoostLogic.computeBoostGainMb(150f, boostEnabled = false))
        assertEquals(1.0f, VolumeBoostLogic.computeLinearGain(150f, boostEnabled = false), 0.001f)
        assertEquals("100%", VolumeBoostLogic.formatVolumeLabel(150f, boostEnabled = false))
        assertEquals(1.0f, VolumeBoostLogic.computeBaseWhiteFillFraction(150f, boostEnabled = false), 0.001f)
        assertEquals(0.0f, VolumeBoostLogic.computeBoostRedOverlayFraction(150f, boostEnabled = false), 0.001f)
    }

    @Test
    fun `boost enabled transitions smoothly from 100 to 200 percent`() {
        assertEquals(0, VolumeBoostLogic.computeBoostGainMb(65f, boostEnabled = true))
        assertEquals(0, VolumeBoostLogic.computeBoostGainMb(100f, boostEnabled = true))
        assertEquals(1.0f, VolumeBoostLogic.computeLinearGain(65f, boostEnabled = true), 0.001f)
        assertEquals(1.0f, VolumeBoostLogic.computeLinearGain(100f, boostEnabled = true), 0.001f)

        val gain125 = VolumeBoostLogic.computeBoostGainMb(125f, boostEnabled = true)
        val gain150 = VolumeBoostLogic.computeBoostGainMb(150f, boostEnabled = true)
        val gain200 = VolumeBoostLogic.computeBoostGainMb(200f, boostEnabled = true)
        assertTrue(gain125 in 1..gain150)
        assertTrue(gain150 < gain200)
        assertEquals(VolumeBoostLogic.MAX_GAIN_MB, gain200)

        assertEquals(1.25f, VolumeBoostLogic.computeLinearGain(125f, boostEnabled = true), 0.001f)
        assertEquals(1.50f, VolumeBoostLogic.computeLinearGain(150f, boostEnabled = true), 0.001f)
        assertEquals(2.00f, VolumeBoostLogic.computeLinearGain(200f, boostEnabled = true), 0.001f)
    }

    @Test
    fun `unified volume bar maps white base and red boost overlay continuously`() {
        assertEquals(0.0f, VolumeBoostLogic.computeBaseWhiteFillFraction(0f, boostEnabled = true), 0.001f)
        assertEquals(0.0f, VolumeBoostLogic.computeBoostRedOverlayFraction(0f, boostEnabled = true), 0.001f)

        assertEquals(0.5f, VolumeBoostLogic.computeBaseWhiteFillFraction(50f, boostEnabled = true), 0.001f)
        assertEquals(0.0f, VolumeBoostLogic.computeBoostRedOverlayFraction(50f, boostEnabled = true), 0.001f)

        assertEquals(1.0f, VolumeBoostLogic.computeBaseWhiteFillFraction(100f, boostEnabled = true), 0.001f)
        assertEquals(0.0f, VolumeBoostLogic.computeBoostRedOverlayFraction(100f, boostEnabled = true), 0.001f)

        assertEquals(1.0f, VolumeBoostLogic.computeBaseWhiteFillFraction(125f, boostEnabled = true), 0.001f)
        assertEquals(0.25f, VolumeBoostLogic.computeBoostRedOverlayFraction(125f, boostEnabled = true), 0.001f)

        assertEquals(1.0f, VolumeBoostLogic.computeBaseWhiteFillFraction(150f, boostEnabled = true), 0.001f)
        assertEquals(0.50f, VolumeBoostLogic.computeBoostRedOverlayFraction(150f, boostEnabled = true), 0.001f)

        assertEquals(1.0f, VolumeBoostLogic.computeBaseWhiteFillFraction(175f, boostEnabled = true), 0.001f)
        assertEquals(0.75f, VolumeBoostLogic.computeBoostRedOverlayFraction(175f, boostEnabled = true), 0.001f)

        assertEquals(1.0f, VolumeBoostLogic.computeBaseWhiteFillFraction(200f, boostEnabled = true), 0.001f)
        assertEquals(1.0f, VolumeBoostLogic.computeBoostRedOverlayFraction(200f, boostEnabled = true), 0.001f)
    }

    @Test
    fun `upper and lower clamping and hardware volume mapping`() {
        assertEquals(200f, VolumeBoostLogic.clampNormalizedPercent(260f, boostEnabled = true), 0.001f)
        assertEquals(0f, VolumeBoostLogic.clampNormalizedPercent(-25f, boostEnabled = true), 0.001f)
        assertEquals(15, VolumeBoostLogic.computeHardwareVolumeStep(150f, maxHardwareStep = 15))
        assertEquals(15, VolumeBoostLogic.computeHardwareVolumeStep(200f, maxHardwareStep = 15))
        assertEquals(0, VolumeBoostLogic.computeHardwareVolumeStep(0f, maxHardwareStep = 15))
    }

    @Test
    fun `volume labels display percentage only without volume or boost prefixes`() {
        assertEquals("0%", VolumeBoostLogic.formatVolumeLabel(0f, boostEnabled = true))
        assertEquals("50%", VolumeBoostLogic.formatVolumeLabel(50f, boostEnabled = true))
        assertEquals("100%", VolumeBoostLogic.formatVolumeLabel(100f, boostEnabled = true))
        assertEquals("125%", VolumeBoostLogic.formatVolumeLabel(125f, boostEnabled = true))
        assertEquals("150%", VolumeBoostLogic.formatVolumeLabel(150f, boostEnabled = true))
        assertEquals("200%", VolumeBoostLogic.formatVolumeLabel(200f, boostEnabled = true))
    }

    @Test
    fun `unsupported boost falls back cleanly to 100 percent without red overlay`() {
        assertEquals(100f, VolumeBoostLogic.effectiveMaxPercent(boostEnabled = true, boostAvailable = false), 0.001f)
        assertEquals(100f, VolumeBoostLogic.clampNormalizedPercent(180f, boostEnabled = true, boostAvailable = false), 0.001f)
        assertEquals("100%", VolumeBoostLogic.formatVolumeLabel(180f, boostEnabled = true, boostAvailable = false))
        assertEquals(0.0f, VolumeBoostLogic.computeBoostRedOverlayFraction(180f, boostEnabled = true, boostAvailable = false), 0.001f)
    }

    @Test
    fun `single active boost engine selection prevents duplicate audio effects`() {
        assertEquals(
            VolumeBoostMode.NONE,
            VolumeBoostLogic.resolveActiveBoostMode(boostEnabled = false, pcmSupported = true, enhancerSupported = true)
        )
        assertEquals(
            VolumeBoostMode.PCM_PROCESSOR,
            VolumeBoostLogic.resolveActiveBoostMode(boostEnabled = true, pcmSupported = true, enhancerSupported = true)
        )
        assertEquals(
            VolumeBoostMode.LOUDNESS_ENHANCER,
            VolumeBoostLogic.resolveActiveBoostMode(boostEnabled = true, pcmSupported = false, enhancerSupported = true)
        )
        assertEquals(
            VolumeBoostMode.UNSUPPORTED,
            VolumeBoostLogic.resolveActiveBoostMode(boostEnabled = true, pcmSupported = false, enhancerSupported = false)
        )
    }

    @Test
    fun `soft clip preserves samples under threshold and bounds peaks safely`() {
        assertEquals(0.0f, VolumeBoostLogic.applySoftClip(0.0f), 0.0001f)
        assertEquals(0.5f, VolumeBoostLogic.applySoftClip(0.5f), 0.0001f)
        assertEquals(-0.8f, VolumeBoostLogic.applySoftClip(-0.8f), 0.0001f)

        val clippedPos = VolumeBoostLogic.applySoftClip(1.8f)
        val clippedNeg = VolumeBoostLogic.applySoftClip(-1.8f)
        assertTrue(clippedPos in VolumeBoostLogic.SOFT_CLIP_THRESHOLD..1.0f)
        assertTrue(clippedNeg in -1.0f..-VolumeBoostLogic.SOFT_CLIP_THRESHOLD)
    }

    @Test
    fun `starting normalized percent never restores boost when disabled or unavailable`() {
        assertEquals(
            80f,
            VolumeBoostLogic.computeStartingNormalizedPercent(
                hardwareVolumeStep = 12,
                maxHardwareStep = 15,
                activeBoostPercent = 0f,
                boostEnabled = true,
                boostAvailable = true
            ),
            0.001f
        )
        assertEquals(
            150f,
            VolumeBoostLogic.computeStartingNormalizedPercent(
                hardwareVolumeStep = 15,
                maxHardwareStep = 15,
                activeBoostPercent = 150f,
                boostEnabled = true,
                boostAvailable = true
            ),
            0.001f
        )
        assertEquals(
            100f,
            VolumeBoostLogic.computeStartingNormalizedPercent(
                hardwareVolumeStep = 15,
                maxHardwareStep = 15,
                activeBoostPercent = 150f,
                boostEnabled = true,
                boostAvailable = false
            ),
            0.001f
        )
    }
}
