package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.library.PreferredAnimeVersion
import com.jeiziproductions.yipyip.otaku.core.matching.SourcePriorityLogic
import com.jeiziproductions.yipyip.otaku.core.model.SourceDescriptor
import com.jeiziproductions.yipyip.otaku.core.model.SourceKind
import com.jeiziproductions.yipyip.otaku.core.model.SubtitleTrack
import com.jeiziproductions.yipyip.otaku.core.player.AudioTrackCandidate
import com.jeiziproductions.yipyip.otaku.core.player.PlaybackErrorCategory
import com.jeiziproductions.yipyip.otaku.core.player.PlaybackErrorClassifier
import com.jeiziproductions.yipyip.otaku.core.player.SmartLanguageLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V130Phases1To3Test {

    private fun src(id: String, name: String) = SourceDescriptor(
        id = id,
        name = name,
        kind = SourceKind.ANIME,
        language = "en",
        extensionPackage = "cloudstream.$id",
        apiVersion = "1"
    )

    @Test
    fun `source priority respects override then global then install order`() {
        val sources = listOf(
            src("anichan", "AniChan"),
            src("raghav", "RaghavAnime"),
            src("gotaku", "GoTaku"),
            src("anikoto", "AniKotoAnime")
        )
        val ordered = SourcePriorityLogic.orderEligibleSources(
            sources = sources,
            globalPreferredSourceId = "anikoto",
            installedOrderIds = listOf("raghav", "gotaku", "anikoto", "anichan"),
            explicitPerAnimeSourceId = "gotaku"
        )
        assertEquals(listOf("gotaku", "anikoto", "raghav", "anichan"), ordered.map { it.id })
    }

    @Test
    fun `subbed prefers Japanese audio and avoids English dub`() {
        val tracks = listOf(
            AudioTrackCandidate(id = "eng", label = "English Dub", language = "en", isDefault = true),
            AudioTrackCandidate(id = "jpn", label = "Japanese", language = "ja", isDefault = false)
        )
        val result = SmartLanguageLogic.resolveBestAudioTrack(tracks, PreferredAnimeVersion.SUBBED)
        assertEquals("jpn", result.trackId)
        assertTrue(result.matchesPreference)
    }

    @Test
    fun `dubbed prefers English audio when available`() {
        val tracks = listOf(
            AudioTrackCandidate(id = "jpn", label = "Japanese", language = "ja", isDefault = true),
            AudioTrackCandidate(id = "eng", label = "English", language = "en", isDefault = false)
        )
        val result = SmartLanguageLogic.resolveBestAudioTrack(tracks, PreferredAnimeVersion.DUBBED)
        assertEquals("eng", result.trackId)
        assertTrue(result.matchesPreference)
    }

    @Test
    fun `subtitle fallback follows preferred then English then available then null`() {
        val enAndEs = listOf(
            SubtitleTrack(url = "https://example.com/en.vtt", language = "English"),
            SubtitleTrack(url = "https://example.com/es.vtt", language = "Spanish")
        )
        // Example A: Filipino preferred, unavailable -> English
        assertEquals(
            "https://example.com/en.vtt",
            SmartLanguageLogic.resolveBestSubtitleUrl(enAndEs, globalPreferredLang = "fil")
        )
        // Example B: Spanish preferred, available -> Spanish
        assertEquals(
            "https://example.com/es.vtt",
            SmartLanguageLogic.resolveBestSubtitleUrl(enAndEs, globalPreferredLang = "es")
        )
        // Example C: No tracks -> null
        assertNull(SmartLanguageLogic.resolveBestSubtitleUrl(emptyList(), globalPreferredLang = "en"))
    }

    @Test
    fun `error classifier sanitizes URLs and tokens and classifies HTTP errors`() {
        val err = PlaybackErrorClassifier.classifyMessage(
            "HTTP 403 for https://cdn.example.com/video.m3u8?token=secret123&sig=abc"
        )
        assertEquals(PlaybackErrorCategory.HTTP_SERVER, err.category)
        assertTrue(err.recommendServerOrSource)
        assertFalse(err.technicalDetail.orEmpty().contains("secret123"))
        assertFalse(err.technicalDetail.orEmpty().contains("cdn.example.com"))
    }
}
