package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.home.HomeSectionId
import com.jeiziproductions.yipyip.otaku.core.home.HomeSectionOrdering
import com.jeiziproductions.yipyip.otaku.core.library.EpisodeCompletionLogic
import com.jeiziproductions.yipyip.otaku.core.library.EpisodeProgressEntry
import com.jeiziproductions.yipyip.otaku.core.settings.SettingsDestination
import com.jeiziproductions.yipyip.otaku.core.settings.SettingsSearchIndex
import com.jeiziproductions.yipyip.otaku.ui.screens.formatWatchTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase2InterfaceAndDataTest {

    @Test
    fun `home sorting moves items cleanly and preserves list immutability`() {
        val original = HomeSectionId.DEFAULT_ORDER
        val moved = HomeSectionOrdering.moveItem(original, 0, 2)
        assertEquals(HomeSectionId.PINNED, original[0])
        assertEquals(HomeSectionId.CONTINUE_WATCHING, original[1])
        assertEquals(HomeSectionId.PINNED, moved[2])
        assertEquals(HomeSectionId.CONTINUE_WATCHING, moved[0])
        assertEquals(original.size, moved.size)
        assertFalse(HomeSectionOrdering.isDefault(moved))
        assertTrue(HomeSectionOrdering.isDefault(original))
    }

    @Test
    fun `persisted home order round trips and ignores invalid or duplicate ids`() {
        val custom = listOf(
            HomeSectionId.PINNED,
            HomeSectionId.RECENTLY_AIRED,
            HomeSectionId.GENRES,
            HomeSectionId.CALENDAR,
            HomeSectionId.TOP_RATED,
            HomeSectionId.BECAUSE_YOU_WATCHED,
            HomeSectionId.TRENDING,
            HomeSectionId.FOR_YOU,
            HomeSectionId.SEASONAL,
            HomeSectionId.CONTINUE_WATCHING
        )
        val raw = HomeSectionOrdering.serialize(custom)
        assertEquals(custom, HomeSectionOrdering.deserialize(raw))

        // Legacy v1.1/v1.2 saved order (before Pinned, For You, Because You Watched, and Calendar)
        // must preserve its saved positions and safely append newly introduced sections.
        val legacyCustom = listOf(
            HomeSectionId.GENRES,
            HomeSectionId.TOP_RATED,
            HomeSectionId.TRENDING,
            HomeSectionId.SEASONAL,
            HomeSectionId.CONTINUE_WATCHING
        )
        val legacyRaw = HomeSectionOrdering.serialize(legacyCustom)
        val expectedUpgraded = legacyCustom + listOf(
            HomeSectionId.PINNED,
            HomeSectionId.RECENTLY_AIRED,
            HomeSectionId.FOR_YOU,
            HomeSectionId.BECAUSE_YOU_WATCHED,
            HomeSectionId.CALENDAR
        )
        assertEquals(expectedUpgraded, HomeSectionOrdering.deserialize(legacyRaw))

        val noisy = HomeSectionOrdering.normalize(
            listOf("top_rated", "unknown_section", "top_rated", "trending", "  ")
        )
        assertEquals(HomeSectionId.TOP_RATED, noisy[0])
        assertEquals(HomeSectionId.TRENDING, noisy[1])
        assertEquals(HomeSectionId.DEFAULT_ORDER.size, noisy.size)
        assertEquals(HomeSectionId.DEFAULT_ORDER.toSet(), noisy.toSet())
    }

    @Test
    fun `home section ids are unique and stable`() {
        val ids = HomeSectionId.entries.map { it.stableId }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ids.all { it.isNotBlank() && it == it.lowercase() })
    }

    @Test
    fun `home ordering accommodates newly introduced default sections automatically`() {
        val oldSaved = listOf(
            HomeSectionId.TRENDING.stableId,
            HomeSectionId.GENRES.stableId
        )
        val normalized = HomeSectionOrdering.normalize(oldSaved)
        assertEquals(HomeSectionId.TRENDING, normalized[0])
        assertEquals(HomeSectionId.GENRES, normalized[1])
        assertTrue(normalized.contains(HomeSectionId.CALENDAR))
        assertTrue(normalized.contains(HomeSectionId.CONTINUE_WATCHING))
        assertTrue(normalized.contains(HomeSectionId.SEASONAL))
        assertTrue(normalized.contains(HomeSectionId.TOP_RATED))
    }

    @Test
    fun `settings search matches labels descriptions keywords and nested options`() {
        val speedHits = SettingsSearchIndex.search("playback speed", developerModeEnabled = false)
        assertEquals(SettingsDestination.PLAYBACK_SPEED, speedHits.first().destination)

        val opacityHits = SettingsSearchIndex.search("opacity", developerModeEnabled = false)
        assertTrue(opacityHits.any { it.destination == SettingsDestination.SUBTITLE_APPEARANCE })

        val thresholdHits = SettingsSearchIndex.search("90%", developerModeEnabled = false)
        assertTrue(thresholdHits.any { it.destination == SettingsDestination.COMPLETION_THRESHOLD })

        val sourceHits = SettingsSearchIndex.search("streaming source", developerModeEnabled = false)
        assertTrue(sourceHits.any { it.destination == SettingsDestination.PREFERRED_STREAMING_SOURCE })

        val restoreHits = SettingsSearchIndex.search("restore approved", developerModeEnabled = false)
        assertTrue(restoreHits.none { it.destination == SettingsDestination.RESTORE_EXTENSIONS })

        val noHits = SettingsSearchIndex.search("xyzzynonexistent123", developerModeEnabled = false)
        assertTrue(noHits.isEmpty())
    }

    @Test
    fun `settings search hides developer destinations when developer mode is off`() {
        val hidden = SettingsSearchIndex.search("diagnostics", developerModeEnabled = false)
        assertFalse(hidden.any { it.destination == SettingsDestination.DEVELOPER_DIAGNOSTICS })

        val visible = SettingsSearchIndex.search("diagnostics", developerModeEnabled = true)
        assertTrue(visible.any { it.destination == SettingsDestination.DEVELOPER_DIAGNOSTICS })
    }

    @Test
    fun `all settings destinations are mapped in search index`() {
        val movedOutsideAppSettings = setOf(
            SettingsDestination.MANAGE_EXTENSIONS,
            SettingsDestination.RESTORE_EXTENSIONS,
            SettingsDestination.SOURCE_TROUBLESHOOTING,
            SettingsDestination.MANAGE_LIBRARY,
            SettingsDestination.DOWNLOAD_STORAGE_USAGE,
            SettingsDestination.CLEAR_SEARCH_HISTORY,
            SettingsDestination.CLEAR_WATCH_HISTORY,
            SettingsDestination.CLEAR_METADATA_CACHE,
            SettingsDestination.AUTO_CHECK_UPDATES,
            SettingsDestination.CHECK_UPDATES,
            SettingsDestination.INSTALLED_VERSION,
            SettingsDestination.HELP_GETTING_STARTED,
            SettingsDestination.HELP_PLAYER_GESTURES,
            SettingsDestination.HELP_EXTENSION_SETUP,
            SettingsDestination.HELP_TROUBLESHOOTING,
            SettingsDestination.SHOW_ONBOARDING,
            SettingsDestination.WHATS_NEW,
            SettingsDestination.ABOUT
        )
        val indexed = SettingsSearchIndex.ENTRIES.map { it.destination }.toSet()
        val expectedActive = SettingsDestination.entries.toSet() - movedOutsideAppSettings
        assertEquals(expectedActive, indexed)
    }

    @Test
    fun `manual watched override takes precedence over playback progress`() {
        val forcedUnwatched = EpisodeProgressEntry(
            episodeId = "ep1",
            animeId = "a1",
            sourceId = "cloudstream:ext:Src",
            positionMs = 950_000L,
            durationMs = 1_000_000L,
            isWatched = true,
            manualOverride = false
        )
        assertFalse(forcedUnwatched.isCompleted)

        val forcedWatched = EpisodeProgressEntry(
            episodeId = "ep2",
            animeId = "a1",
            sourceId = "cloudstream:ext:Src",
            positionMs = 100_000L,
            durationMs = 1_000_000L,
            isWatched = false,
            manualOverride = true
        )
        assertTrue(forcedWatched.isCompleted)
        assertTrue(EpisodeCompletionLogic.resolveWatchedState(false, true, false))
        assertFalse(EpisodeCompletionLogic.resolveWatchedState(true, false, true))
    }

    @Test
    fun `watch time formatter handles zero subminute minutes and hours`() {
        assertEquals("0m", formatWatchTime(0L))
        assertEquals("<1m", formatWatchTime(30_000L))
        assertEquals("15m", formatWatchTime(15 * 60_000L))
        assertEquals("2h", formatWatchTime(120 * 60_000L))
        assertEquals("1h 25m", formatWatchTime(85 * 60_000L))
    }

    @Test
    fun `home hidden sections persist round trip and ignore invalid or duplicate ids`() {
        assertEquals(emptySet<HomeSectionId>(), HomeSectionOrdering.deserializeHidden(null))
        assertEquals(emptySet<HomeSectionId>(), HomeSectionOrdering.deserializeHidden(""))

        val hidden = setOf(HomeSectionId.GENRES, HomeSectionId.FOR_YOU)
        val raw = HomeSectionOrdering.serializeHidden(hidden)
        assertEquals(hidden, HomeSectionOrdering.deserializeHidden(raw))

        val noisy = HomeSectionOrdering.normalizeHidden(
            listOf("genres", "invalid_id", "genres", "  ", "seasonal")
        )
        assertEquals(setOf(HomeSectionId.GENRES, HomeSectionId.SEASONAL), noisy)
    }

    @Test
    fun `hiding and restoring sections preserves at least one visible section`() {
        var hidden = emptySet<HomeSectionId>()
        hidden = HomeSectionOrdering.hideSection(hidden, HomeSectionId.GENRES)
        assertTrue(HomeSectionId.GENRES in hidden)
        assertFalse(HomeSectionOrdering.isDefaultLayout(HomeSectionId.DEFAULT_ORDER, hidden))

        // Attempting to hide every section leaves one visible.
        for (section in HomeSectionId.DEFAULT_ORDER) {
            hidden = HomeSectionOrdering.hideSection(hidden, section)
        }
        assertEquals(HomeSectionId.DEFAULT_ORDER.size - 1, hidden.size)

        // Restoring brings sections back and returns to default layout when empty.
        for (section in HomeSectionId.DEFAULT_ORDER) {
            hidden = HomeSectionOrdering.showSection(hidden, section)
        }
        assertTrue(hidden.isEmpty())
        assertTrue(HomeSectionOrdering.isDefaultLayout(HomeSectionId.DEFAULT_ORDER, hidden))
    }

    @Test
    fun `normalizeHidden prevents corrupted all-hidden persisted state`() {
        val allIds = HomeSectionId.DEFAULT_ORDER.map { it.stableId }
        val normalized = HomeSectionOrdering.normalizeHidden(allIds)
        assertEquals(HomeSectionId.DEFAULT_ORDER.size - 1, normalized.size)
        assertTrue(normalized.size < HomeSectionId.DEFAULT_ORDER.size)
    }
}
