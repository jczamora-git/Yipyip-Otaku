package com.jeiziproductions.yipyip.otaku.core.library

import com.jeiziproductions.yipyip.otaku.core.model.AnimeSummary

/**
 * Pure filtering options for the Discovery-style Library Watchlist dropdown.
 * Never mutates persisted anime statuses or Auto mode behavior.
 */
enum class WatchlistFilter(val label: String) {
    ALL("All"),
    WATCHING("Watching"),
    PLAN_TO_WATCH("Plan to Watch"),
    COMPLETED("Completed"),
    ON_HOLD("On Hold"),
    DROPPED("Dropped");

    fun matches(entry: SavedAnimeEntry): Boolean {
        val status = entry.status ?: return false
        return when (this) {
            ALL -> true
            WATCHING -> status == LibraryStatus.WATCHING
            PLAN_TO_WATCH -> status == LibraryStatus.PLAN_TO_WATCH
            COMPLETED -> status == LibraryStatus.COMPLETED
            ON_HOLD -> status == LibraryStatus.ON_HOLD
            DROPPED -> status == LibraryStatus.DROPPED
        }
    }

    companion object {
        val DEFAULT: WatchlistFilter = WATCHING
    }
}

object LibraryFilterLogic {

    /**
     * Builds canonical anime keys to matching custom collection names so local Library
     * search can match anime by their collection membership as well as title/source.
     */
    fun buildCollectionMembershipIndex(collections: List<CustomCollection>): Map<String, List<String>> {
        val index = LinkedHashMap<String, MutableList<String>>()
        collections.forEach { col ->
            col.items.forEach { item ->
                index.getOrPut(item.animeKey) { mutableListOf() }.add(col.name)
            }
        }
        return index
    }

    fun matchesSavedQuery(
        entry: SavedAnimeEntry,
        query: String,
        collectionIndex: Map<String, List<String>> = emptyMap()
    ): Boolean {
        val q = query.trim()
        if (q.isEmpty()) return true
        if (entry.title.contains(q, ignoreCase = true)) return true
        if (entry.sourceName.contains(q, ignoreCase = true)) return true
        val canonicalKey = EpisodeCompletionLogic.canonicalAnimeKey(
            anilistId = entry.anilistId,
            sourceId = entry.sourceId,
            animeId = entry.id
        )
        val colNames = collectionIndex[canonicalKey].orEmpty()
        return colNames.any { it.contains(q, ignoreCase = true) }
    }

    fun filterWatchlist(
        savedAnime: List<SavedAnimeEntry>,
        filter: WatchlistFilter,
        query: String = "",
        collectionIndex: Map<String, List<String>> = emptyMap()
    ): List<SavedAnimeEntry> {
        val deduped = EpisodeCompletionLogic.deduplicateSavedAnime(savedAnime) { animeId ->
            savedAnime.firstOrNull { it.id == animeId }?.anilistId
        }
        return deduped.filter { entry ->
            entry.status != null &&
                filter.matches(entry) &&
                matchesSavedQuery(entry, query, collectionIndex)
        }
    }

    fun filterFavorites(
        savedAnime: List<SavedAnimeEntry>,
        query: String = "",
        collectionIndex: Map<String, List<String>> = emptyMap()
    ): List<SavedAnimeEntry> {
        val deduped = EpisodeCompletionLogic.deduplicateSavedAnime(savedAnime) { animeId ->
            savedAnime.firstOrNull { it.id == animeId }?.anilistId
        }
        return deduped.filter { entry ->
            entry.isFavorite && matchesSavedQuery(entry, query, collectionIndex)
        }
    }

    fun filterCollections(
        collections: List<CustomCollection>,
        query: String = ""
    ): List<CustomCollection> {
        val q = query.trim()
        if (q.isEmpty()) return collections
        return collections.filter { col ->
            col.name.contains(q, ignoreCase = true) ||
                col.description.contains(q, ignoreCase = true) ||
                col.items.any { it.title.contains(q, ignoreCase = true) }
        }
    }
}
