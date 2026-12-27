package com.jeiziproductions.yipyip.otaku.ui.player

import androidx.annotation.OptIn
import androidx.media3.common.text.Cue
import androidx.media3.common.util.UnstableApi
import com.jeiziproductions.yipyip.otaku.core.library.SubtitleAppearancePrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(UnstableApi::class)
class SubtitleAppearanceHelperTest {

    private val defaultPrefs = SubtitleAppearancePrefs(bottomPaddingFraction = 0.14f, fontScale = 1.0f)

    @Test
    fun `preserves explicitly positioned top middle and bottom cues untouched`() {
        val topSign = Cue.Builder()
            .setText("School Rooftop")
            .setLine(0.12f, Cue.LINE_TYPE_FRACTION)
            .setLineAnchor(Cue.ANCHOR_TYPE_START)
            .build()
        val midSign = Cue.Builder()
            .setText("Do Not Enter")
            .setLine(0.48f, Cue.LINE_TYPE_FRACTION)
            .setLineAnchor(Cue.ANCHOR_TYPE_MIDDLE)
            .build()
        val numberedCue = Cue.Builder()
            .setText("Chapter 3")
            .setLine(-2f, Cue.LINE_TYPE_NUMBER)
            .build()
        val sideSign = Cue.Builder()
            .setText("Open")
            .setPosition(0.18f)
            .setPositionAnchor(Cue.ANCHOR_TYPE_START)
            .build()

        val result = SubtitleAppearanceHelper.transformCuesForPosition(
            cues = listOf(topSign, midSign, numberedCue, sideSign),
            prefs = defaultPrefs.copy(overrideEmbeddedStyles = true)
        )

        assertEquals(4, result.size)
        assertSame(topSign, result[0])
        assertSame(midSign, result[1])
        assertSame(numberedCue, result[2])
        assertSame(sideSign, result[3])
    }

    @Test
    fun `simultaneous unpositioned cues stack upward without sharing the same line`() {
        val first = Cue.Builder().setText("First line").build()
        val second = Cue.Builder().setText("Second line").build()

        val result = SubtitleAppearanceHelper.transformCuesForPosition(
            cues = listOf(first, second),
            prefs = defaultPrefs
        )

        assertEquals(2, result.size)
        assertEquals(Cue.LINE_TYPE_FRACTION, result[0].lineType)
        assertEquals(Cue.LINE_TYPE_FRACTION, result[1].lineType)
        assertEquals(0.86f, result[1].line, 0.001f)
        assertTrue(result[0].line < result[1].line)
    }

    @Test
    fun `unpositioned dialogue nudges above colliding centered sign while preserving sign`() {
        val bottomSign = Cue.Builder()
            .setText("Translated Sign")
            .setLine(0.86f, Cue.LINE_TYPE_FRACTION)
            .setLineAnchor(Cue.ANCHOR_TYPE_END)
            .build()
        val dialogue = Cue.Builder()
            .setText("Hello there!")
            .build()

        val result = SubtitleAppearanceHelper.transformCuesForPosition(
            cues = listOf(bottomSign, dialogue),
            prefs = defaultPrefs
        )

        assertEquals(2, result.size)
        assertSame(bottomSign, result[0])
        assertTrue(result[1].line < bottomSign.line)
    }

    @Test
    fun `single unpositioned cue respects bottomPaddingFraction`() {
        val cue = Cue.Builder().setText("Single dialogue line").build()
        val prefs = defaultPrefs.copy(bottomPaddingFraction = 0.24f)

        val result = SubtitleAppearanceHelper.transformCuesForPosition(listOf(cue), prefs)

        assertEquals(1, result.size)
        assertEquals(0.76f, result[0].line, 0.001f)
        assertEquals(Cue.ANCHOR_TYPE_END, result[0].lineAnchor)
    }
}
