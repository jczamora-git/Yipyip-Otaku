package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.cloudstream.ExtensionRestoreDecision
import com.jeiziproductions.yipyip.otaku.core.library.EpisodeCompletionLogic
import com.jeiziproductions.yipyip.otaku.core.library.EpisodeProgressEntry
import com.jeiziproductions.yipyip.otaku.core.library.PlayerPreferences
import com.jeiziproductions.yipyip.otaku.core.model.AnimeDetails
import com.jeiziproductions.yipyip.otaku.core.model.AnimeEpisode
import com.jeiziproductions.yipyip.otaku.core.model.AnimeSummary
import com.jeiziproductions.yipyip.otaku.core.model.MediaPage
import com.jeiziproductions.yipyip.otaku.core.model.SourceDescriptor
import com.jeiziproductions.yipyip.otaku.core.model.SourceKind
import com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate
import com.jeiziproductions.yipyip.otaku.core.provider.AnimeSourceProvider
import com.jeiziproductions.yipyip.otaku.core.routing.SourceRegistry
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase1FoundationTest {

    @Test
    fun `89 percent is not watched while 90 percent is marked watched`() {
        val duration = 1_000_000L
        assertFalse(
            EpisodeCompletionLogic.shouldAutoMarkWatched(
                positionMs = 890_000L,
                durationMs = duration,
                autoMarkEnabled = true,
                thresholdPercent = 90
            )
        )
        assertTrue(
            EpisodeCompletionLogic.shouldAutoMarkWatched(
                positionMs = 900_000L,
                durationMs = duration,
                autoMarkEnabled = true,
                thresholdPercent = 90
            )
        )
    }

    @Test
    fun `configurable thresholds 80 90 and 95 are respected`() {
        val duration = 1_000_000L
        assertTrue(EpisodeCompletionLogic.shouldAutoMarkWatched(800_000L, duration, true, 80))
        assertFalse(EpisodeCompletionLogic.shouldAutoMarkWatched(799_000L, duration, true, 80))
        assertTrue(EpisodeCompletionLogic.shouldAutoMarkWatched(950_000L, duration, true, 95))
        assertFalse(EpisodeCompletionLogic.shouldAutoMarkWatched(940_000L, duration, true, 95))
    }

    @Test
    fun `disabled auto completion and invalid duration never mark watched`() {
        assertFalse(EpisodeCompletionLogic.shouldAutoMarkWatched(990_000L, 1_000_000L, false, 80))
        assertFalse(EpisodeCompletionLogic.shouldAutoMarkWatched(500_000L, 0L, true, 90))
        assertFalse(EpisodeCompletionLogic.shouldAutoMarkWatched(500_000L, -100L, true, 90))
        assertFalse(EpisodeCompletionLogic.shouldAutoMarkWatched(-1L, 1_000_000L, true, 90))
    }

    @Test
    fun `rewatch does not revert watched and manual override wins`() {
        assertTrue(
            EpisodeCompletionLogic.resolveWatchedState(
                previouslyWatched = true,
                manualOverride = null,
                autoMarkedNow = false
            )
        )
        assertFalse(
            EpisodeCompletionLogic.resolveWatchedState(
                previouslyWatched = true,
                manualOverride = false,
                autoMarkedNow = true
            )
        )
        assertTrue(
            EpisodeCompletionLogic.resolveWatchedState(
                previouslyWatched = false,
                manualOverride = true,
                autoMarkedNow = false
            )
        )
    }

    @Test
    fun `duplicate sub dub and alternate sources collapse via canonical keys`() {
        val animeKeyA = EpisodeCompletionLogic.canonicalAnimeKey(12345, "cloudstream:extA:SrcA", "a1")
        val animeKeyB = EpisodeCompletionLogic.canonicalAnimeKey(12345, "cloudstream:extB:SrcB", "b9")
        assertEquals(animeKeyA, animeKeyB)

        val epSub = EpisodeCompletionLogic.canonicalEpisodeKey(animeKeyA, season = 1, episodeNumber = 3f, episodeId = "sub_3")
        val epDub = EpisodeCompletionLogic.canonicalEpisodeKey(animeKeyB, season = 1, episodeNumber = 3f, episodeId = "dub_3")
        assertEquals(epSub, epDub)

        val epSeason2 = EpisodeCompletionLogic.canonicalEpisodeKey(animeKeyA, season = 2, episodeNumber = 3f, episodeId = "s2_3")
        assertNotEquals(epSub, epSeason2)

        val specialA = EpisodeCompletionLogic.canonicalEpisodeKey(animeKeyA, season = null, episodeNumber = null, episodeId = "ova_1")
        val specialB = EpisodeCompletionLogic.canonicalEpisodeKey(animeKeyA, season = null, episodeNumber = null, episodeId = "ova_2")
        assertNotEquals(specialA, specialB)
    }

    @Test
    fun `watch time accumulation ignores paused buffering seeking and caps jumps`() {
        assertEquals(0L, EpisodeCompletionLogic.computeValidWatchTimeDelta(1000L, 2000L, isPlaying = false, isBuffering = false, isSeeking = false))
        assertEquals(0L, EpisodeCompletionLogic.computeValidWatchTimeDelta(1000L, 2000L, isPlaying = true, isBuffering = true, isSeeking = false))
        assertEquals(0L, EpisodeCompletionLogic.computeValidWatchTimeDelta(1000L, 2000L, isPlaying = true, isBuffering = false, isSeeking = true))
        assertEquals(0L, EpisodeCompletionLogic.computeValidWatchTimeDelta(0L, 2000L, isPlaying = true, isBuffering = false, isSeeking = false))
        assertEquals(450L, EpisodeCompletionLogic.computeValidWatchTimeDelta(1000L, 1450L, isPlaying = true, isBuffering = false, isSeeking = false))
        assertEquals(
            EpisodeCompletionLogic.MAX_SINGLE_TICK_MS,
            EpisodeCompletionLogic.computeValidWatchTimeDelta(1000L, 120_000L, isPlaying = true, isBuffering = false, isSeeking = false)
        )
    }

    @Test
    fun `legacy progress defaults preserve data without inventing watch time`() {
        val legacyEntry = EpisodeProgressEntry(
            episodeId = "ep1",
            animeId = "a1",
            sourceId = "cloudstream:ext:Src",
            positionMs = 950_000L,
            durationMs = 1_000_000L
        )
        assertTrue(legacyEntry.isCompleted)
        assertEquals(0L, legacyEntry.actualWatchTimeMs)
        val defaults = PlayerPreferences()
        assertTrue(defaults.autoMarkWatched)
        assertEquals(90, defaults.watchedThresholdPercent)
    }

    @Test
    fun `extension restore decisions respect approval enabled compatibility and registration`() {
        assertTrue(
            ExtensionRestoreDecision.shouldRestore(
                isDownloaded = true,
                userApproved = true,
                autoRestoreEnabled = true,
                isCompatible = true,
                alreadyRegistered = false
            )
        )
        assertFalse(
            ExtensionRestoreDecision.shouldRestore(
                isDownloaded = true,
                userApproved = false,
                autoRestoreEnabled = true,
                isCompatible = true,
                alreadyRegistered = false
            )
        )
        assertFalse(
            ExtensionRestoreDecision.shouldRestore(
                isDownloaded = true,
                userApproved = true,
                autoRestoreEnabled = false,
                isCompatible = true,
                alreadyRegistered = false
            )
        )
        assertFalse(
            ExtensionRestoreDecision.shouldRestore(
                isDownloaded = true,
                userApproved = true,
                autoRestoreEnabled = true,
                isCompatible = true,
                alreadyRegistered = true
            )
        )
        assertTrue(ExtensionRestoreDecision.hasDuplicateProvider("cloudstream:a:A", setOf("cloudstream:a:A")))
        assertFalse(ExtensionRestoreDecision.hasDuplicateProvider("cloudstream:b:B", setOf("cloudstream:a:A")))
    }

    @Test
    fun `source registry prevents duplicate provider registration`() = runTest {
        val registry = SourceRegistry()
        val descriptor = SourceDescriptor(
            id = "cloudstream:test:Demo",
            name = "Demo",
            kind = SourceKind.ANIME,
            language = "en",
            extensionPackage = "cloudstream.test",
            apiVersion = "1"
        )
        val fakeProvider = object : AnimeSourceProvider {
            override val descriptor: SourceDescriptor = descriptor
            override suspend fun searchAnime(query: String, page: Int): MediaPage<AnimeSummary> = error("unused")
            override suspend fun getAnimeDetails(anime: AnimeSummary): AnimeDetails = error("unused")
            override suspend fun getEpisodes(anime: AnimeSummary): List<AnimeEpisode> = error("unused")
            override suspend fun resolveStreams(episode: AnimeEpisode): List<StreamCandidate> = error("unused")
        }
        assertTrue(registry.registerAnime(fakeProvider))
        assertFalse(registry.registerAnime(fakeProvider))
        assertEquals(1, registry.snapshot.value.animeDescriptors.size)
    }
}
