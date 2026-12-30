package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.settings.SettingsDestination
import com.jeiziproductions.yipyip.otaku.core.settings.SettingsSearchIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsNavigationAndSearchTest {

    @Test
    fun `settings search index has no duplicate ids or destinations`() {
        val ids = SettingsSearchIndex.ENTRIES.map { it.id }
        val dests = SettingsSearchIndex.ENTRIES.map { it.destination }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(dests.size, dests.toSet().size)
    }

    @Test
    fun `every entry belongs to a dedicated settings category`() {
        val allowedCategories = setOf(
            "Playback & Audio",
            "Subtitles",
            "Streaming Sources",
            "Downloads",
            "Recommendations",
            "Notifications & Reminders",
            "Developer Options"
        )
        SettingsSearchIndex.ENTRIES.forEach { entry ->
            assertTrue("Unexpected section: ${entry.section}", entry.section in allowedCategories)
            assertNotNull(SettingsSearchIndex.categorySectionFor(entry.destination))
        }
    }

    @Test
    fun `moved management actions are not duplicated in settings search`() {
        val dests = SettingsSearchIndex.ENTRIES.map { it.destination }.toSet()
        assertFalse(SettingsDestination.MANAGE_EXTENSIONS in dests)
        assertFalse(SettingsDestination.RESTORE_EXTENSIONS in dests)
        assertFalse(SettingsDestination.DOWNLOAD_STORAGE_USAGE in dests)
        assertFalse(SettingsDestination.CLEAR_SEARCH_HISTORY in dests)
        assertFalse(SettingsDestination.CLEAR_WATCH_HISTORY in dests)
        assertFalse(SettingsDestination.CLEAR_METADATA_CACHE in dests)
        assertFalse(SettingsDestination.AUTO_CHECK_UPDATES in dests)
        assertFalse(SettingsDestination.CHECK_UPDATES in dests)
        assertFalse(SettingsDestination.ABOUT in dests)
    }

    @Test
    fun `search resolves volume boost and subtitles to correct categories`() {
        val boost = SettingsSearchIndex.search("volume boost", developerModeEnabled = false)
        assertEquals(SettingsDestination.VOLUME_BOOST, boost.first().destination)
        assertEquals("Playback & Audio", boost.first().section)

        val subs = SettingsSearchIndex.search("subtitle font", developerModeEnabled = false)
        assertEquals(SettingsDestination.SUBTITLE_APPEARANCE, subs.first().destination)
        assertEquals("Subtitles", subs.first().section)
    }

    @Test
    fun `developer entries are hidden unless developer mode is enabled`() {
        val hidden = SettingsSearchIndex.search("diagnostics", developerModeEnabled = false)
        assertTrue(hidden.isEmpty())

        val visible = SettingsSearchIndex.search("diagnostics", developerModeEnabled = true)
        assertTrue(visible.any { it.destination == SettingsDestination.DEVELOPER_DIAGNOSTICS })
    }

    @Test
    fun `playback audio entries and preferred source remain searchable`() {
        val playbackDestinations = SettingsSearchIndex.ENTRIES
            .filter { it.section == "Playback & Audio" }
            .map { it.destination }
            .toSet()

        assertEquals(
            setOf(
                SettingsDestination.PLAYBACK_SPEED,
                SettingsDestination.AUTOPLAY,
                SettingsDestination.AUTO_MARK_WATCHED,
                SettingsDestination.COMPLETION_THRESHOLD,
                SettingsDestination.PREFERRED_ANIME_VERSION,
                SettingsDestination.VOLUME_BOOST
            ),
            playbackDestinations
        )

        val versionResults = SettingsSearchIndex.search("subbed", developerModeEnabled = false)
        assertTrue(versionResults.any { it.destination == SettingsDestination.PREFERRED_ANIME_VERSION })

        val sourceResults = SettingsSearchIndex.search("provider", developerModeEnabled = false)
        assertTrue(sourceResults.any { it.destination == SettingsDestination.PREFERRED_STREAMING_SOURCE })

        val streamingSourceResults = SettingsSearchIndex.search("streaming source", developerModeEnabled = false)
        assertEquals(SettingsDestination.PREFERRED_STREAMING_SOURCE, streamingSourceResults.first().destination)
    }

    @Test
    fun `streaming source entry is unique and targets preferred source directly`() {
        val matches = SettingsSearchIndex.ENTRIES.filter { it.section == "Streaming Sources" }
        assertEquals(1, matches.size)
        assertEquals(SettingsDestination.PREFERRED_STREAMING_SOURCE, matches.single().destination)
    }

    @Test
    fun `reminder preferences expose supported inline options and defaults`() {
        assertEquals(listOf(14, 30, 60), com.jeiziproductions.yipyip.otaku.core.reminders.ReminderPreferences.WATCHING_THRESHOLD_OPTIONS)
        assertEquals(listOf(30, 60, 90), com.jeiziproductions.yipyip.otaku.core.reminders.ReminderPreferences.PLAN_TO_WATCH_THRESHOLD_OPTIONS)
        assertEquals(listOf(7, 14), com.jeiziproductions.yipyip.otaku.core.reminders.ReminderPreferences.FREQUENCY_OPTIONS)

        val defaults = com.jeiziproductions.yipyip.otaku.core.reminders.ReminderPreferences()
        assertFalse(defaults.notificationsEnabled)
        assertEquals(30, defaults.watchingThresholdDays)
        assertEquals(60, defaults.planToWatchThresholdDays)
        assertEquals(7, defaults.frequencyDays)
    }

    @Test
    fun `search resolves all recommendation and reminder controls`() {
        val expectedDestinations = mapOf(
            "personalized recommendations" to SettingsDestination.PERSONALIZED_RECOMMENDATIONS,
            "surprise recommendations" to SettingsDestination.SURPRISE_RECOMMENDATIONS,
            "manage recommendation" to SettingsDestination.MANAGE_RECOMMENDATIONS,
            "watchlist notifications" to SettingsDestination.WATCHLIST_NOTIFICATIONS,
            "watching inactivity" to SettingsDestination.WATCHING_REMINDER_THRESHOLD,
            "plan to watch threshold" to SettingsDestination.PLAN_TO_WATCH_REMINDER_THRESHOLD,
            "reminder frequency" to SettingsDestination.REMINDER_FREQUENCY
        )
        expectedDestinations.forEach { (query, expected) ->
            val results = SettingsSearchIndex.search(query, developerModeEnabled = false)
            assertEquals("Query '$query' should resolve to $expected", expected, results.first().destination)
        }
    }
}
