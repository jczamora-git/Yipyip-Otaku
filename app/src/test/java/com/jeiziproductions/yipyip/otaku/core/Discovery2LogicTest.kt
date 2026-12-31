package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.anilist.AniListAiringEntry
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListMedia
import com.jeiziproductions.yipyip.otaku.core.home.Discovery2Logic
import com.jeiziproductions.yipyip.otaku.core.home.HomeSectionId
import com.jeiziproductions.yipyip.otaku.core.home.HomeSectionOrdering
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Discovery2LogicTest {

    private fun airing(mediaId: Int, ep: Int, airingAtSec: Long) = AniListAiringEntry(
        id = mediaId * 100 + ep,
        airingAtUnixSeconds = airingAtSec,
        episode = ep,
        media = AniListMedia(id = mediaId, titleRomaji = "Show $mediaId")
    )

    @Test
    fun `groupIntoColumns handles 0 to 7 items cleanly without mutating input`() {
        assertTrue(Discovery2Logic.groupIntoColumns(emptyList<Int>()).isEmpty())
        assertEquals(listOf(listOf(1)), Discovery2Logic.groupIntoColumns(listOf(1)))
        assertEquals(listOf(listOf(1, 2)), Discovery2Logic.groupIntoColumns(listOf(1, 2)))
        assertEquals(listOf(listOf(1, 2, 3)), Discovery2Logic.groupIntoColumns(listOf(1, 2, 3)))
        assertEquals(listOf(listOf(1, 2, 3), listOf(4)), Discovery2Logic.groupIntoColumns(listOf(1, 2, 3, 4)))
        assertEquals(
            listOf(listOf(1, 2, 3), listOf(4, 5, 6)),
            Discovery2Logic.groupIntoColumns(listOf(1, 2, 3, 4, 5, 6))
        )
        val seven = listOf(1, 2, 3, 4, 5, 6, 7)
        assertEquals(
            listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7)),
            Discovery2Logic.groupIntoColumns(seven)
        )
        assertEquals(7, seven.size)
    }

    @Test
    fun `filterAndSortRecentlyAired enforces 72h past window, deduplicates, and sorts newest first`() {
        val now = 1_750_000_000L
        val entries = listOf(
            airing(1, 10, now - 3600L),          // 1h ago (valid)
            airing(1, 10, now - 7200L),          // duplicate (media 1, ep 10) -> drop older
            airing(2, 5, now - 10L * 3600L),     // 10h ago (valid)
            airing(3, 1, now + 600L),            // future -> exclude
            airing(4, 8, now - 73L * 3600L),     // older than 72h -> exclude
            airing(5, 2, 0L)                     // invalid -> exclude
        )
        val result = Discovery2Logic.filterAndSortRecentlyAired(entries, now)
        assertEquals(listOf(1, 2), result.map { it.media.id })
        assertEquals(now - 3600L, result.first().airingAtUnixSeconds)
    }

    @Test
    fun `formatRelativeAiredTime formats minutes hours and yesterday`() {
        val now = 1_750_000_000L
        assertEquals("Just now", Discovery2Logic.formatRelativeAiredTime(now - 30L, now))
        assertEquals("15m ago", Discovery2Logic.formatRelativeAiredTime(now - 15 * 60L, now))
        assertEquals("2h ago", Discovery2Logic.formatRelativeAiredTime(now - 2 * 3600L, now))
        assertEquals("Yesterday", Discovery2Logic.formatRelativeAiredTime(now - 30 * 3600L, now))
    }

    @Test
    fun `softDeduplicate prefers unseen ids and falls back when all overlap`() {
        val items = listOf(1, 2, 3)
        assertEquals(listOf(2, 3), Discovery2Logic.softDeduplicate(items, setOf(1)) { it })
        assertEquals(listOf(1, 2, 3), Discovery2Logic.softDeduplicate(items, setOf(1, 2, 3)) { it })
    }

    @Test
    fun `home default order includes RECENTLY_AIRED and preserves legacy saved order`() {
        assertEquals(HomeSectionId.PINNED, HomeSectionId.DEFAULT_ORDER[0])
        assertEquals(HomeSectionId.CONTINUE_WATCHING, HomeSectionId.DEFAULT_ORDER[1])
        assertEquals(HomeSectionId.RECENTLY_AIRED, HomeSectionId.DEFAULT_ORDER[2])
        assertEquals(HomeSectionId.TRENDING, HomeSectionId.DEFAULT_ORDER[3])
        assertEquals(HomeSectionId.FOR_YOU, HomeSectionId.DEFAULT_ORDER[4])
        assertEquals(HomeSectionId.TOP_RATED, HomeSectionId.DEFAULT_ORDER[5])

        val legacy = listOf("trending", "genres")
        val normalized = HomeSectionOrdering.normalize(legacy)
        assertEquals(HomeSectionId.TRENDING, normalized[0])
        assertEquals(HomeSectionId.GENRES, normalized[1])
        assertTrue(HomeSectionId.RECENTLY_AIRED in normalized)
        assertTrue(HomeSectionId.CALENDAR in normalized)
        assertEquals(HomeSectionId.DEFAULT_ORDER.size, normalized.size)
    }

    @Test
    fun `featured carousel constants use 2 second interval and smooth transition`() {
        assertEquals(2_000L, Discovery2Logic.FEATURED_CAROUSEL_INTERVAL_MS)
        assertEquals(400, Discovery2Logic.FEATURED_CAROUSEL_TRANSITION_MS)
    }

    @Test
    fun `calendar options build unique local days and resolve stale saved keys to Today`() {
        val tz = java.util.TimeZone.getTimeZone("Asia/Manila")
        val nowMs = java.util.Calendar.getInstance(tz).apply {
            set(2026, java.util.Calendar.DECEMBER, 31, 12, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis

        val options = Discovery2Logic.buildCalendarDayOptions(nowMs, tz)
        assertEquals(8, options.size)
        assertEquals(8, options.map { it.key }.toSet().size)
        assertEquals("Today", options.first().label)
        assertEquals("Tomorrow", options[1].label)
        assertEquals("Next 7 Days", options.last().label)
        assertTrue(options.last().isMultiDay)

        assertEquals("tomorrow", Discovery2Logic.resolveValidCalendarOption("tomorrow", options).key)
        assertEquals("today", Discovery2Logic.resolveValidCalendarOption("date:2020-01-01", options).key)
    }

    @Test
    fun `calendar filtering uses local timezone day boundaries, deduplicates, and sorts chronologically`() {
        val tz = java.util.TimeZone.getTimeZone("Asia/Manila")
        val base = java.util.Calendar.getInstance(tz).apply {
            set(2026, java.util.Calendar.DECEMBER, 31, 0, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val nowMs = base.timeInMillis + (12L * 3600_000L) // Dec 31 12:00 PM Manila
        val todayMorningSec = (base.timeInMillis + 2L * 3600_000L) / 1000L
        val todayEveningSec = (base.timeInMillis + 20L * 3600_000L) / 1000L
        val tomorrowMorningSec = (base.timeInMillis + 26L * 3600_000L) / 1000L

        val entries = listOf(
            airing(1, 1, todayEveningSec),
            airing(2, 5, todayMorningSec),
            airing(2, 5, todayMorningSec + 60L), // duplicate
            airing(3, 2, tomorrowMorningSec),
            airing(4, 1, 0L) // invalid
        )
        val options = Discovery2Logic.buildCalendarDayOptions(nowMs, tz)
        val todayList = Discovery2Logic.filterAndSortCalendarEntries(entries, options[0], nowMs, tz)
        assertEquals(listOf(2, 1), todayList.map { it.media.id })

        val tomorrowList = Discovery2Logic.filterAndSortCalendarEntries(entries, options[1], nowMs, tz)
        assertEquals(listOf(3), tomorrowList.map { it.media.id })

        val next7List = Discovery2Logic.filterAndSortCalendarEntries(entries, options.last(), nowMs, tz)
        assertEquals(listOf(2, 1, 3), next7List.map { it.media.id })

        assertTrue(Discovery2Logic.formatCalendarEntryTime(todayEveningSec, includeDate = false, timeZone = tz).isNotBlank())
        assertTrue(Discovery2Logic.formatCalendarEntryTime(todayEveningSec, includeDate = true, timeZone = tz).isNotBlank())
    }

    @Test
    fun `migrateExploreToGenresAndCalendar replaces explore in-place and preserves hidden state`() {
        val oldOrder = listOf("pinned", "continue_watching", "recently_aired", "trending", "explore", "top_rated")
        val oldHidden = listOf("explore", "top_rated")

        val (order, hidden) = HomeSectionOrdering.migrateExploreToGenresAndCalendar(oldOrder, oldHidden)
        val trIdx = order.indexOf(HomeSectionId.TRENDING)
        assertEquals(HomeSectionId.GENRES, order[trIdx + 1])
        assertEquals(HomeSectionId.CALENDAR, order[trIdx + 2])
        assertEquals(HomeSectionId.TOP_RATED, order[trIdx + 3])
        assertEquals(1, order.count { it == HomeSectionId.GENRES })
        assertEquals(1, order.count { it == HomeSectionId.CALENDAR })
        assertTrue(HomeSectionId.GENRES in hidden)
        assertTrue(HomeSectionId.CALENDAR in hidden)
        assertTrue(HomeSectionId.TOP_RATED in hidden)

        // Independent reorder & hide after migration
        val reordered = HomeSectionOrdering.moveItem(order, order.indexOf(HomeSectionId.CALENDAR), 1)
        assertEquals(HomeSectionId.CALENDAR, reordered[1])
        val shownGenres = HomeSectionOrdering.showSection(hidden, HomeSectionId.GENRES)
        assertTrue(HomeSectionId.GENRES !in shownGenres)
        assertTrue(HomeSectionId.CALENDAR in shownGenres)
    }

    @Test
    fun `nextCarouselIndex wraps around and handles empty or single item`() {
        assertEquals(0, Discovery2Logic.nextCarouselIndex(0, 0))
        assertEquals(0, Discovery2Logic.nextCarouselIndex(0, 1))
        assertEquals(1, Discovery2Logic.nextCarouselIndex(0, 5))
        assertEquals(2, Discovery2Logic.nextCarouselIndex(1, 5))
        assertEquals(0, Discovery2Logic.nextCarouselIndex(4, 5))
        assertEquals(1, Discovery2Logic.nextCarouselIndex(-1, 3))
    }

    @Test
    fun `excludeAtIndex removes only active featured item`() {
        assertEquals(listOf("b", "c"), Discovery2Logic.excludeAtIndex(listOf("a", "b", "c"), 0))
        assertEquals(listOf("a", "c"), Discovery2Logic.excludeAtIndex(listOf("a", "b", "c"), 1))
        assertEquals(listOf("a"), Discovery2Logic.excludeAtIndex(listOf("a"), 0))
    }

    @Test
    fun `migrateAddRecentlyAired inserts directly after Continue Watching once without reordering`() {
        val oldSaved = listOf("pinned", "continue_watching", "trending", "for_you", "top_rated", "seasonal", "because_you_watched", "explore")
        val migrated = HomeSectionOrdering.migrateAddRecentlyAired(oldSaved)
        assertEquals(HomeSectionId.CONTINUE_WATCHING, migrated[1])
        assertEquals(HomeSectionId.RECENTLY_AIRED, migrated[2])
        assertEquals(HomeSectionId.TRENDING, migrated[3])
        assertEquals(1, migrated.count { it == HomeSectionId.RECENTLY_AIRED })

        // Already migrated custom order with Recently Aired moved manually is left untouched
        val userMoved = listOf("pinned", "continue_watching", "trending", "recently_aired", "explore")
        val afterSecondPass = HomeSectionOrdering.migrateAddRecentlyAired(userMoved.map { it })
        assertEquals(HomeSectionId.TRENDING, afterSecondPass[2])
        assertEquals(HomeSectionId.RECENTLY_AIRED, afterSecondPass[3])
    }
}
