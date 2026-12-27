package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.library.AutoStatusLogic
import com.jeiziproductions.yipyip.otaku.core.library.EpisodeProgressEntry
import com.jeiziproductions.yipyip.otaku.core.library.LibraryStatus
import com.jeiziproductions.yipyip.otaku.core.library.WatchlistStatusMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoStatusTest {

    @Test
    fun `opening player at zero progress does not count as meaningful progress`() {
        assertFalse(AutoStatusLogic.isMeaningfulProgress(0L, 1_400_000L))
        assertFalse(AutoStatusLogic.isMeaningfulProgress(5_000L, 1_400_000L))
        assertTrue(AutoStatusLogic.isMeaningfulProgress(10_000L, 1_400_000L))
        assertTrue(AutoStatusLogic.isMeaningfulProgress(20_000L, 600_000L))
    }

    @Test
    fun `auto status calculates plan to watch watching and completed accurately`() {
        assertEquals(
            LibraryStatus.PLAN_TO_WATCH,
            AutoStatusLogic.calculateAutoStatus(
                hasMeaningfulProgress = false,
                uniqueSeasonEpisodesWatched = 0,
                knownTotalEpisodes = 12,
                isSeasonFinishedAiring = true
            )
        )
        assertEquals(
            LibraryStatus.WATCHING,
            AutoStatusLogic.calculateAutoStatus(
                hasMeaningfulProgress = true,
                uniqueSeasonEpisodesWatched = 0,
                knownTotalEpisodes = 12,
                isSeasonFinishedAiring = true
            )
        )
        assertEquals(
            LibraryStatus.WATCHING,
            AutoStatusLogic.calculateAutoStatus(
                hasMeaningfulProgress = true,
                uniqueSeasonEpisodesWatched = 11,
                knownTotalEpisodes = 12,
                isSeasonFinishedAiring = true
            )
        )
        assertEquals(
            LibraryStatus.COMPLETED,
            AutoStatusLogic.calculateAutoStatus(
                hasMeaningfulProgress = true,
                uniqueSeasonEpisodesWatched = 12,
                knownTotalEpisodes = 12,
                isSeasonFinishedAiring = true
            )
        )
    }

    @Test
    fun `airing or unknown total episode count never auto marks completed`() {
        assertFalse(AutoStatusLogic.isSeasonFinishedAiring("RELEASING"))
        assertFalse(AutoStatusLogic.isSeasonFinishedAiring("NOT_YET_RELEASED"))
        assertFalse(AutoStatusLogic.isSeasonFinishedAiring(null))
        assertTrue(AutoStatusLogic.isSeasonFinishedAiring("FINISHED"))

        assertEquals(
            LibraryStatus.WATCHING,
            AutoStatusLogic.calculateAutoStatus(
                hasMeaningfulProgress = true,
                uniqueSeasonEpisodesWatched = 12,
                knownTotalEpisodes = 12,
                isSeasonFinishedAiring = false
            )
        )
        assertEquals(
            LibraryStatus.WATCHING,
            AutoStatusLogic.calculateAutoStatus(
                hasMeaningfulProgress = true,
                uniqueSeasonEpisodesWatched = 12,
                knownTotalEpisodes = null,
                isSeasonFinishedAiring = true
            )
        )
    }

    @Test
    fun `canonical watched count deduplicates sub dub and excludes unnumbered specials`() {
        val entries = listOf(
            EpisodeProgressEntry(
                episodeId = "sub_1",
                animeId = "a1",
                sourceId = "cloudstream:extA:A",
                season = 1,
                episodeNumber = 1f,
                anilistId = 555,
                isWatched = true
            ),
            EpisodeProgressEntry(
                episodeId = "dub_1",
                animeId = "b9",
                sourceId = "cloudstream:extB:B",
                season = 1,
                episodeNumber = 1f,
                anilistId = 555,
                isWatched = true
            ),
            EpisodeProgressEntry(
                episodeId = "ova_special",
                animeId = "a1",
                sourceId = "cloudstream:extA:A",
                season = 1,
                episodeNumber = null,
                anilistId = 555,
                isWatched = true
            )
        )
        assertEquals(
            1,
            AutoStatusLogic.countUniqueWatchedEpisodes(
                animeKey = "anilist:555",
                progressEntries = entries,
                onlyNumberedEpisodes = true
            )
        )
    }

    @Test
    fun `missing stored status mode defaults to manual for backward compatibility`() {
        assertEquals(WatchlistStatusMode.MANUAL, WatchlistStatusMode.fromNameOrDefault(null))
        assertEquals(WatchlistStatusMode.MANUAL, WatchlistStatusMode.fromNameOrDefault(""))
        assertEquals(WatchlistStatusMode.AUTO, WatchlistStatusMode.fromNameOrDefault("AUTO"))
        assertEquals(WatchlistStatusMode.MANUAL, WatchlistStatusMode.fromNameOrDefault("MANUAL"))
    }
}
