package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.share.ShareAnimeItem
import com.jeiziproductions.yipyip.otaku.core.share.ShareCardFormat
import com.jeiziproductions.yipyip.otaku.core.share.ShareCardLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareCardLogicTest {

    private fun item(key: String, title: String = "Title $key") = ShareAnimeItem(
        canonicalKey = key,
        title = title,
        genres = listOf("Action", "Fantasy", "Drama"),
        seasonYear = 2026,
        averageScore = 84
    )

    @Test
    fun `export formats match required Story and Post pixel dimensions`() {
        assertEquals(1080, ShareCardFormat.STORY.widthPx)
        assertEquals(1920, ShareCardFormat.STORY.heightPx)
        assertEquals(1080, ShareCardFormat.POST.widthPx)
        assertEquals(1350, ShareCardFormat.POST.heightPx)
    }

    @Test
    fun `recommendation text sanitizes whitespace and enforces max length`() {
        assertEquals("One of my favorites!", ShareCardLogic.sanitizeRecommendationText("  One of\nmy  favorites!  "))
        val tooLong = "a".repeat(200)
        assertEquals(ShareCardLogic.MAX_RECOMMENDATION_LENGTH, ShareCardLogic.sanitizeRecommendationText(tooLong).length)
    }

    @Test
    fun `metadata line omits missing values cleanly and labels AniList score`() {
        val full = ShareCardLogic.formatMetadataLine(item("1"))
        assertEquals("2026 · Action · Fantasy · AniList 8.4", full)

        val empty = ShareCardLogic.formatMetadataLine(ShareAnimeItem(canonicalKey = "2", title = "No Meta"))
        assertEquals("", empty)
        assertFalse(empty.contains("null"))
    }

    @Test
    fun `shelf selection prevents duplicates preserves order and enforces max 6`() {
        var selected = emptyList<ShareAnimeItem>()
        (1..8).forEach { i ->
            selected = ShareCardLogic.toggleShelfSelection(selected, item("anilist:$i"))
        }
        assertEquals(6, selected.size)
        assertEquals((1..6).map { "anilist:$it" }, selected.map { it.canonicalKey })

        // Toggling existing removes it
        selected = ShareCardLogic.toggleShelfSelection(selected, item("anilist:2"))
        assertEquals(5, selected.size)
        assertFalse(selected.any { it.canonicalKey == "anilist:2" })

        // Reorder helper moves cleanly without losing items
        val moved = ShareCardLogic.moveItem(selected, fromIndex = 0, toIndex = 2)
        assertEquals("anilist:1", moved[2].canonicalKey)
    }

    @Test
    fun `export file names are recognizable and safe`() {
        val singleName = ShareCardLogic.buildExportFileName(isShelf = false, timestampMs = 12345L)
        val shelfName = ShareCardLogic.buildExportFileName(isShelf = true, timestampMs = 67890L)
        assertEquals("Yipyip_Anime_Recommendation_12345.png", singleName)
        assertEquals("Yipyip_My_Anime_Shelf_67890.png", shelfName)
        assertTrue(singleName.endsWith(".png"))
        assertTrue(shelfName.endsWith(".png"))
    }
}
