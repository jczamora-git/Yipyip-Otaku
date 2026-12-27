package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.library.EpisodeCompletionLogic
import com.jeiziproductions.yipyip.otaku.core.library.EpisodeProgressEntry
import com.jeiziproductions.yipyip.otaku.core.library.PreferredAnimeVersion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CentralizedTrackingAndVersionTest {

    @Test
    fun `canonical progress resolves freshest entry across providers and sub dub`() {
        val progressMap = mapOf(
            "srcA_sub_5" to EpisodeProgressEntry(
                episodeId = "srcA_sub_5",
                animeId = "a1",
                sourceId = "cloudstream:extA:A",
                season = 1,
                dubStatus = "Sub",
                episodeNumber = 5f,
                anilistId = 900,
                positionMs = 300_000L,
                durationMs = 1_400_000L,
                updatedAtMs = 100L
            ),
            "srcB_dub_5" to EpisodeProgressEntry(
                episodeId = "srcB_dub_5",
                animeId = "b2",
                sourceId = "cloudstream:extB:B",
                season = 1,
                dubStatus = "Dub",
                episodeNumber = 5f,
                anilistId = 900,
                positionMs = 750_000L,
                durationMs = 1_400_000L,
                updatedAtMs = 200L
            )
        )

        val resolved = EpisodeCompletionLogic.resolveCanonicalProgress(
            episodeId = "srcC_sub_5",
            animeKey = "anilist:900",
            season = 1,
            episodeNumber = 5f,
            progressMap = progressMap
        )
        assertEquals("srcB_dub_5", resolved?.episodeId)
        assertEquals(750_000L, resolved?.positionMs)
    }

    @Test
    fun `distinct seasons and unnumbered specials never merge across providers`() {
        val progressMap = mapOf(
            "s1_ep1" to EpisodeProgressEntry(
                episodeId = "s1_ep1",
                animeId = "a1",
                sourceId = "cloudstream:extA:A",
                season = 1,
                episodeNumber = 1f,
                anilistId = 900,
                isWatched = true,
                updatedAtMs = 100L
            ),
            "ova_a" to EpisodeProgressEntry(
                episodeId = "ova_a",
                animeId = "a1",
                sourceId = "cloudstream:extA:A",
                season = 1,
                episodeNumber = null,
                anilistId = 900,
                isWatched = true,
                updatedAtMs = 100L
            )
        )

        assertNull(
            EpisodeCompletionLogic.resolveCanonicalProgress(
                episodeId = "s2_ep1",
                animeKey = "anilist:900",
                season = 2,
                episodeNumber = 1f,
                progressMap = progressMap
            )
        )
        assertNull(
            EpisodeCompletionLogic.resolveCanonicalProgress(
                episodeId = "ova_b",
                animeKey = "anilist:900",
                season = 1,
                episodeNumber = null,
                progressMap = progressMap
            )
        )
    }

    @Test
    fun `safe resume position clamps and maps proportionally when durations differ`() {
        val completed = EpisodeProgressEntry(
            episodeId = "ep1",
            animeId = "a1",
            sourceId = "src",
            positionMs = 1_300_000L,
            durationMs = 1_400_000L,
            isWatched = true
        )
        assertEquals(0L, EpisodeCompletionLogic.resolveSafeResumePositionMs(completed, 1_400_000L))

        val half = EpisodeProgressEntry(
            episodeId = "ep2",
            animeId = "a1",
            sourceId = "src",
            positionMs = 500_000L,
            durationMs = 1_000_000L
        )
        assertEquals(600_000L, EpisodeCompletionLogic.resolveSafeResumePositionMs(half, 1_200_000L))
        assertEquals(500_000L, EpisodeCompletionLogic.resolveSafeResumePositionMs(half, null))
    }

    @Test
    fun `preferred anime version defaults to subbed and falls back gracefully`() {
        assertEquals(PreferredAnimeVersion.SUBBED, PreferredAnimeVersion.fromNameOrDefault(null))
        assertEquals(PreferredAnimeVersion.SUBBED, PreferredAnimeVersion.fromNameOrDefault(""))
        assertEquals(PreferredAnimeVersion.DUBBED, PreferredAnimeVersion.fromNameOrDefault("DUBBED"))

        assertEquals(
            "Sub",
            EpisodeCompletionLogic.resolvePreferredDubOption(listOf("Dub", "Sub"), PreferredAnimeVersion.SUBBED)
        )
        assertEquals(
            "Dub",
            EpisodeCompletionLogic.resolvePreferredDubOption(listOf("Sub", "Dub"), PreferredAnimeVersion.DUBBED)
        )
        assertEquals(
            "Dub",
            EpisodeCompletionLogic.resolvePreferredDubOption(listOf("Dub"), PreferredAnimeVersion.SUBBED)
        )
        assertNull(
            EpisodeCompletionLogic.resolvePreferredDubOption(emptyList(), PreferredAnimeVersion.SUBBED)
        )
        assertTrue(PreferredAnimeVersion.entries.size == 2)
    }
}
