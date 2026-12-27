package com.jeiziproductions.yipyip.otaku.core.library

import java.util.Locale

/**
 * Management mode for a watchlist entry's status.
 * [AUTO] recalculates Watching/Completed/Plan to Watch from actual viewing progress.
 * [MANUAL] preserves the user's explicitly selected status and is never overridden by Auto.
 */
enum class WatchlistStatusMode {
    AUTO,
    MANUAL;

    companion object {
        /**
         * Backward-compatible default: existing v1.0/v1.1 entries without a stored
         * mode are treated as MANUAL so existing user selections are never overwritten.
         */
        fun fromNameOrDefault(raw: String?): WatchlistStatusMode =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: MANUAL
    }
}

/**
 * Pure, testable domain logic for Smart Auto Watchlist Status.
 */
object AutoStatusLogic {
    private const val MIN_MEANINGFUL_POSITION_MS = 10_000L
    private const val MIN_MEANINGFUL_FRACTION = 0.02

    /**
     * Returns true when playback progress represents real watching activity.
     * Merely opening the player at 0ms does not count.
     */
    fun isMeaningfulProgress(positionMs: Long, durationMs: Long): Boolean {
        if (positionMs >= MIN_MEANINGFUL_POSITION_MS) return true
        if (durationMs > 0L && positionMs > 0L) {
            return (positionMs.toDouble() / durationMs.toDouble()) >= MIN_MEANINGFUL_FRACTION
        }
        return false
    }

    /**
     * Returns true only when AniList confirms the specific anime season has finished airing.
     * Never returns true for RELEASING, NOT_YET_RELEASED, HIATUS, CANCELLED, or unknown status.
     */
    fun isSeasonFinishedAiring(aniListStatus: String?): Boolean {
        return aniListStatus?.trim()?.uppercase(Locale.US) == "FINISHED"
    }

    /**
     * Calculates the effective LibraryStatus for an entry managed in AUTO mode.
     * - Marks COMPLETED only when the season is confirmed finished and all known canonical
     *   season episodes are marked watched.
     * - Never guesses COMPLETED when episode count or airing status is unknown/ongoing.
     */
    fun calculateAutoStatus(
        hasMeaningfulProgress: Boolean,
        uniqueSeasonEpisodesWatched: Int,
        knownTotalEpisodes: Int?,
        isSeasonFinishedAiring: Boolean
    ): LibraryStatus {
        val seasonComplete = isSeasonFinishedAiring &&
            knownTotalEpisodes != null &&
            knownTotalEpisodes > 0 &&
            uniqueSeasonEpisodesWatched >= knownTotalEpisodes
        return when {
            seasonComplete -> LibraryStatus.COMPLETED
            uniqueSeasonEpisodesWatched > 0 || hasMeaningfulProgress -> LibraryStatus.WATCHING
            else -> LibraryStatus.PLAN_TO_WATCH
        }
    }

    /**
     * Counts unique canonical watched episodes for the target anime.
     * Deduplicates sub/dub variants and alternate streaming sources.
     * When [onlyNumberedEpisodes] is true, ignores unnumbered specials/trailers/extras so
     * they never inflate season completion counts.
     */
    fun countUniqueWatchedEpisodes(
        animeKey: String,
        progressEntries: Collection<EpisodeProgressEntry>,
        resolveAniListId: (String) -> Int? = { null },
        onlyNumberedEpisodes: Boolean = false
    ): Int {
        val seen = HashSet<String>()
        for (ep in progressEntries) {
            val aid = ep.anilistId ?: resolveAniListId(ep.animeId)
            val entryKey = EpisodeCompletionLogic.canonicalAnimeKey(aid, ep.sourceId, ep.animeId)
            if (entryKey != animeKey) continue
            if (!ep.isCompleted) continue
            if (onlyNumberedEpisodes && (ep.episodeNumber == null || ep.episodeNumber <= 0f)) continue
            val epKey = EpisodeCompletionLogic.canonicalEpisodeKey(
                animeKey = animeKey,
                season = ep.season,
                episodeNumber = ep.episodeNumber,
                episodeId = ep.episodeId
            )
            seen += epKey
        }
        return seen.size
    }

    fun hasAnyMeaningfulProgressForAnime(
        animeKey: String,
        progressEntries: Collection<EpisodeProgressEntry>,
        resolveAniListId: (String) -> Int? = { null }
    ): Boolean {
        for (ep in progressEntries) {
            val aid = ep.anilistId ?: resolveAniListId(ep.animeId)
            val entryKey = EpisodeCompletionLogic.canonicalAnimeKey(aid, ep.sourceId, ep.animeId)
            if (entryKey != animeKey) continue
            if (ep.isCompleted || isMeaningfulProgress(ep.positionMs, ep.durationMs)) {
                return true
            }
        }
        return false
    }
}
