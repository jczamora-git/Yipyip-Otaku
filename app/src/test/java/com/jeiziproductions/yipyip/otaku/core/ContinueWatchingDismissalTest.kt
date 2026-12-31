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

    @Test
    fun `resuming an older anime moves it to the front by updatedAtMs descending`() {
        val blackClover = entry("bc", title = "Black Clover", updatedAtMs = 3_000L)
        val overgeared = entry("og", title = "Overgeared", updatedAtMs = 2_000L)
        val deathMarchResumed = entry("dm", title = "Death March", updatedAtMs = 4_000L)
        val input = listOf(blackClover, overgeared, deathMarchResumed)

        val ordered = ContinueWatchingLogic.filter(input, emptyMap())

        assertEquals(listOf("dm", "bc", "og"), ordered.map { it.animeId })
        // Input list must remain unmodified
        assertEquals(listOf("bc", "og", "dm"), input.map { it.animeId })
    }

    @Test
    fun `equal timestamps use deterministic order and legacy zero timestamps stay last`() {
        val legacy = entry("legacy", updatedAtMs = 0L)
        val tieB = entry("b", anilistId = 200, updatedAtMs = 5_000L)
        val tieA = entry("a", anilistId = 100, updatedAtMs = 5_000L)

        val ordered = ContinueWatchingLogic.filter(listOf(legacy, tieB, tieA), emptyMap())

        assertEquals(listOf("a", "b", "legacy"), ordered.map { it.animeId })
    }

    @Test
    fun `removeHistoryEntry removes only target canonical anime and undo restores exact order`() {
        val a = entry("a1", anilistId = 100, updatedAtMs = 3_000L)
        val b = entry("b1", anilistId = 200, updatedAtMs = 2_000L)
        val c = entry("c1", anilistId = 300, updatedAtMs = 1_000L)
        val original = listOf(a, b, c)

        // Removing via alternate source with same AniList ID removes canonical entry
        val targetFromOtherSource = entry("b_alt", sourceId = "cs:b", anilistId = 200, updatedAtMs = 2_000L)
        val afterRemove = ContinueWatchingLogic.removeHistoryEntry(original, targetFromOtherSource)
        assertEquals(listOf("a1", "c1"), afterRemove.map { it.animeId })
        assertEquals(3, original.size) // Input list immutable

        // Undo restores original entry in its exact descending timestamp slot with no duplicates
        val restored = ContinueWatchingLogic.restoreHistoryEntry(afterRemove, b)
        assertEquals(listOf("a1", "b1", "c1"), restored.map { it.animeId })

        val restoredAgain = ContinueWatchingLogic.restoreHistoryEntry(restored, b)
        assertEquals(3, restoredAgain.size)

        // Empty list remains empty
        assertTrue(ContinueWatchingLogic.removeHistoryEntry(emptyList(), a).isEmpty())
    }

    @Test
    fun `resolveLastWatchedAtMs only updates on qualified genuine playback`() {
        assertEquals(1_000L, ContinueWatchingLogic.resolveLastWatchedAtMs(1_000L, sessionQualified = false, nowMs = 9_999L))
        assertEquals(9_999L, ContinueWatchingLogic.resolveLastWatchedAtMs(1_000L, sessionQualified = true, nowMs = 9_999L))
        assertEquals(0L, ContinueWatchingLogic.resolveLastWatchedAtMs(0L, sessionQualified = false, nowMs = 5_000L))
        assertEquals(5_000L, ContinueWatchingLogic.LAST_WATCHED_ACTIVITY_THRESHOLD_MS)
    }

    @Test
    fun `continue watching sorts by lastWatchedAtMs descending even when another entry has newer updatedAtMs`() {
        val a = entry("a", updatedAtMs = 10_000L).copy(lastWatchedAtMs = 1_000L)
        val b = entry("b", updatedAtMs = 2_000L).copy(lastWatchedAtMs = 2_000L)
        val c = entry("c", updatedAtMs = 3_000L).copy(lastWatchedAtMs = 5_000L)
        val input = listOf(a, b, c)

        val ordered = ContinueWatchingLogic.filter(input, emptyMap())

        assertEquals(listOf("c", "b", "a"), ordered.map { it.animeId })
        assertEquals(listOf("a", "b", "c"), input.map { it.animeId })
    }

    @Test
    fun `dismissal ignores updatedAtMs bump without qualified lastWatchedAtMs`() {
        val dismissed = mapOf("anilist:100" to 5_000L)
        val nonQualifiedOpen = entry("a1", anilistId = 100, updatedAtMs = 9_000L).copy(lastWatchedAtMs = 1_000L)
        assertTrue(ContinueWatchingLogic.filter(listOf(nonQualifiedOpen), dismissed).isEmpty())

        val qualifiedRewatch = entry("a1", anilistId = 100, updatedAtMs = 9_000L).copy(lastWatchedAtMs = 9_000L)
        assertEquals(listOf("a1"), ContinueWatchingLogic.filter(listOf(qualifiedRewatch), dismissed).map { it.animeId })
    }

    @Test
    fun `deduplicateWatchHistory preserves highest lastWatchedAtMs across providers`() {
        val srcA = entry("a_src1", sourceId = "cs:a", anilistId = 55, updatedAtMs = 8_000L).copy(lastWatchedAtMs = 2_000L)
        val srcB = entry("a_src2", sourceId = "cs:b", anilistId = 55, updatedAtMs = 4_000L).copy(lastWatchedAtMs = 4_000L)

        val deduped = com.jeiziproductions.yipyip.otaku.core.library.EpisodeCompletionLogic
            .deduplicateWatchHistory(listOf(srcA, srcB))

        assertEquals(1, deduped.size)
        assertEquals("a_src2", deduped.first().animeId)
        assertEquals(4_000L, deduped.first().lastWatchedAtMs)
    }
}
