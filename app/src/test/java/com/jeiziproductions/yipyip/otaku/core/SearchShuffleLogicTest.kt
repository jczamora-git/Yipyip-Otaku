package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.anilist.AniListMedia
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListShuffleLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SearchShuffleLogicTest {

    private fun media(id: Int, isAdult: Boolean = false) = AniListMedia(
        id = id,
        titleRomaji = "Anime $id",
        isAdult = isAdult
    )

    @Test
    fun `selects at most 12 unique non adult anime from candidate pool`() {
        val pool = (1..30).map { media(it) } + listOf(media(5), media(12), media(99, isAdult = true))
        val result = AniListShuffleLogic.selectUniqueRandomBatch(pool, random = Random(42))
        assertEquals(12, result.size)
        assertEquals(12, result.map { it.id }.toSet().size)
        assertTrue(result.none { it.isAdult })
    }

    @Test
    fun `prefers anime not shown in previous shuffle batch`() {
        val pool = (1..24).map { media(it) }
        val recent = (1..12).toSet()
        val result = AniListShuffleLogic.selectUniqueRandomBatch(pool, recentlyShownIds = recent, random = Random(7))
        assertEquals(12, result.size)
        assertTrue(result.none { it.id in recent })
    }

    @Test
    fun `allows repeats gracefully when eligible pool is smaller than limit`() {
        val pool = (1..6).map { media(it) }
        val result = AniListShuffleLogic.selectUniqueRandomBatch(
            pool = pool,
            recentlyShownIds = setOf(1, 2, 3, 4),
            limit = 12,
            random = Random(3)
        )
        assertEquals(6, result.size)
        assertEquals(6, result.map { it.id }.toSet().size)
    }

    @Test
    fun `filtered shuffle starts on page 1 and respects hasNextPage for secondary request`() {
        val primary = AniListShuffleLogic.pickPrimaryRequest(hasFilters = true, random = Random(11))
        assertEquals(1, primary.page)
        assertNull(
            AniListShuffleLogic.pickSecondaryRequest(
                primary = primary,
                hasFilters = true,
                primaryHasNextPage = false,
                random = Random(11)
            )
        )
        val secondary = AniListShuffleLogic.pickSecondaryRequest(
            primary = primary,
            hasFilters = true,
            primaryHasNextPage = true,
            random = Random(11)
        )
        assertNotNull(secondary)
        assertTrue(secondary!!.page in 2..4)
    }

    @Test
    fun `broad shuffle samples bounded pages and diverse sort modes`() {
        val primary = AniListShuffleLogic.pickPrimaryRequest(hasFilters = false, random = Random(21))
        assertTrue(primary.sort in AniListShuffleLogic.BROAD_SORT_MODES)
        assertTrue(primary.page in 1..AniListShuffleLogic.maxSamplePageForSort(primary.sort))

        val secondary = AniListShuffleLogic.pickSecondaryRequest(
            primary = primary,
            hasFilters = false,
            primaryHasNextPage = true,
            random = Random(21)
        )
        assertNotNull(secondary)
        assertTrue(secondary!!.sort != primary.sort)
    }

    @Test
    fun `recent history is bounded and deduplicated`() {
        val prev = (1..36).toList()
        val newlyShown = listOf(media(100), media(101), media(5))
        val updated = AniListShuffleLogic.updateRecentHistory(prev, newlyShown, maxSize = 36)
        assertEquals(36, updated.size)
        assertEquals(listOf(100, 101, 5), updated.take(3))
        assertEquals(updated.size, updated.toSet().size)
    }
}
