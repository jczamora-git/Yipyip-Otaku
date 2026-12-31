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
    PINNED(
        stableId = "pinned",
        title = "Pinned",
        subtitle = "Your priority anime"
    ),
    CONTINUE_WATCHING(
        stableId = "continue_watching",
        title = "Continue Watching",
        subtitle = "Resume where you left off"
    ),
    RECENTLY_AIRED(
        stableId = "recently_aired",
        title = "Recently Aired",
        subtitle = "Episodes aired in the last 3 days"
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
    GENRES(
        stableId = "genres",
        title = "Genres",
        subtitle = "Browse anime by genre"
    ),
    CALENDAR(
        stableId = "calendar",
        title = "Calendar",
        subtitle = "Upcoming airing schedule"
    ),
    @Deprecated("Replaced by GENRES and CALENDAR in Discovery 2.1")
    EXPLORE(
        stableId = "explore",
        title = "Explore",
        subtitle = "Genres and airing calendar"
    );

    companion object {
        val DEFAULT_ORDER: List<HomeSectionId> = listOf(
            PINNED,
            CONTINUE_WATCHING,
            RECENTLY_AIRED,
            TRENDING,
            FOR_YOU,
            TOP_RATED,
            SEASONAL,
            BECAUSE_YOU_WATCHED,
            GENRES,
            CALENDAR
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

    /**
     * One-time migration for persisted Home layouts saved before [HomeSectionId.RECENTLY_AIRED]
     * existed: inserts `RECENTLY_AIRED` immediately after `CONTINUE_WATCHING` (or right after
     * `PINNED` if `CONTINUE_WATCHING` is absent) without disturbing the relative order of any
     * existing section. If `RECENTLY_AIRED` is already present, returns normalized order unchanged.
     */
    fun migrateAddRecentlyAired(savedIds: List<String>): List<HomeSectionId> {
        val alreadyHasRecentlyAired = savedIds.any {
            fromStableIdOrNull(it) == HomeSectionId.RECENTLY_AIRED
        }
        val normalized = normalize(savedIds)
        if (alreadyHasRecentlyAired) return normalized

        val withoutRecent = normalized.filter { it != HomeSectionId.RECENTLY_AIRED }.toMutableList()
        val cwIdx = withoutRecent.indexOf(HomeSectionId.CONTINUE_WATCHING)
        val pinnedIdx = withoutRecent.indexOf(HomeSectionId.PINNED)
        val insertIdx = when {
            cwIdx >= 0 -> cwIdx + 1
            pinnedIdx >= 0 -> pinnedIdx + 1
            else -> 0
        }
        withoutRecent.add(insertIdx, HomeSectionId.RECENTLY_AIRED)
        return withoutRecent
    }

    /**
     * One-time Discovery 2.1 migration: replaces any legacy `"explore"` slot in-place with
     * [HomeSectionId.GENRES] followed by [HomeSectionId.CALENDAR] while preserving all other
     * custom ordering and hidden-section preferences. If `"explore"` was hidden, both
     * replacement sections inherit that hidden state. Never duplicates IDs.
     */
    fun migrateExploreToGenresAndCalendar(
        savedIds: List<String>,
        hiddenIds: Collection<String> = emptySet(),
        includeRecentlyAiredAfterContinueWatching: Boolean = false
    ): Pair<List<HomeSectionId>, Set<HomeSectionId>> {
        val expandedOrder = ArrayList<String>(savedIds.size + 2)
        val hasGenres = savedIds.any { it.trim().equals(HomeSectionId.GENRES.stableId, ignoreCase = true) }
        val hasCalendar = savedIds.any { it.trim().equals(HomeSectionId.CALENDAR.stableId, ignoreCase = true) }
        var replacedExplore = false
        for (raw in savedIds) {
            val trimmed = raw.trim()
            if (trimmed.equals("explore", ignoreCase = true)) {
                if (!replacedExplore) {
                    replacedExplore = true
                    if (!hasGenres) expandedOrder.add(HomeSectionId.GENRES.stableId)
                    if (!hasCalendar) expandedOrder.add(HomeSectionId.CALENDAR.stableId)
                }
            } else if (trimmed.isNotEmpty()) {
                expandedOrder.add(trimmed)
            }
        }
        val order = if (includeRecentlyAiredAfterContinueWatching) {
            migrateAddRecentlyAired(expandedOrder)
        } else {
            normalize(expandedOrder)
        }

        val expandedHidden = LinkedHashSet<String>()
        var exploreWasHidden = false
        for (raw in hiddenIds) {
            val trimmed = raw.trim()
            if (trimmed.equals("explore", ignoreCase = true)) {
                exploreWasHidden = true
            } else if (trimmed.isNotEmpty()) {
                expandedHidden.add(trimmed)
            }
        }
        if (exploreWasHidden) {
            expandedHidden.add(HomeSectionId.GENRES.stableId)
            expandedHidden.add(HomeSectionId.CALENDAR.stableId)
        }
        val hidden = normalizeHidden(expandedHidden)
        return order to hidden
    }

    private fun fromStableIdOrNull(raw: String?): HomeSectionId? =
        HomeSectionId.fromStableId(raw)

    fun isDefault(order: List<HomeSectionId>): Boolean =
        order == HomeSectionId.DEFAULT_ORDER

    fun isDefaultLayout(order: List<HomeSectionId>, hidden: Set<HomeSectionId>): Boolean =
        order == HomeSectionId.DEFAULT_ORDER && hidden.isEmpty()

    /**
     * Derives the Home display order so [HomeSectionId.PINNED] is always the FIRST
     * content section whenever [hasPinnedAnime] is true, and omitted when empty.
     * Never mutates or resets the user's persisted [savedOrder].
     */
    fun effectiveDisplayOrder(
        savedOrder: List<HomeSectionId>,
        hidden: Set<HomeSectionId>,
        hasPinnedAnime: Boolean
    ): List<HomeSectionId> {
        val nonPinned = savedOrder.filter { it != HomeSectionId.PINNED && it !in hidden }
        return if (hasPinnedAnime) {
            listOf(HomeSectionId.PINNED) + nonPinned
        } else {
            nonPinned
        }
    }

    /**
     * Normalizes persisted hidden section IDs:
     * - Ignores unknown/blank/duplicate IDs
     * - Guarantees at least one valid section remains visible
     */
    fun normalizeHidden(
        rawIds: Collection<String>,
        defaults: List<HomeSectionId> = HomeSectionId.DEFAULT_ORDER
    ): Set<HomeSectionId> {
        val defaultSet = defaults.toSet()
        val resolved = LinkedHashSet<HomeSectionId>()
        for (raw in rawIds) {
            val id = HomeSectionId.fromStableId(raw) ?: continue
            if (id in defaultSet) resolved.add(id)
        }
        // Prevent an empty homepage where every section is hidden.
        if (resolved.size >= defaultSet.size && defaults.isNotEmpty()) {
            resolved.remove(defaults.first())
        }
        return resolved
    }

    fun hideSection(
        currentHidden: Set<HomeSectionId>,
        section: HomeSectionId,
        allSections: List<HomeSectionId> = HomeSectionId.DEFAULT_ORDER
    ): Set<HomeSectionId> {
        val validAll = allSections.toSet()
        if (section !in validAll) return currentHidden
        val visibleCount = validAll.count { it !in currentHidden }
        if (section !in currentHidden && visibleCount <= 1) {
            return currentHidden
        }
        return currentHidden + section
    }

    fun showSection(
        currentHidden: Set<HomeSectionId>,
        section: HomeSectionId
    ): Set<HomeSectionId> = currentHidden - section

    fun serializeHidden(hidden: Set<HomeSectionId>): String =
        hidden.joinToString(",") { it.stableId }

    fun deserializeHidden(raw: String?): Set<HomeSectionId> {
        if (raw.isNullOrBlank()) return emptySet()
        return normalizeHidden(raw.split(","))
    }
}
