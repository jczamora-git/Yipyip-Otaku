package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.library.CustomCollectionItem
import com.jeiziproductions.yipyip.otaku.core.library.CustomCollectionLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomCollectionsTest {

    private fun item(
        anilistId: Int?,
        sourceId: String = "cloudstream:ext:Src",
        animeId: String = "a$anilistId",
        title: String = "Anime $anilistId",
        poster: String? = "https://img.example.com/$anilistId.jpg"
    ) = CustomCollectionItem(
        animeKey = CustomCollectionLogic.canonicalItemKey(anilistId, sourceId, animeId),
        animeId = animeId,
        url = "https://example.com/$animeId",
        title = title,
        thumbnailUrl = poster,
        sourceId = sourceId,
        sourceName = "Src",
        anilistId = anilistId
    )

    @Test
    fun `create and rename trim inputs and reject blank names`() {
        assertNull(CustomCollectionLogic.createCollection("   "))
        val col = CustomCollectionLogic.createCollection("  Action Favorites  ", "  Best fights  ")
        assertNotNull(col)
        assertEquals("Action Favorites", col!!.name)
        assertEquals("Best fights", col.description)

        assertNull(CustomCollectionLogic.renameCollection(col, "   ", "desc"))
        val renamed = CustomCollectionLogic.renameCollection(col, "Top Action", "Updated note")
        assertEquals("Top Action", renamed!!.name)
        assertEquals("Updated note", renamed.description)
    }

    @Test
    fun `adding duplicate anime by canonical key is prevented`() {
        val col = CustomCollectionLogic.createCollection("Isekai")!!
        val first = item(anilistId = 101, sourceId = "cloudstream:extA:A", animeId = "idA")
        val dupFromOtherSource = item(anilistId = 101, sourceId = "cloudstream:extB:B", animeId = "idB")

        val afterFirst = CustomCollectionLogic.addItem(col, first)
        val afterDup = CustomCollectionLogic.addItem(afterFirst, dupFromOtherSource)
        assertEquals(1, afterFirst.count)
        assertEquals(1, afterDup.count)
    }

    @Test
    fun `same anime can belong to multiple collections independently`() {
        val colA = CustomCollectionLogic.createCollection("Romance", id = "c1")!!
        val colB = CustomCollectionLogic.createCollection("Best 2026", id = "c2")!!
        val show = item(anilistId = 202, title = "Show 202")

        val (updatedA, addedA) = CustomCollectionLogic.toggleItem(colA, show)
        val (updatedB, addedB) = CustomCollectionLogic.toggleItem(colB, show)
        assertTrue(addedA)
        assertTrue(addedB)
        assertTrue(CustomCollectionLogic.containsItem(updatedA, show.animeKey))
        assertTrue(CustomCollectionLogic.containsItem(updatedB, show.animeKey))

        // Removing from one collection does not affect the other.
        val (removedA, nowInA) = CustomCollectionLogic.toggleItem(updatedA, show)
        assertFalse(nowInA)
        assertFalse(CustomCollectionLogic.containsItem(removedA, show.animeKey))
        assertTrue(CustomCollectionLogic.containsItem(updatedB, show.animeKey))
    }

    @Test
    fun `deleting a collection removes only that collection`() {
        val colA = CustomCollectionLogic.createCollection("Fantasy", id = "c1")!!
        val colB = CustomCollectionLogic.createCollection("Rewatch", id = "c2")!!
        val remaining = CustomCollectionLogic.deleteCollection(listOf(colA, colB), "c1")
        assertEquals(1, remaining.size)
        assertEquals("c2", remaining.first().id)
    }

    @Test
    fun `cover artwork derives up to four distinct non-blank posters`() {
        var col = CustomCollectionLogic.createCollection("Mix")!!
        assertTrue(col.coverArtworkUrls.isEmpty())

        col = CustomCollectionLogic.addItem(col, item(1, poster = "https://img/1.jpg"))
        col = CustomCollectionLogic.addItem(col, item(2, poster = "https://img/2.jpg"))
        col = CustomCollectionLogic.addItem(col, item(3, poster = "  "))
        col = CustomCollectionLogic.addItem(col, item(4, poster = "https://img/2.jpg"))
        col = CustomCollectionLogic.addItem(col, item(5, poster = "https://img/5.jpg"))
        col = CustomCollectionLogic.addItem(col, item(6, poster = "https://img/6.jpg"))
        col = CustomCollectionLogic.addItem(col, item(7, poster = "https://img/7.jpg"))

        assertEquals(4, col.coverArtworkUrls.size)
        assertEquals(4, col.coverArtworkUrls.toSet().size)
    }
}
