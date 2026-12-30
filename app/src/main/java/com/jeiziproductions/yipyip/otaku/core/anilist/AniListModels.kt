package com.jeiziproductions.yipyip.otaku.core.anilist

import com.jeiziproductions.yipyip.otaku.core.model.AnimeActor
import com.jeiziproductions.yipyip.otaku.core.model.AnimeNextAiring

enum class AniListCatalogCategory(val title: String) {
    TRENDING("Trending Now"),
    POPULAR("Popular Anime"),
    TOP_RATED("Top Rated"),
    SEASONAL("Seasonal Anime"),
    RECENTLY_AIRED("Recently Aired"),
    GENRE("Explore Genres")
}

data class AniListSeasonInfo(
    val season: String,
    val year: Int
) {
    val label: String get() = "${season.lowercase().replaceFirstChar { it.uppercase() }} $year"
}

data class AniListMedia(
    val id: Int,
    val idMal: Int? = null,
    val titleRomaji: String,
    val titleEnglish: String? = null,
    val titleNative: String? = null,
    val synonyms: List<String> = emptyList(),
    val description: String? = null,
    val format: String? = null,
    val status: String? = null,
    val coverImageUrl: String? = null,
    val bannerImageUrl: String? = null,
    val genres: List<String> = emptyList(),
    val averageScore: Int? = null,
    val season: String? = null,
    val seasonYear: Int? = null,
    val episodes: Int? = null,
    val durationMinutes: Int? = null,
    val isAdult: Boolean = false,
    val studios: List<String> = emptyList(),
    val characters: List<AnimeActor> = emptyList(),
    val relations: List<AniListMedia> = emptyList(),
    val recommendations: List<AniListMedia> = emptyList(),
    val relationType: String? = null,
    val nextAiring: AnimeNextAiring? = null
) {
    val displayTitle: String
        get() = titleEnglish?.takeIf { it.isNotBlank() } ?: titleRomaji.ifBlank { titleNative.orEmpty() }.ifBlank { "Untitled" }

    val allTitles: List<String>
        get() = buildList {
            titleEnglish?.takeIf { it.isNotBlank() }?.let(::add)
            if (titleRomaji.isNotBlank()) add(titleRomaji)
            titleNative?.takeIf { it.isNotBlank() }?.let(::add)
            synonyms.filter { it.isNotBlank() }.forEach(::add)
        }.distinct()

    val scoreOutOfTen: Float?
        get() = averageScore?.takeIf { it > 0 }?.let { (it / 10f).coerceIn(0f, 10f) }

    val cleanDescription: String?
        get() = description
            ?.replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            ?.replace(Regex("<[^>]+>"), "")
            ?.replace("&amp;", "&")
            ?.replace("&quot;", "\"")
            ?.replace("&#039;", "'")
            ?.replace("&lt;", "<")
            ?.replace("&gt;", ">")
            ?.trim()
            ?.takeIf { it.isNotBlank() }

    val seasonLabel: String?
        get() = when {
            !season.isNullOrBlank() && seasonYear != null ->
                "${season.lowercase().replaceFirstChar { it.uppercase() }} $seasonYear"
            seasonYear != null -> seasonYear.toString()
            else -> null
        }
}

data class AniListAiringEntry(
    val id: Int,
    val airingAtUnixSeconds: Long,
    val episode: Int,
    val media: AniListMedia
)

data class AniListPage<T>(
    val items: List<T>,
    val currentPage: Int,
    val hasNextPage: Boolean
)

sealed interface AniListResult<out T> {
    data class Success<T>(val data: T) : AniListResult<T>
    data class Failure(val message: String, val isRateLimited: Boolean = false) : AniListResult<Nothing>
}

val ANILIST_GENRES: List<String> = listOf(
    "Action",
    "Adventure",
    "Comedy",
    "Drama",
    "Ecchi",
    "Fantasy",
    "Horror",
    "Mahou Shoujo",
    "Mecha",
    "Music",
    "Mystery",
    "Psychological",
    "Romance",
    "Sci-Fi",
    "Slice of Life",
    "Sports",
    "Supernatural",
    "Thriller"
)
