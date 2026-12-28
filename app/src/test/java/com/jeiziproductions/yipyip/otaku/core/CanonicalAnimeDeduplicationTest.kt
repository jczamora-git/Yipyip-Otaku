package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.library.EpisodeCompletionLogic
import com.jeiziproductions.yipyip.otaku.core.library.LibraryStatus
import com.jeiziproductions.yipyip.otaku.core.library.SavedAnimeEntry
import com.jeiziproductions.yipyip.otaku.core.library.WatchHistoryEntry
import com.jeiziproductions.yipyip.otaku.core.library.WatchlistStatusMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CanonicalAnimeDeduplicationTest {

    private fun history(
        animeId: String,
        sourceId: String,
        episodeId: String,
        episodeName: String,
        updatedAtMs: Long,
        anilistId: Int? = null,
        dubStatus: String? = "Subbed",
        thumb: String? = null
    ) = WatchHistoryEntry(
        animeId = animeId,
        animeUrl = "https://example.com/$animeId",
        animeTitle = "Even the Student Council Has Its Holes!",
        thumbnailUrl = thumb,
        sourceId = sourceId,
        sourceName = sourceId,
        episodeId = episodeId,
        episodeUrl = "https://example.com/$episodeId",
        episodeName = episodeName,
        dubStatus = dubStatus,
        positionMs = 60_000L,
        durationMs = 1_440_000L,
        updatedAtMs = updatedAtMs,
        anilistId = anilistId
    )

    private fun saved(
        id: String,
        sourceId: String,
        addedAtMs: Long,
        status: LibraryStatus? = LibraryStatus.WATCHING,
        statusMode: WatchlistStatusMode = WatchlistStatusMode.AUTO,
        favorite: Boolean = false,
        anilistId: Int? = null,
        thumb: String? = null
    ) = SavedAnimeEntry(
        id = id,
        url = "https://example.com/$id",
        title = "Sample Anime",
        thumbnailUrl = thumb,
        sourceId = sourceId,
        sourceName = sourceId,
        addedAtMs = addedAtMs,
        status = status,
        statusMode = statusMode,
        isFavorite = favorite,
        anilistId = anilistId
    )

    @Test
    fun `watch history collapses duplicate sources and sub dub by canonical AniList id`() {
        val entries = listOf(
            history("anichan-1", "anichan", "ep-1", "Episode 1", updatedAtMs = 100L, anilistId = 99999, thumb = "https://img/a.jpg"),
            history("anikoto-2", "anikoto", "ep-3", "Episode 3", updatedAtMs = 300L, anilistId = null, dubStatus = "Dubbed"),
            history("anichan-1", "anichan", "ep-2", "Episode 2", updatedAtMs = 200L, anilistId = 99999)
        )
        val mappings = mapOf("anikoto-2" to 99999)

        val result = EpisodeCompletionLogic.deduplicateWatchHistory(entries) { mappings[it] }

        assertEquals(1, result.size)
        assertEquals("ep-3", result.first().episodeId)
        assertEquals(300L, result.first().updatedAtMs)
        assertEquals(99999, result.first().anilistId)
        assertEquals("https://img/a.jpg", result.first().thumbnailUrl)
    }

    @Test
    fun `watch history never merges distinct seasons or unmapped entries`() {
        val entries = listOf(
            history("s1", "anichan", "ep-1", "Episode 1", updatedAtMs = 100L, anilistId = 1001),
            history("s2", "anichan", "ep-1", "Episode 1", updatedAtMs = 200L, anilistId = 1002),
            history("unknown-a", "anichan", "ep-1", "Episode 1", updatedAtMs = 150L, anilistId = null),
            history("unknown-b", "anikoto", "ep-1", "Episode 1", updatedAtMs = 250L, anilistId = null)
        )

        val result = EpisodeCompletionLogic.deduplicateWatchHistory(entries)

        assertEquals(4, result.size)
        assertEquals(listOf("unknown-b", "s2", "unknown-a", "s1"), result.map { it.animeId })
    }

    @Test
    fun `saved anime deduplication preserves favorite manual override and metadata`() {
        val entries = listOf(
            saved("src-a", "anichan", addedAtMs = 100L, status = LibraryStatus.ON_HOLD, statusMode = WatchlistStatusMode.MANUAL, favorite = true, anilistId = 555, thumb = "https://img/cover.jpg"),
            saved("src-b", "anikoto", addedAtMs = 200L, status = LibraryStatus.WATCHING, statusMode = WatchlistStatusMode.AUTO, favorite = false, anilistId = 555)
        )

        val result = EpisodeCompletionLogic.deduplicateSavedAnime(entries)

        assertEquals(1, result.size)
        val merged = result.first()
        assertEquals(LibraryStatus.ON_HOLD, merged.status)
        assertEquals(WatchlistStatusMode.MANUAL, merged.statusMode)
        assertTrue(merged.isFavorite)
        assertEquals(555, merged.anilistId)
        assertEquals("https://img/cover.jpg", merged.thumbnailUrl)
    }
}
