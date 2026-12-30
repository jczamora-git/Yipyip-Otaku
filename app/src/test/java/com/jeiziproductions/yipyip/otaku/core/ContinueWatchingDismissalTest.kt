package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.library.ContinueWatchingLogic
import com.jeiziproductions.yipyip.otaku.core.library.WatchHistoryEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContinueWatchingDismissalTest {

    private fun entry(
        animeId: String,
        title: String = "Show $animeId",
        sourceId: String = "cs:a",
        anilistId: Int? = null,
        positionMs: Long = 300_000L,
        durationMs: Long = 1_400_000L,
        updatedAtMs: Long = 1_000L
    ) = WatchHistoryEntry(
        animeId = animeId,
        animeUrl = "https://example.com/$animeId",
        animeTitle = title,
        sourceId = sourceId,
        sourceName = "SourceA",
        episodeId = "ep_$animeId",
        episodeUrl = "https://example.com/ep/$animeId",
        episodeName = "Episode 1",
        positionMs = positionMs,
        durationMs = durationMs,
        updatedAtMs = updatedAtMs,
        anilistId = anilistId
    )

    @Test
    fun `dismissing an anime hides only that anime without mutating watch history`() {
        val a = entry("a1", anilistId = 100, updatedAtMs = 1_000L)
        val b = entry("b1", anilistId = 200, updatedAtMs = 2_000L)
        val history = listOf(a, b)

        val dismissed = ContinueWatchingLogic.dismiss(emptyMap(), ContinueWatchingLogic.canonicalKey(a), dismissedAtMs = 1_500L)
        val visible = ContinueWatchingLogic.filter(history, dismissed)

        assertEquals(listOf("b1"), visible.map { it.animeId })
        assertEquals(2, history.size)
    }

    @Test
    fun `reloading old history does not restore a dismissed anime`() {
        val old = entry("a1", anilistId = 100, updatedAtMs = 1_000L)
        val dismissed = mapOf("anilist:100" to 1_500L)
        assertTrue(ContinueWatchingLogic.filter(listOf(old), dismissed).isEmpty())
    }

    @Test
    fun `new playback activity restores a dismissed anime even from another source`() {
        val dismissed = mapOf("anilist:100" to 1_500L)
        val replayedFromOtherSource = entry(
            animeId = "a1_srcB",
            sourceId = "cs:b",
            anilistId = 100,
            updatedAtMs = 2_000L
        )
        val visible = ContinueWatchingLogic.filter(listOf(replayedFromOtherSource), dismissed)
        assertEquals(listOf("a1_srcB"), visible.map { it.animeId })

        val restored = ContinueWatchingLogic.restore(dismissed, "anilist:100")
        assertTrue(restored.isEmpty())
    }

    @Test
    fun `completed episodes remain excluded and empty list stays empty`() {
        val completed = entry("c1", positionMs = 1_350_000L, durationMs = 1_400_000L, updatedAtMs = 5_000L)
        assertTrue(ContinueWatchingLogic.filter(listOf(completed), emptyMap()).isEmpty())
        assertTrue(ContinueWatchingLogic.filter(emptyList(), emptyMap()).isEmpty())
    }
}
