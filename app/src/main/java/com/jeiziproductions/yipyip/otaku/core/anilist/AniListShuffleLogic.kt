package com.jeiziproductions.yipyip.otaku.core.anilist

import kotlin.random.Random

/**
 * Pure, testable client-side sampling logic for Search's "Shuffle / Surprise Me" feature.
 *
 * Uses bounded requests (at most 2 pages per shuffle) across diverse AniList sort modes
 * without relying on `pageInfo.total` or `pageInfo.lastPage`.
 */
object AniListShuffleLogic {
    const val RESULT_LIMIT = 12
    const val PER_PAGE = 25
    const val RECENT_HISTORY_LIMIT = 36
    const val MIN_SHUFFLE_COOLDOWN_MS = 800L

    data class ShuffleSampleRequest(
        val sort: String,
        val page: Int
    )

    val BROAD_SORT_MODES: List<String> = listOf(
        "POPULARITY_DESC",
        "SCORE_DESC",
        "TRENDING_DESC",
        "FAVOURITES_DESC",
        "START_DATE_DESC"
    )

    fun maxSamplePageForSort(sort: String): Int = when (sort) {
        "TRENDING_DESC", "START_DATE_DESC" -> 6
        else -> 12
    }

    /**
     * Picks the primary sample request for a shuffle tap.
     * - When filters are applied: starts at page 1 with a randomized sort mode so valid results
     *   are always found even for narrow filter combinations.
     * - When no filters are applied: picks a randomized sort mode and bounded page.
     */
    fun pickPrimaryRequest(
        hasFilters: Boolean,
        random: Random = Random.Default
    ): ShuffleSampleRequest {
        val sort = BROAD_SORT_MODES.random(random)
        val page = if (hasFilters) {
            1
        } else {
            random.nextInt(1, maxSamplePageForSort(sort) + 1)
        }
        return ShuffleSampleRequest(sort = sort, page = page)
    }

    /**
     * Picks one optional secondary request to diversify the candidate pool when advancing
     * to a second page is valid (`hasNextPage == true` for filtered queries).
     */
    fun pickSecondaryRequest(
        primary: ShuffleSampleRequest,
        hasFilters: Boolean,
        primaryHasNextPage: Boolean,
        random: Random = Random.Default
    ): ShuffleSampleRequest? {
        if (hasFilters && !primaryHasNextPage) return null
        val otherSorts = BROAD_SORT_MODES.filterNot { it == primary.sort }
        val sort = if (hasFilters) primary.sort else otherSorts.random(random)
        val page = if (hasFilters) {
            random.nextInt(2, 5)
        } else {
            random.nextInt(1, maxSamplePageForSort(sort) + 1)
        }
        return ShuffleSampleRequest(sort = sort, page = page)
    }

    /**
     * Deduplicates by AniList ID, excludes adult media defensively, avoids recently shown IDs
     * when possible, and returns up to [limit] unique randomized items.
     */
    fun selectUniqueRandomBatch(
        pool: List<AniListMedia>,
        recentlyShownIds: Set<Int> = emptySet(),
        limit: Int = RESULT_LIMIT,
        random: Random = Random.Default
    ): List<AniListMedia> {
        if (limit <= 0 || pool.isEmpty()) return emptyList()
        val eligible = pool
            .filter { !it.isAdult && it.id > 0 }
            .distinctBy { it.id }
        if (eligible.isEmpty()) return emptyList()

        val fresh = eligible.filterNot { it.id in recentlyShownIds }.shuffled(random)
        if (fresh.size >= limit) return fresh.take(limit)

        val fallback = eligible.filter { it.id in recentlyShownIds }.shuffled(random)
        return (fresh + fallback).take(limit)
    }

    /**
     * Appends newly displayed AniList IDs into a bounded session-local history list
     * so subsequent shuffles prefer fresh titles without permanently blacklisting any anime.
     */
    fun updateRecentHistory(
        previous: List<Int>,
        newlyShown: List<AniListMedia>,
        maxSize: Int = RECENT_HISTORY_LIMIT
    ): List<Int> {
        val added = newlyShown.map { it.id }.filter { it > 0 }
        val merged = (added + previous.filterNot { it in added })
        return if (merged.size > maxSize) merged.take(maxSize) else merged
    }
}
