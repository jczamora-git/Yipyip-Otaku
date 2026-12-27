package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.library.AnimeViewingStats
import com.jeiziproductions.yipyip.otaku.core.library.LibraryStatus
import com.jeiziproductions.yipyip.otaku.core.library.SavedAnimeEntry
import com.jeiziproductions.yipyip.otaku.core.library.ViewingStats
import com.jeiziproductions.yipyip.otaku.core.reminders.ReminderPreferences
import com.jeiziproductions.yipyip.otaku.core.reminders.WatchlistReminderLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase4RemindersTest {

    private val dayMs = WatchlistReminderLogic.DAY_MS
    private val now = 200L * dayMs

    private fun entry(
        id: Int,
        title: String,
        status: LibraryStatus,
        addedDaysAgo: Long
    ) = SavedAnimeEntry(
        id = "anilist:$id",
        url = "https://anilist.co/anime/$id",
        title = title,
        sourceId = "anilist",
        sourceName = "AniList",
        addedAtMs = now - (addedDaysAgo * dayMs),
        status = status,
        anilistId = id
    )

    @Test
    fun `watching inactivity threshold 14 30 and 60 days behave accurately`() {
        val show = entry(1, "Frieren", LibraryStatus.WATCHING, addedDaysAgo = 50)
        val stats = ViewingStats(
            perAnime = mapOf(
                "anilist:1" to AnimeViewingStats(
                    animeKey = "anilist:1",
                    anilistId = 1,
                    title = "Frieren",
                    uniqueEpisodesWatched = 4,
                    lastWatchedAtMs = now - (20L * dayMs),
                    watchlistStatus = LibraryStatus.WATCHING
                )
            )
        )

        val snap14 = WatchlistReminderLogic.evaluate(
            listOf(show), stats, ReminderPreferences(watchingThresholdDays = 14), emptyMap(), emptySet(), now
        )
        assertEquals(1, snap14.inactiveWatching.size)

        val snap30 = WatchlistReminderLogic.evaluate(
            listOf(show), stats, ReminderPreferences(watchingThresholdDays = 30), emptyMap(), emptySet(), now
        )
        assertTrue(snap30.inactiveWatching.isEmpty())

        val snap60 = WatchlistReminderLogic.evaluate(
            listOf(show), stats, ReminderPreferences(watchingThresholdDays = 60), emptyMap(), emptySet(), now
        )
        assertTrue(snap60.inactiveWatching.isEmpty())
    }

    @Test
    fun `plan to watch respects 30 60 and 90 day thresholds and excludes started shows`() {
        val unstarted = entry(2, "Monster", LibraryStatus.PLAN_TO_WATCH, addedDaysAgo = 65)
        val snap60 = WatchlistReminderLogic.evaluate(
            listOf(unstarted), ViewingStats(), ReminderPreferences(planToWatchThresholdDays = 60), emptyMap(), emptySet(), now
        )
        assertEquals(1, snap60.planToWatch.size)
        assertEquals(65, snap60.planToWatch.first().daysInactive)

        val snap90 = WatchlistReminderLogic.evaluate(
            listOf(unstarted), ViewingStats(), ReminderPreferences(planToWatchThresholdDays = 90), emptyMap(), emptySet(), now
        )
        assertTrue(snap90.planToWatch.isEmpty())

        val startedStats = ViewingStats(
            perAnime = mapOf(
                "anilist:2" to AnimeViewingStats(
                    animeKey = "anilist:2",
                    anilistId = 2,
                    title = "Monster",
                    uniqueEpisodesWatched = 1,
                    lastWatchedAtMs = now - (5L * dayMs)
                )
            )
        )
        val snapStarted = WatchlistReminderLogic.evaluate(
            listOf(unstarted), startedStats, ReminderPreferences(planToWatchThresholdDays = 30), emptyMap(), emptySet(), now
        )
        assertTrue(snapStarted.planToWatch.isEmpty())
    }

    @Test
    fun `completed dropped and on hold are always excluded`() {
        val items = listOf(
            entry(1, "Done", LibraryStatus.COMPLETED, 120),
            entry(2, "Dropped", LibraryStatus.DROPPED, 120),
            entry(3, "Paused", LibraryStatus.ON_HOLD, 120)
        )
        val snap = WatchlistReminderLogic.evaluate(
            items, ViewingStats(), ReminderPreferences(watchingThresholdDays = 14, planToWatchThresholdDays = 30), emptyMap(), emptySet(), now
        )
        assertTrue(snap.inactiveWatching.isEmpty())
        assertTrue(snap.planToWatch.isEmpty())
        assertTrue(snap.snoozed.isEmpty())
    }

    @Test
    fun `snooze moves reminder out of active list until expiration`() {
        val show = entry(4, "Dandadan", LibraryStatus.WATCHING, addedDaysAgo = 50)
        val snoozed = WatchlistReminderLogic.evaluate(
            savedAnime = listOf(show),
            stats = ViewingStats(),
            preferences = ReminderPreferences(watchingThresholdDays = 30),
            snoozedUntilByKey = mapOf("anilist:4" to now + (5L * dayMs)),
            suppressedKeys = emptySet(),
            nowMs = now
        )
        assertTrue(snoozed.inactiveWatching.isEmpty())
        assertEquals(1, snoozed.snoozed.size)

        val expired = WatchlistReminderLogic.evaluate(
            savedAnime = listOf(show),
            stats = ViewingStats(),
            preferences = ReminderPreferences(watchingThresholdDays = 30),
            snoozedUntilByKey = mapOf("anilist:4" to now - dayMs),
            suppressedKeys = emptySet(),
            nowMs = now
        )
        assertEquals(1, expired.inactiveWatching.size)
        assertTrue(expired.snoozed.isEmpty())
    }

    @Test
    fun `notifications default off and enforce weekly anti spam cooldown`() {
        val show = entry(5, "Vinland Saga", LibraryStatus.WATCHING, addedDaysAgo = 45)
        val snap = WatchlistReminderLogic.evaluate(
            listOf(show), ViewingStats(), ReminderPreferences(), emptyMap(), emptySet(), now
        )
        assertFalse(ReminderPreferences().notificationsEnabled)
        assertFalse(WatchlistReminderLogic.canSendNotification(ReminderPreferences(), snap, now))

        val recent = ReminderPreferences(notificationsEnabled = true, lastNotificationAtMs = now - (3L * dayMs))
        assertFalse(WatchlistReminderLogic.canSendNotification(recent, snap, now))

        val allowed = ReminderPreferences(notificationsEnabled = true, lastNotificationAtMs = now - (8L * dayMs))
        assertTrue(WatchlistReminderLogic.canSendNotification(allowed, snap, now))
    }

    @Test
    fun `recent playback resets inactivity and unreleased anime are excluded`() {
        val show = entry(6, "Recent Watch", LibraryStatus.WATCHING, addedDaysAgo = 90)
        val recentStats = ViewingStats(
            perAnime = mapOf(
                "anilist:6" to AnimeViewingStats(
                    animeKey = "anilist:6",
                    anilistId = 6,
                    title = "Recent Watch",
                    uniqueEpisodesWatched = 5,
                    lastWatchedAtMs = now - (2L * dayMs)
                )
            )
        )
        val snapReset = WatchlistReminderLogic.evaluate(
            listOf(show), recentStats, ReminderPreferences(watchingThresholdDays = 14), emptyMap(), emptySet(), now
        )
        assertTrue(snapReset.inactiveWatching.isEmpty())

        val unreleased = entry(7, "Future Season", LibraryStatus.PLAN_TO_WATCH, addedDaysAgo = 100)
        val snapUnreleased = WatchlistReminderLogic.evaluate(
            savedAnime = listOf(unreleased),
            stats = ViewingStats(),
            preferences = ReminderPreferences(planToWatchThresholdDays = 30),
            snoozedUntilByKey = emptyMap(),
            suppressedKeys = emptySet(),
            nowMs = now,
            unreleasedAnimeKeys = setOf("anilist:7")
        )
        assertTrue(snapUnreleased.planToWatch.isEmpty())
    }

    @Test
    fun `unknown total episodes remain null rather than fabricated`() {
        val show = entry(8, "Long Series", LibraryStatus.WATCHING, addedDaysAgo = 40)
        val snap = WatchlistReminderLogic.evaluate(
            listOf(show), ViewingStats(), ReminderPreferences(), emptyMap(), emptySet(), now
        )
        assertEquals(null, snap.inactiveWatching.first().knownTotalEpisodes)
    }

    @Test
    fun `notification delivery requires preference runtime permission and system enabled`() {
        assertTrue(
            WatchlistReminderLogic.canDeliverNotification(
                notificationsEnabled = true,
                hasRuntimePermission = true,
                systemNotificationsEnabled = true
            )
        )
        assertFalse(
            WatchlistReminderLogic.canDeliverNotification(
                notificationsEnabled = false,
                hasRuntimePermission = true,
                systemNotificationsEnabled = true
            )
        )
        assertFalse(
            WatchlistReminderLogic.canDeliverNotification(
                notificationsEnabled = true,
                hasRuntimePermission = false,
                systemNotificationsEnabled = true
            )
        )
        assertFalse(
            WatchlistReminderLogic.canDeliverNotification(
                notificationsEnabled = true,
                hasRuntimePermission = true,
                systemNotificationsEnabled = false
            )
        )
    }
}
