package com.jeiziproductions.yipyip.otaku.core.library

/**
 * Local-first viewing statistics models derived solely from persisted device records.
 * Used as the data foundation for the upcoming Data dashboard, recommendations, and reminders.
 */
data class AnimeViewingStats(
    val animeKey: String,
    val anilistId: Int? = null,
    val title: String,
    val uniqueEpisodesWatched: Int = 0,
    val totalWatchTimeMs: Long = 0L,
    val lastWatchedAtMs: Long = 0L,
    val lastWatchedEpisodeId: String? = null,
    val addedAtMs: Long? = null,
    val watchlistStatus: LibraryStatus? = null,
    val isCompleted: Boolean = false
)

data class ViewingStats(
    val uniqueEpisodesWatched: Int = 0,
    val completedAnimeCount: Int = 0,
    val currentlyWatchingCount: Int = 0,
    val totalWatchTimeMs: Long = 0L,
    val lastPlaybackActivityMs: Long = 0L,
    val perAnime: Map<String, AnimeViewingStats> = emptyMap()
)
