package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.library.DataDashboardLogic
import com.jeiziproductions.yipyip.otaku.core.library.EpisodeProgressEntry
import com.jeiziproductions.yipyip.otaku.core.library.LibraryStatus
import com.jeiziproductions.yipyip.otaku.core.library.SavedAnimeEntry
import com.jeiziproductions.yipyip.otaku.core.library.WatchHistoryEntry
import com.jeiziproductions.yipyip.otaku.core.library.WatchlistStatusMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class DataDashboardLogicTest {

    private fun progress(
        epId: String,
        updatedAtMs: Long,
        actualWatchTimeMs: Long
    ) = EpisodeProgressEntry(
        episodeId = epId,
        animeId = "a1",
        sourceId = "cs:src",
        updatedAtMs = updatedAtMs,
        actualWatchTimeMs = actualWatchTimeMs
    )

    private fun saved(
        id: String,
        status: LibraryStatus?,
        isFavorite: Boolean = false,
        anilistId: Int? = null,
        mode: WatchlistStatusMode = WatchlistStatusMode.MANUAL
    ) = SavedAnimeEntry(
        id = id,
        url = "https://example.com/$id",
        title = "Title $id",
        sourceId = "cs:a",
        sourceName = "SourceA",
        addedAtMs = 1_000L,
        status = status,
        statusMode = mode,
        isFavorite = isFavorite,
        anilistId = anilistId
    )

    @Test
    fun `last 7 days activity never fabricates watch time`() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 30, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val twoDaysAgo = now - (2L * 24L * 3600L * 1000L)
        val map = mapOf(
            "e1" to progress("e1", now, 12 * 60_000L),
            "e2" to progress("e2", twoDaysAgo, 0L)
        )
        val buckets = DataDashboardLogic.computeLast7DaysActivity(map, nowMs = now)
        assertEquals(7, buckets.size)
        assertEquals(12 * 60_000L, buckets.last().watchTimeMs)
        assertTrue(buckets.last().hasActivity)
        assertEquals(0L, buckets[4].watchTimeMs)
        assertTrue(buckets[4].hasActivity)
        assertFalse(buckets.first().hasActivity)
        assertEquals(2, DataDashboardLogic.computeActiveDaysCount(map))
    }

    @Test
    fun `watchlist breakdown deduplicates canonically and keeps favorites independent`() {
        val list = listOf(
            saved("1", LibraryStatus.WATCHING, isFavorite = false, anilistId = 10, mode = WatchlistStatusMode.AUTO),
            saved("1_dup", LibraryStatus.WATCHING, isFavorite = true, anilistId = 10),
            saved("2", LibraryStatus.COMPLETED, isFavorite = true, anilistId = 20),
            saved("3", status = null, isFavorite = true, anilistId = 30)
        )
        val bd = DataDashboardLogic.computeWatchlistBreakdown(list)
        assertEquals(1, bd.counts[LibraryStatus.WATCHING])
        assertEquals(1, bd.counts[LibraryStatus.COMPLETED])
        assertEquals(0, bd.counts[LibraryStatus.DROPPED])
        assertEquals(2, bd.totalListed)
        assertEquals(3, bd.favoritesCount)
    }

    @Test
    fun `recent activity deduplicates identical anime episode entries and sorts newest first`() {
        val h1 = WatchHistoryEntry("a1", "", "Show 1", null, "cs:a", "A", "e1", "", "Ep 1", updatedAtMs = 100L)
        val h2 = WatchHistoryEntry("a1", "", "Show 1", null, "cs:a", "A", "e1", "", "Ep 1", updatedAtMs = 500L)
        val h3 = WatchHistoryEntry("a2", "", "Show 2", null, "cs:a", "A", "e2", "", "Ep 2", updatedAtMs = 300L)
        val result = DataDashboardLogic.deduplicateRecentActivity(listOf(h1, h2, h3), limit = 5)
        assertEquals(2, result.size)
        assertEquals(500L, result[0].updatedAtMs)
        assertEquals("a2", result[1].animeId)
    }

    @Test
    fun `streak requires at least five minutes of actual playback per day`() {
        val tz = java.util.TimeZone.getTimeZone("UTC")
        val now = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 30, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val today = DataDashboardLogic.formatLocalDayKey(now, tz)

        val under = DataDashboardLogic.computeWatchingStreak(
            dailyWatchTimeMs = mapOf(today to 4 * 60_000L + 59_000L),
            nowMs = now,
            timeZone = tz
        )
        assertEquals(0, under.currentStreakDays)
        assertEquals(0, under.longestStreakDays)
        assertFalse(under.isActiveToday)

        val accumulated = DataDashboardLogic.mergeDailyWatchTime(
            DataDashboardLogic.mergeDailyWatchTime(emptyMap(), today, 2 * 60_000L),
            today,
            3 * 60_000L
        )
        val qualified = DataDashboardLogic.computeWatchingStreak(accumulated, nowMs = now, timeZone = tz)
        assertEquals(1, qualified.currentStreakDays)
        assertEquals(1, qualified.longestStreakDays)
        assertTrue(qualified.isActiveToday)
    }

    @Test
    fun `streak supports yesterday grace period and resets current while keeping longest`() {
        val tz = java.util.TimeZone.getTimeZone("UTC")
        val now = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 30, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val dayMs = 24L * 3600L * 1000L
        val y1 = DataDashboardLogic.formatLocalDayKey(now - dayMs, tz)
        val y2 = DataDashboardLogic.formatLocalDayKey(now - 2 * dayMs, tz)
        val y3 = DataDashboardLogic.formatLocalDayKey(now - 3 * dayMs, tz)

        val grace = DataDashboardLogic.computeWatchingStreak(
            dailyWatchTimeMs = mapOf(y1 to 6 * 60_000L, y2 to 8 * 60_000L, y3 to 5 * 60_000L),
            nowMs = now,
            timeZone = tz
        )
        assertEquals(3, grace.currentStreakDays)
        assertEquals(3, grace.longestStreakDays)
        assertFalse(grace.isActiveToday)
        assertTrue(grace.isInYesterdayGrace)

        // Missing yesterday resets current to 0 but preserves longest streak from earlier run
        val broken = DataDashboardLogic.computeWatchingStreak(
            dailyWatchTimeMs = mapOf(y2 to 8 * 60_000L, y3 to 5 * 60_000L),
            nowMs = now,
            timeZone = tz
        )
        assertEquals(0, broken.currentStreakDays)
        assertEquals(2, broken.longestStreakDays)
        assertFalse(broken.isInYesterdayGrace)
    }

    @Test
    fun `empty daily watch map does not fabricate historical streak`() {
        val empty = DataDashboardLogic.computeWatchingStreak(emptyMap())
        assertEquals(0, empty.currentStreakDays)
        assertEquals(0, empty.longestStreakDays)
        assertEquals(7, empty.lastSevenDays.size)
        assertTrue(empty.lastSevenDays.none { it.isQualifying })
    }
}
