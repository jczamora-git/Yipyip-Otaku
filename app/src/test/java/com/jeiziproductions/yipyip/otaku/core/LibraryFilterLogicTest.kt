package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.library.CustomCollection
import com.jeiziproductions.yipyip.otaku.core.library.CustomCollectionItem
import com.jeiziproductions.yipyip.otaku.core.library.LibraryFilterLogic
import com.jeiziproductions.yipyip.otaku.core.library.LibraryStatus
import com.jeiziproductions.yipyip.otaku.core.library.SavedAnimeEntry
import com.jeiziproductions.yipyip.otaku.core.library.WatchlistFilter
import com.jeiziproductions.yipyip.otaku.core.library.WatchlistStatusMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryFilterLogicTest {

    private fun entry(
        id: String,
        title: String,
        status: LibraryStatus?,
        isFavorite: Boolean = false,
        anilistId: Int? = null,
        sourceId: String = "cs:a",
        sourceName: String = "SourceA",
        mode: WatchlistStatusMode = WatchlistStatusMode.MANUAL
    ) = SavedAnimeEntry(
        id = id,
        url = "https://example.com/$id",
        title = title,
        sourceId = sourceId,
        sourceName = sourceName,
        addedAtMs = 1_000L,
        status = status,
        statusMode = mode,
        isFavorite = isFavorite,
        anilistId = anilistId
    )

    @Test
    fun `default watchlist filter is watching`() {
        assertEquals(WatchlistFilter.WATCHING, WatchlistFilter.DEFAULT)
    }

    @Test
    fun `all watchlist filter excludes genuinely unlisted favorite only anime`() {
        val list = listOf(
            entry("1", "Watching Show", LibraryStatus.WATCHING),
            entry("2", "Planned Show", LibraryStatus.PLAN_TO_WATCH),
            entry("3", "Favorite Only", status = null, isFavorite = true)
        )
        val all = LibraryFilterLogic.filterWatchlist(list, WatchlistFilter.ALL)
        assertEquals(listOf("1", "2"), all.map { it.id })

        val favs = LibraryFilterLogic.filterFavorites(list)
        assertEquals(listOf("3"), favs.map { it.id })
    }

    @Test
    fun `auto mode uses effective status for filtering without mutating entries`() {
        val autoWatching = entry("1", "Auto Show", LibraryStatus.WATCHING, mode = WatchlistStatusMode.AUTO)
        val autoCompleted = entry("2", "Auto Done", LibraryStatus.COMPLETED, mode = WatchlistStatusMode.AUTO)
        assertEquals(listOf("1"), LibraryFilterLogic.filterWatchlist(listOf(autoWatching, autoCompleted), WatchlistFilter.WATCHING).map { it.id })
        assertEquals(listOf("2"), LibraryFilterLogic.filterWatchlist(listOf(autoWatching, autoCompleted), WatchlistFilter.COMPLETED).map { it.id })
        assertEquals(WatchlistStatusMode.AUTO, autoWatching.statusMode)
    }

    @Test
    fun `canonical anilist entries deduplicate in watchlist and favorites`() {
        val a = entry("srcA:1", "Shared Anime", LibraryStatus.WATCHING, isFavorite = true, anilistId = 555, sourceId = "srcA")
        val b = entry("srcB:9", "Shared Anime", LibraryStatus.WATCHING, isFavorite = true, anilistId = 555, sourceId = "srcB")
        assertEquals(1, LibraryFilterLogic.filterWatchlist(listOf(a, b), WatchlistFilter.WATCHING).size)
        assertEquals(1, LibraryFilterLogic.filterFavorites(listOf(a, b)).size)
    }

    @Test
    fun `search covers title source and collection membership`() {
        val item = entry("1", "Frieren", LibraryStatus.WATCHING, anilistId = 100)
        val col = CustomCollection(
            id = "c1",
            name = "Cozy Fantasy",
            description = "Relaxing shows",
            items = listOf(
                CustomCollectionItem(
                    animeKey = "anilist:100",
                    anilistId = 100,
                    sourceId = "cs:a",
                    sourceName = "SourceA",
                    animeId = "1",
                    url = "https://example.com/1",
                    title = "Frieren",
                    addedAtMs = 1_000L
                )
            ),
            createdAtMs = 1_000L,
            updatedAtMs = 1_000L
        )
        val index = LibraryFilterLogic.buildCollectionMembershipIndex(listOf(col))
        assertEquals(1, LibraryFilterLogic.filterWatchlist(listOf(item), WatchlistFilter.WATCHING, query = "cozy", collectionIndex = index).size)
        assertEquals(1, LibraryFilterLogic.filterCollections(listOf(col), query = "frieren").size)
        assertTrue(LibraryFilterLogic.filterWatchlist(listOf(item), WatchlistFilter.WATCHING, query = "nomatch", collectionIndex = index).isEmpty())
    }
}
