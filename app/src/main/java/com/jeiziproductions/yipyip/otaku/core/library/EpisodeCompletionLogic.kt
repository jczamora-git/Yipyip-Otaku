package com.jeiziproductions.yipyip.otaku.core.library

import java.util.Locale

/**
 * Pure, testable domain logic for automatic episode completion, canonical episode
 * deduplication (across sub/dub and alternate sources), and safe watch-time deltas.
 */
object EpisodeCompletionLogic {
    const val DEFAULT_THRESHOLD_PERCENT = 90
    val SUPPORTED_THRESHOLDS: List<Int> = listOf(80, 90, 95)

    // Cap a single playback accumulation tick so backgrounding or sleep never inflates watch time.
    const val MAX_SINGLE_TICK_MS = 15_000L

    fun normalizeThresholdPercent(value: Int): Int {
        return when {
            value <= 80 -> 80
            value >= 95 -> 95
            else -> 90
        }
    }

    /**
     * Returns true when valid playback progress has reached [thresholdPercent].
     * Returns false if auto-mark is disabled or duration is missing/invalid.
     */
    fun shouldAutoMarkWatched(
        positionMs: Long,
        durationMs: Long,
        autoMarkEnabled: Boolean,
        thresholdPercent: Int = DEFAULT_THRESHOLD_PERCENT
    ): Boolean {
        if (!autoMarkEnabled) return false
        if (durationMs <= 0L || positionMs < 0L) return false
        val normalized = normalizeThresholdPercent(thresholdPercent)
        val fraction = positionMs.toDouble() / durationMs.toDouble()
        return fraction >= (normalized / 100.0)
    }

    /**
     * Resolves watched status without reverting previously watched episodes on backward
     * seek or rewatch. An explicit manual override always takes precedence.
     */
    fun resolveWatchedState(
        previouslyWatched: Boolean,
        manualOverride: Boolean?,
        autoMarkedNow: Boolean
    ): Boolean {
        if (manualOverride != null) return manualOverride
        return previouslyWatched || autoMarkedNow
    }

    /**
     * Primary anime identity prefers AniList media ID when safely available.
     */
    fun canonicalAnimeKey(
        anilistId: Int?,
        sourceId: String,
        animeId: String
    ): String {
        return if (anilistId != null && anilistId > 0) {
            "anilist:$anilistId"
        } else {
            "source:$sourceId:$animeId"
        }
    }

    /**
     * Canonical episode identity deduplicates sub/dub variants and alternate streaming
     * sources when season and episode number are known, without merging distinct seasons
     * or specials/unnumbered entries.
     */
    fun canonicalEpisodeKey(
        animeKey: String,
        season: Int?,
        episodeNumber: Float?,
        episodeId: String
    ): String {
        return if (episodeNumber != null && episodeNumber > 0f) {
            val formattedNum = if (episodeNumber % 1f == 0f) {
                episodeNumber.toInt().toString()
            } else {
                String.format(Locale.US, "%.1f", episodeNumber)
            }
            val seasonPart = season?.takeIf { it > 0 }?.let { "s$it" } ?: "s1"
            "$animeKey:$seasonPart:ep$formattedNum"
        } else {
            "$animeKey:id:$episodeId"
        }
    }

    /**
     * Computes actual elapsed playback time for a single tick.
     * Returns 0 when paused, buffering, seeking, or when timestamps are invalid.
     */
    fun computeValidWatchTimeDelta(
        lastTickMs: Long,
        nowMs: Long,
        isPlaying: Boolean,
        isBuffering: Boolean,
        isSeeking: Boolean
    ): Long {
        if (!isPlaying || isBuffering || isSeeking) return 0L
        if (lastTickMs <= 0L || nowMs <= lastTickMs) return 0L
        return (nowMs - lastTickMs).coerceAtMost(MAX_SINGLE_TICK_MS)
    }
}
