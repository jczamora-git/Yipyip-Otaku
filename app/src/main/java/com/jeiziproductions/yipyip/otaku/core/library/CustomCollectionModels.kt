package com.jeiziproductions.yipyip.otaku.core.library

import com.jeiziproductions.yipyip.otaku.core.model.AnimeSummary
import java.util.UUID

/**
 * Lightweight anime reference stored inside a user-created Custom Collection.
 * Uses [animeKey] (preferring AniList ID when known) so membership stays stable
 * across sources and independent of Library watchlist statuses.
 */
data class CustomCollectionItem(
    val animeKey: String,
    val animeId: String,
    val url: String,
    val title: String,
    val thumbnailUrl: String? = null,
    val sourceId: String,
    val sourceName: String,
    val mediaType: String? = null,
    val anilistId: Int? = null,
    val addedAtMs: Long = 0L
) {
    fun toAnimeSummary(): AnimeSummary = AnimeSummary(
        id = animeId,
        url = url,
        title = title.ifBlank { "Untitled" },
        thumbnailUrl = thumbnailUrl,
        sourceId = sourceId,
        mediaType = mediaType
    )
}

/**
 * User-created anime collection (inspired by Spotify playlists).
 * Independent from Library watchlist statuses; deleting a collection never removes
 * anime from the user's Library or Watch History.
 */
data class CustomCollection(
    val id: String,
    val name: String,
    val description: String = "",
    val items: List<CustomCollectionItem> = emptyList(),
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
) {
    val count: Int get() = items.size

    /** Up to 4 distinct non-blank poster URLs for cover artwork (single or 2x2 mosaic). */
    val coverArtworkUrls: List<String>
        get() = items.mapNotNull { it.thumbnailUrl?.takeIf { url -> url.isNotBlank() } }
            .distinct()
            .take(4)
}

object CustomCollectionLogic {
    const val MAX_NAME_LENGTH = 60
    const val MAX_DESCRIPTION_LENGTH = 160

    fun canonicalItemKey(
        anilistId: Int?,
        sourceId: String,
        animeId: String
    ): String = EpisodeCompletionLogic.canonicalAnimeKey(
        anilistId = anilistId,
        sourceId = sourceId,
        animeId = animeId
    )

    fun createCollection(
        rawName: String,
        rawDescription: String = "",
        id: String = UUID.randomUUID().toString(),
        nowMs: Long = System.currentTimeMillis()
    ): CustomCollection? {
        val name = rawName.trim().take(MAX_NAME_LENGTH)
        if (name.isEmpty()) return null
        val desc = rawDescription.trim().take(MAX_DESCRIPTION_LENGTH)
        return CustomCollection(
            id = id,
            name = name,
            description = desc,
            items = emptyList(),
            createdAtMs = nowMs,
            updatedAtMs = nowMs
        )
    }

    fun renameCollection(
        collection: CustomCollection,
        rawName: String,
        rawDescription: String,
        nowMs: Long = System.currentTimeMillis()
    ): CustomCollection? {
        val name = rawName.trim().take(MAX_NAME_LENGTH)
        if (name.isEmpty()) return null
        val desc = rawDescription.trim().take(MAX_DESCRIPTION_LENGTH)
        return collection.copy(
            name = name,
            description = desc,
            updatedAtMs = nowMs
        )
    }

    fun containsItem(collection: CustomCollection, animeKey: String): Boolean =
        collection.items.any { it.animeKey == animeKey }

    /**
     * Adds [item] if not already present (deduplicated by [CustomCollectionItem.animeKey]).
     */
    fun addItem(
        collection: CustomCollection,
        item: CustomCollectionItem,
        nowMs: Long = System.currentTimeMillis()
    ): CustomCollection {
        if (item.animeKey.isBlank() || containsItem(collection, item.animeKey)) {
            return collection
        }
        return collection.copy(
            items = listOf(item) + collection.items,
            updatedAtMs = nowMs
        )
    }

    fun removeItem(
        collection: CustomCollection,
        animeKey: String,
        nowMs: Long = System.currentTimeMillis()
    ): CustomCollection {
        val filtered = collection.items.filterNot { it.animeKey == animeKey }
        if (filtered.size == collection.items.size) return collection
        return collection.copy(
            items = filtered,
            updatedAtMs = nowMs
        )
    }

    /**
     * Toggles [item] in [collection]. Returns updated collection and whether item is now present.
     */
    fun toggleItem(
        collection: CustomCollection,
        item: CustomCollectionItem,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<CustomCollection, Boolean> {
        return if (containsItem(collection, item.animeKey)) {
            removeItem(collection, item.animeKey, nowMs) to false
        } else {
            addItem(collection, item, nowMs) to true
        }
    }

    fun deleteCollection(
        collections: List<CustomCollection>,
        collectionId: String
    ): List<CustomCollection> = collections.filterNot { it.id == collectionId }
}
