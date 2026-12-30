package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.anilist.AniListMediaStatus
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListSearchFilters
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListSeason
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListTag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SearchFiltersLogicTest {

    @Test
    fun `empty filters produce popular discovery variables without optional args`() {
        val filters = AniListSearchFilters()
        assertTrue(filters.isEmpty)
        assertEquals(0, filters.activeFilterCount)

        val vars = filters.toGraphQLVariables(searchQuery = "", page = 1, perPage = 20)
        assertEquals(1, vars.getInt("page"))
        assertEquals(20, vars.getInt("perPage"))
        assertFalse(vars.has("search"))
        assertFalse(vars.has("status"))
        assertFalse(vars.has("season"))
        assertFalse(vars.has("seasonYear"))
        assertFalse(vars.has("startDateGreater"))
        assertFalse(vars.has("startDateLesser"))
        assertFalse(vars.has("genreIn"))
        assertFalse(vars.has("tagIn"))
        assertEquals("POPULARITY_DESC", vars.getJSONArray("sort").getString(0))
    }

    @Test
    fun `release status maps to exact AniList enum value`() {
        val filters = AniListSearchFilters(status = AniListMediaStatus.NOT_YET_RELEASED)
        val vars = filters.toGraphQLVariables()
        assertEquals("NOT_YET_RELEASED", vars.getString("status"))
        assertEquals(1, filters.activeFilterCount)
    }

    @Test
    fun `season and year together use season and seasonYear`() {
        val filters = AniListSearchFilters(season = AniListSeason.SPRING, year = 2025)
        val vars = filters.toGraphQLVariables()
        assertEquals("SPRING", vars.getString("season"))
        assertEquals(2025, vars.getInt("seasonYear"))
        assertFalse(vars.has("startDateGreater"))
        assertFalse(vars.has("startDateLesser"))
    }

    @Test
    fun `year only uses FuzzyDateInt bounds covering the full calendar year`() {
        val filters = AniListSearchFilters(year = 2024)
        val vars = filters.toGraphQLVariables()
        assertFalse(vars.has("season"))
        assertFalse(vars.has("seasonYear"))
        assertEquals(20240000, vars.getInt("startDateGreater"))
        assertEquals(20250000, vars.getInt("startDateLesser"))
    }

    @Test
    fun `season only uses season without year`() {
        val filters = AniListSearchFilters(season = AniListSeason.WINTER)
        val vars = filters.toGraphQLVariables()
        assertEquals("WINTER", vars.getString("season"))
        assertFalse(vars.has("seasonYear"))
        assertFalse(vars.has("startDateGreater"))
    }

    @Test
    fun `multi select genres and tags serialize deterministically and count accurately`() {
        val filters = AniListSearchFilters(
            genres = setOf("Fantasy", "Action"),
            tags = setOf("Time Loop", "Isekai")
        )
        assertEquals(4, filters.activeFilterCount)
        val vars = filters.toGraphQLVariables(searchQuery = "frieren", page = 2)
        assertEquals("frieren", vars.getString("search"))
        assertEquals("SEARCH_MATCH", vars.getJSONArray("sort").getString(0))
        assertEquals(2, vars.getInt("page"))
        assertEquals(listOf("Action", "Fantasy"), listOf(vars.getJSONArray("genreIn").getString(0), vars.getJSONArray("genreIn").getString(1)))
        assertEquals(listOf("Isekai", "Time Loop"), listOf(vars.getJSONArray("tagIn").getString(0), vars.getJSONArray("tagIn").getString(1)))
    }

    @Test
    fun `year options are dynamic and include next year through 1970`() {
        val years = AniListSearchFilters.buildYearOptions(currentYear = 2026)
        assertEquals(2027, years.first())
        assertEquals(1970, years.last())
    }

    @Test
    fun `safe tag filtering excludes adult and spoiler tags by default`() {
        val tags = listOf(
            AniListTag("Isekai", "Theme-Other", isAdult = false, isGeneralSpoiler = false),
            AniListTag("Major Twist", "Plot", isAdult = false, isGeneralSpoiler = true),
            AniListTag("Explicit", "Adult", isAdult = true, isGeneralSpoiler = false)
        )
        val safe = AniListSearchFilters.filterSafeTags(tags)
        assertEquals(listOf("Isekai"), safe.map { it.name })
    }

    @Test
    fun `cache keys differ across pages and filter combinations`() {
        val f1 = AniListSearchFilters(genres = setOf("Action"))
        val f2 = AniListSearchFilters(genres = setOf("Romance"))
        assertTrue(f1.cacheKey("", 1, 20) != f2.cacheKey("", 1, 20))
        assertTrue(f1.cacheKey("", 1, 20) != f1.cacheKey("", 2, 20))
    }

    @Test
    fun `year decades group dynamically from next year down to 1970s`() {
        val decades = AniListSearchFilters.buildYearDecades(currentYear = 2026)
        assertEquals("2020s", decades.first().label)
        assertEquals((2020..2027).toList(), decades.first().years)
        assertEquals("1970s", decades.last().label)
        assertEquals((1970..1979).toList(), decades.last().years)
        assertTrue(decades.any { it.label == "1980s" })
        assertTrue(decades.any { it.label == "1990s" })
    }

    @Test
    fun `tag shuffle returns 12 unique safe tags and avoids previous batch`() {
        val tags = (1..30).map { AniListTag("Tag $it", "Theme") } +
            listOf(AniListTag("AdultTag", "Adult", isAdult = true), AniListTag("SpoilerTag", "Plot", isGeneralSpoiler = true))
        val first = AniListSearchFilters.pickShuffledTagBatch(tags, limit = 12, random = Random(5))
        assertEquals(12, first.size)
        assertEquals(12, first.map { it.name }.toSet().size)
        assertTrue(first.none { it.isAdult || it.isGeneralSpoiler })

        val second = AniListSearchFilters.pickShuffledTagBatch(
            tags = tags,
            previousBatchNames = first.map { it.name }.toSet(),
            limit = 12,
            random = Random(9)
        )
        assertEquals(12, second.size)
        assertTrue(second.none { s -> first.any { f -> f.name == s.name } })
    }
}
