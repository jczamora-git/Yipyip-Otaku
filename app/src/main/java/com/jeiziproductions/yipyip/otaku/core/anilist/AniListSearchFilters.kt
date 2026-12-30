package com.jeiziproductions.yipyip.otaku.core.anilist

import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import kotlin.random.Random

enum class AniListMediaStatus(val label: String, val graphQlValue: String) {
    FINISHED("Finished", "FINISHED"),
    RELEASING("Releasing", "RELEASING"),
    NOT_YET_RELEASED("Not Yet Released", "NOT_YET_RELEASED"),
    CANCELLED("Cancelled", "CANCELLED"),
    HIATUS("Hiatus", "HIATUS")
}

enum class AniListSeason(val label: String, val graphQlValue: String) {
    WINTER("Winter", "WINTER"),
    SPRING("Spring", "SPRING"),
    SUMMER("Summer", "SUMMER"),
    FALL("Fall", "FALL")
}

data class AniListTag(
    val name: String,
    val category: String = "",
    val isAdult: Boolean = false,
    val isGeneralSpoiler: Boolean = false
)

data class YearDecade(
    val startYear: Int,
    val label: String,
    val years: List<Int>
)

/**
 * Immutable AniList catalog filter state used by Search.
 * Separate from local Watchlist status and raw CloudStream provider search.
 */
data class AniListSearchFilters(
    val status: AniListMediaStatus? = null,
    val season: AniListSeason? = null,
    val year: Int? = null,
    val genres: Set<String> = emptySet(),
    val tags: Set<String> = emptySet()
) {
    val activeFilterCount: Int
        get() = (if (status != null) 1 else 0) +
            (if (season != null) 1 else 0) +
            (if (year != null) 1 else 0) +
            genres.size +
            tags.size

    val isEmpty: Boolean
        get() = activeFilterCount == 0

    /**
     * Builds typed GraphQL variables for AniList's `Page.media(...)` query.
     * - When both [season] and [year] are set: uses `season` + `seasonYear`.
     * - When only [year] is set: uses `startDate_greater` / `startDate_lesser` FuzzyDateInt bounds
     *   so results span all four seasons of that year.
     * - When only [season] is set: uses `season`.
     */
    fun toGraphQLVariables(
        searchQuery: String? = null,
        page: Int = 1,
        perPage: Int = 20
    ): JSONObject {
        val trimmedQuery = searchQuery?.trim().orEmpty()
        val vars = JSONObject().apply {
            put("page", page.coerceAtLeast(1))
            put("perPage", perPage.coerceIn(1, 50))
            if (trimmedQuery.isNotEmpty()) {
                put("search", trimmedQuery)
                put("sort", JSONArray().put("SEARCH_MATCH").put("POPULARITY_DESC"))
            } else {
                put("sort", JSONArray().put("POPULARITY_DESC"))
            }
            status?.let { put("status", it.graphQlValue) }
            if (season != null && year != null) {
                put("season", season.graphQlValue)
                put("seasonYear", year)
            } else if (year != null) {
                // FuzzyDateInt bounds: e.g. 2024 -> (20240000, 20250000) covers 20240101..20241231
                put("startDateGreater", year * 10_000)
                put("startDateLesser", (year + 1) * 10_000)
            } else if (season != null) {
                put("season", season.graphQlValue)
            }
            val sortedGenres = genres.map { it.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
            if (sortedGenres.isNotEmpty()) {
                put("genreIn", JSONArray().apply { sortedGenres.forEach { put(it) } })
            }
            val sortedTags = tags.map { it.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
            if (sortedTags.isNotEmpty()) {
                put("tagIn", JSONArray().apply { sortedTags.forEach { put(it) } })
            }
        }
        return vars
    }

    fun cacheKey(searchQuery: String? = null, page: Int = 1, perPage: Int = 20): String {
        val q = searchQuery?.trim()?.lowercase().orEmpty()
        val g = genres.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.sorted().joinToString(",")
        val t = tags.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.sorted().joinToString(",")
        return "catalog:q=$q|st=${status?.graphQlValue.orEmpty()}|se=${season?.graphQlValue.orEmpty()}|yr=${year ?: ""}|g=$g|t=$t|p=${page.coerceAtLeast(1)}|n=$perPage"
    }

    companion object {
        const val MIN_SUPPORTED_YEAR = 1970

        fun buildYearOptions(
            currentYear: Int = Calendar.getInstance().get(Calendar.YEAR)
        ): List<Int> {
            val maxYear = (currentYear + 1).coerceAtLeast(MIN_SUPPORTED_YEAR)
            return (maxYear downTo MIN_SUPPORTED_YEAR).toList()
        }

        fun buildYearDecades(
            currentYear: Int = Calendar.getInstance().get(Calendar.YEAR)
        ): List<YearDecade> {
            val years = buildYearOptions(currentYear)
            return years
                .groupBy { (it / 10) * 10 }
                .entries
                .sortedByDescending { it.key }
                .map { (decadeStart, decadeYears) ->
                    YearDecade(
                        startYear = decadeStart,
                        label = "${decadeStart}s",
                        years = decadeYears.sorted()
                    )
                }
        }

        /**
         * Samples up to [limit] unique safe tags randomly across the full AniList tag catalog,
         * preferring tags not shown in [previousBatchNames] when enough eligible tags exist.
         */
        fun pickShuffledTagBatch(
            tags: List<AniListTag>,
            previousBatchNames: Set<String> = emptySet(),
            limit: Int = 12,
            random: Random = Random.Default
        ): List<AniListTag> {
            if (limit <= 0) return emptyList()
            val eligible = filterSafeTags(tags).distinctBy { it.name.lowercase() }
            if (eligible.isEmpty()) return emptyList()

            val prevLower = previousBatchNames.map { it.lowercase() }.toSet()
            val fresh = eligible.filterNot { it.name.lowercase() in prevLower }.shuffled(random)
            if (fresh.size >= limit) return fresh.take(limit)

            val fallback = eligible.filter { it.name.lowercase() in prevLower }.shuffled(random)
            return (fresh + fallback).take(limit)
        }

        fun filterSafeTags(
            tags: List<AniListTag>,
            query: String = "",
            includeSpoilers: Boolean = false
        ): List<AniListTag> {
            val q = query.trim()
            return tags
                .filter { !it.isAdult && (includeSpoilers || !it.isGeneralSpoiler) }
                .filter {
                    q.isEmpty() ||
                        it.name.contains(q, ignoreCase = true) ||
                        it.category.contains(q, ignoreCase = true)
                }
                .sortedWith(compareBy({ it.category.lowercase() }, { it.name.lowercase() }))
        }
    }
}
