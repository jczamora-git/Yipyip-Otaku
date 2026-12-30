package com.jeiziproductions.yipyip.otaku.core.share

import java.util.Locale

enum class ShareCardFormat(
    val label: String,
    val aspectLabel: String,
    val widthPx: Int,
    val heightPx: Int
) {
    STORY("Story", "9:16", 1080, 1920),
    POST("Post", "4:5", 1080, 1350)
}

enum class SingleAnimeTemplate(
    val label: String,
    val subtitle: String
) {
    SPOTLIGHT("Spotlight", "Poster-forward recommendation"),
    EDITORIAL("Editorial", "Magazine-style anime pick"),
    MINIMAL("Minimal", "Pure monochrome framing")
}

enum class ShelfTemplate(
    val label: String,
    val subtitle: String
) {
    MY_TOP_PICKS("Top Picks", "Editorial poster grid"),
    MY_OTAKU_SHELF("Otaku Shelf", "Gallery showcase"),
    ANIME_COLLECTION("Collection", "Minimalist curated frame")
}

enum class ShelfSourceType(val label: String) {
    FAVORITES("Favorites"),
    WATCHLIST("Watchlist"),
    COLLECTION("Collection")
}

data class ShareAnimeItem(
    val canonicalKey: String,
    val anilistId: Int? = null,
    val title: String,
    val posterUrl: String? = null,
    val genres: List<String> = emptyList(),
    val seasonYear: Int? = null,
    val averageScore: Int? = null,
    val format: String? = null
)

data class SingleShareCardRequest(
    val anime: ShareAnimeItem,
    val template: SingleAnimeTemplate = SingleAnimeTemplate.SPOTLIGHT,
    val format: ShareCardFormat = ShareCardFormat.STORY,
    val recommendationText: String = ""
)

data class ShelfShareCardRequest(
    val items: List<ShareAnimeItem>,
    val template: ShelfTemplate = ShelfTemplate.MY_TOP_PICKS,
    val format: ShareCardFormat = ShareCardFormat.STORY,
    val heading: String = ShareCardLogic.DEFAULT_SHELF_HEADING,
    val sourceLabel: String = ""
)

/**
 * Pure, testable helpers for Yipyip Share Cards (Phase 1 & Phase 2).
 * Never mutates Favorites, Watchlist, Collections, or viewing history.
 */
object ShareCardLogic {

    const val MAX_RECOMMENDATION_LENGTH = 120
    const val MAX_SHELF_ITEMS = 6
    const val MAX_HEADING_LENGTH = 42
    const val DEFAULT_SHELF_HEADING = "My Top Picks"

    val RECOMMENDATION_PRESETS: List<String> = listOf(
        "You should watch this!",
        "One of my favorites!",
        "Highly recommended!",
        "Definitely worth watching."
    )

    val SHELF_HEADING_PRESETS: List<String> = listOf(
        "My Top Picks",
        "My Favorite Anime",
        "My Otaku Shelf",
        "Anime Worth Watching",
        "My Anime Collection"
    )

    fun sanitizeRecommendationText(raw: String): String {
        val normalized = raw
            .replace("\r\n", " ")
            .replace('\n', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
        return if (normalized.length > MAX_RECOMMENDATION_LENGTH) {
            normalized.take(MAX_RECOMMENDATION_LENGTH).trimEnd()
        } else {
            normalized
        }
    }

    fun sanitizeShelfHeading(raw: String, fallback: String = DEFAULT_SHELF_HEADING): String {
        val normalized = raw
            .replace("\r\n", " ")
            .replace('\n', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
        if (normalized.isEmpty()) return fallback
        return if (normalized.length > MAX_HEADING_LENGTH) {
            normalized.take(MAX_HEADING_LENGTH).trimEnd()
        } else {
            normalized
        }
    }

    /**
     * Adds or removes an item from the share selection while preserving chosen order,
     * preventing duplicate canonical entries, and enforcing [MAX_SHELF_ITEMS].
     */
    fun toggleShelfSelection(
        current: List<ShareAnimeItem>,
        item: ShareAnimeItem
    ): List<ShareAnimeItem> {
        if (item.canonicalKey.isBlank()) return current
        val existingIdx = current.indexOfFirst { it.canonicalKey == item.canonicalKey }
        if (existingIdx >= 0) {
            return current.filterIndexed { idx, _ -> idx != existingIdx }
        }
        if (current.size >= MAX_SHELF_ITEMS) return current
        return current + item
    }

    fun moveItem(
        current: List<ShareAnimeItem>,
        fromIndex: Int,
        toIndex: Int
    ): List<ShareAnimeItem> {
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) {
            return current
        }
        val mutable = current.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        return mutable
    }

    fun deduplicate(items: List<ShareAnimeItem>): List<ShareAnimeItem> =
        items.filter { it.canonicalKey.isNotBlank() && it.title.isNotBlank() }
            .distinctBy { it.canonicalKey }

    fun buildExportFileName(isShelf: Boolean, timestampMs: Long = System.currentTimeMillis()): String {
        val prefix = if (isShelf) "Yipyip_My_Anime_Shelf" else "Yipyip_Anime_Recommendation"
        return "${prefix}_$timestampMs.png"
    }

    /**
     * Formats truthful, non-empty metadata segments without ever printing "null"
     * or dangling separators. Score is explicitly labeled as AniList when present.
     */
    fun formatMetadataLine(item: ShareAnimeItem): String {
        val parts = ArrayList<String>(4)
        item.seasonYear?.takeIf { it > 1900 }?.let { parts += it.toString() }
        item.genres.map { it.trim() }.filter { it.isNotEmpty() }.take(2).forEach { parts += it }
        item.averageScore?.takeIf { it in 1..100 }?.let { score ->
            parts += "AniList ${"%.1f".format(Locale.US, score / 10.0)}"
        }
        return parts.joinToString(" · ")
    }
}
