package com.jeiziproductions.yipyip.otaku.core.home

/**
 * Stable identifiers and pure ordering logic for reorderable Home discovery sections.
 * New sections introduced in future updates are automatically appended without losing
 * the user's saved ordering.
 */
enum class HomeSectionId(
    val stableId: String,
    val title: String,
    val subtitle: String
) {
    CONTINUE_WATCHING(
        stableId = "continue_watching",
        title = "Continue Watching",
        subtitle = "Resume where you left off"
    ),
    FOR_YOU(
        stableId = "for_you",
        title = "For You",
        subtitle = "Personalized picks based on your activity"
    ),
    BECAUSE_YOU_WATCHED(
        stableId = "because_you_watched",
        title = "Because You Watched",
        subtitle = "Suggestions inspired by your history"
    ),
    TRENDING(
        stableId = "trending",
        title = "Trending Now",
        subtitle = "Popular right now on AniList"
    ),
    SEASONAL(
        stableId = "seasonal",
        title = "This Season",
        subtitle = "Current season highlights"
    ),
    TOP_RATED(
        stableId = "top_rated",
        title = "Top Rated",
        subtitle = "Highest-rated anime"
    ),
    EXPLORE(
        stableId = "explore",
        title = "Explore",
        subtitle = "Genres and airing calendar"
    );

    companion object {
        val DEFAULT_ORDER: List<HomeSectionId> = listOf(
            CONTINUE_WATCHING,
            FOR_YOU,
            BECAUSE_YOU_WATCHED,
            TRENDING,
            SEASONAL,
            TOP_RATED,
            EXPLORE
        )

        fun fromStableId(raw: String?): HomeSectionId? =
            entries.firstOrNull { it.stableId.equals(raw?.trim(), ignoreCase = true) }
    }
}

object HomeSectionOrdering {
    /**
     * Normalizes a persisted list of stable IDs:
     * - Preserves valid saved order
     * - Removes unknown or duplicate IDs
     * - Appends any newly added sections in their default relative order
     */
    fun normalize(
        savedIds: List<String>,
        defaults: List<HomeSectionId> = HomeSectionId.DEFAULT_ORDER
    ): List<HomeSectionId> {
        val defaultSet = defaults.toSet()
        val resolved = ArrayList<HomeSectionId>(defaults.size)
        val seen = HashSet<HomeSectionId>(defaults.size)
        for (raw in savedIds) {
            val id = HomeSectionId.fromStableId(raw) ?: continue
            if (id in defaultSet && seen.add(id)) {
                resolved.add(id)
            }
        }
        for (id in defaults) {
            if (seen.add(id)) {
                resolved.add(id)
            }
        }
        return resolved
    }

    /**
     * Moves an item from [fromIndex] to [toIndex] without mutating [current].
     */
    fun <T> moveItem(current: List<T>, fromIndex: Int, toIndex: Int): List<T> {
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) {
            return current
        }
        val mutable = current.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        return mutable
    }

    fun serialize(order: List<HomeSectionId>): String =
        order.joinToString(",") { it.stableId }

    fun deserialize(raw: String?): List<HomeSectionId> {
        if (raw.isNullOrBlank()) return HomeSectionId.DEFAULT_ORDER
        return normalize(raw.split(","))
    }

    fun isDefault(order: List<HomeSectionId>): Boolean =
        order == HomeSectionId.DEFAULT_ORDER
}
