package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.home.HomeSectionId
import com.jeiziproductions.yipyip.otaku.core.home.HomeSectionOrdering
import com.jeiziproductions.yipyip.otaku.core.library.PinnedAnimeEntry
import com.jeiziproductions.yipyip.otaku.core.library.PinnedAnimeLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinnedAnimeLogicTest {

    private fun pinEntry(
        anilistId: Int? = 21,
        animeId: String = "one_piece",
        title: String = "One Piece",
        sourceId: String = "cs:a",
        pinnedAtMs: Long = 1_000L
    ) = PinnedAnimeEntry(
        canonicalKey = PinnedAnimeLogic.canonicalKey(anilistId, sourceId, animeId),
        anilistId = anilistId,
        animeId = animeId,
        animeUrl = "https://example.com/$animeId",
        title = title,
        sourceId = sourceId,
        sourceName = "SourceA",
        pinnedAtMs = pinnedAtMs
    )

    @Test
    fun `pin toggle supports multiple pins and prevents duplicates canonically`() {
        val opA = pinEntry(anilistId = 21, animeId = "op_a", sourceId = "cs:a")
        val opB = pinEntry(anilistId = 21, animeId = "op_b", sourceId = "cs:b")
        val bc = pinEntry(anilistId = 97940, animeId = "bc", title = "Black Clover")

        var pins = PinnedAnimeLogic.pin(emptyList(), opA)
        pins = PinnedAnimeLogic.pin(pins, opB) // Same AniList ID -> deduplicated
        assertEquals(1, pins.size)
        assertTrue(PinnedAnimeLogic.isPinned(pins, "anilist:21"))

        pins = PinnedAnimeLogic.pin(pins, bc)
        assertEquals(2, pins.size)
        assertEquals("anilist:97940", pins.first().canonicalKey)

        pins = PinnedAnimeLogic.toggle(pins, opA)
        assertEquals(1, pins.size)
        assertFalse(PinnedAnimeLogic.isPinned(pins, "anilist:21"))
        assertTrue(PinnedAnimeLogic.isPinned(pins, "anilist:97940"))
    }

    @Test
    fun `pinned home section defaults above continue watching while preserving saved order`() {
        assertEquals(HomeSectionId.PINNED, HomeSectionId.DEFAULT_ORDER.first())
        assertEquals(HomeSectionId.CONTINUE_WATCHING, HomeSectionId.DEFAULT_ORDER[1])

        val legacyOrder = listOf(HomeSectionId.TRENDING.stableId, HomeSectionId.EXPLORE.stableId)
        val normalized = HomeSectionOrdering.normalize(legacyOrder)
        assertEquals(HomeSectionId.TRENDING, normalized[0])
        assertEquals(HomeSectionId.EXPLORE, normalized[1])
        assertTrue(HomeSectionId.PINNED in normalized)
    }

    @Test
    fun `effectiveDisplayOrder puts pinned first when populated and omits when empty`() {
        val customOrder = listOf(
            HomeSectionId.TRENDING,
            HomeSectionId.CONTINUE_WATCHING,
            HomeSectionId.PINNED,
            HomeSectionId.SEASONAL,
            HomeSectionId.EXPLORE
        )
        val withPins = HomeSectionOrdering.effectiveDisplayOrder(
            savedOrder = customOrder,
            hidden = setOf(HomeSectionId.SEASONAL),
            hasPinnedAnime = true
        )
        assertEquals(HomeSectionId.PINNED, withPins.first())
        assertEquals(1, withPins.count { it == HomeSectionId.PINNED })
        assertEquals(
            listOf(
                HomeSectionId.PINNED,
                HomeSectionId.TRENDING,
                HomeSectionId.CONTINUE_WATCHING,
                HomeSectionId.EXPLORE
            ),
            withPins
        )

        val withoutPins = HomeSectionOrdering.effectiveDisplayOrder(
            savedOrder = customOrder,
            hidden = setOf(HomeSectionId.SEASONAL),
            hasPinnedAnime = false
        )
        assertFalse(HomeSectionId.PINNED in withoutPins)
        assertEquals(
            listOf(
                HomeSectionId.TRENDING,
                HomeSectionId.CONTINUE_WATCHING,
                HomeSectionId.EXPLORE
            ),
            withoutPins
        )
    }

    @Test
    fun `effectiveDisplayOrder shows pinned first even if pinned was previously hidden`() {
        val order = HomeSectionOrdering.effectiveDisplayOrder(
            savedOrder = listOf(HomeSectionId.TRENDING, HomeSectionId.CONTINUE_WATCHING),
            hidden = setOf(HomeSectionId.PINNED),
            hasPinnedAnime = true
        )
        assertEquals(HomeSectionId.PINNED, order.first())
        assertEquals(HomeSectionId.TRENDING, order[1])
        assertEquals(HomeSectionId.CONTINUE_WATCHING, order[2])
    }
}
