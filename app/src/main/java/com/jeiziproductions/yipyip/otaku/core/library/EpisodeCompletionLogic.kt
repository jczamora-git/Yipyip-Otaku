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

    /**
     * Resolves the freshest progress entry for a logical episode across streaming sources
     * and Subbed/Dubbed variants using canonical AniList + season + episode identity.
     * Unnumbered specials/OVAs match strictly by episodeId to avoid false merges.
     */
    fun resolveCanonicalProgress(
        episodeId: String,
        animeKey: String,
        season: Int?,
        episodeNumber: Float?,
        progressMap: Map<String, EpisodeProgressEntry>,
        resolveAniListId: (String) -> Int? = { null }
    ): EpisodeProgressEntry? {
        val targetKey = canonicalEpisodeKey(
            animeKey = animeKey,
            season = season,
            episodeNumber = episodeNumber,
            episodeId = episodeId
        )
        var best: EpisodeProgressEntry? = progressMap[episodeId]
        // Only search across providers/variants when episode has a reliable positive number.
        if (episodeNumber == null || episodeNumber <= 0f) {
            return best
        }
        for (entry in progressMap.values) {
            val aid = entry.anilistId ?: resolveAniListId(entry.animeId)
            val entryAnimeKey = canonicalAnimeKey(aid, entry.sourceId, entry.animeId)
            if (entryAnimeKey != animeKey) continue
            val entryKey = canonicalEpisodeKey(
                animeKey = entryAnimeKey,
                season = entry.season,
                episodeNumber = entry.episodeNumber,
                episodeId = entry.episodeId
            )
            if (entryKey != targetKey) continue
            if (best == null || entry.updatedAtMs > best.updatedAtMs) {
                best = entry
            }
        }
        return best
    }

    /**
     * Computes a safe resume position (ms) from a canonical progress entry.
     * Returns 0 when completed or invalid. When durations differ across providers,
     * maps proportionally only when both durations are positive and clamps safely.
     */
    fun resolveSafeResumePositionMs(
        entry: EpisodeProgressEntry?,
        targetDurationMs: Long? = null
    ): Long {
        if (entry == null || entry.isCompleted) return 0L
        val pos = entry.positionMs.coerceAtLeast(0L)
        if (pos == 0L) return 0L
        val srcDur = entry.durationMs
        if (targetDurationMs == null || targetDurationMs <= 0L) return pos
        return if (srcDur > 0L && kotlin.math.abs(targetDurationMs - srcDur) > 5_000L) {
            val fraction = (pos.toDouble() / srcDur.toDouble()).coerceIn(0.0, 0.99)
            (fraction * targetDurationMs.toDouble()).toLong().coerceIn(0L, targetDurationMs)
        } else {
            pos.coerceIn(0L, targetDurationMs)
        }
    }

    /**
     * Selects the preferred Subbed/Dubbed option from a provider's available labels,
     * falling back gracefully to the first available option when unavailable.
     */
    fun resolvePreferredDubOption(
        availableOptions: List<String>,
        preferred: PreferredAnimeVersion
    ): String? {
        if (availableOptions.isEmpty()) return null
        val match = when (preferred) {
            PreferredAnimeVersion.SUBBED -> availableOptions.firstOrNull {
                val n = it.trim().lowercase(Locale.US)
                n.contains("sub") || n == "raw" || n == "jp" || n == "japanese"
            }
            PreferredAnimeVersion.DUBBED -> availableOptions.firstOrNull {
                val n = it.trim().lowercase(Locale.US)
                n.contains("dub")
            }
        }
        return match ?: availableOptions.firstOrNull()
    }

    /**
     * Deduplicates watch history into one representative card per canonical anime identity
     * (preferring verified AniList IDs, falling back to `source:$sourceId:$animeId`).
     *
     * Picks the entry with the highest [WatchHistoryEntry.updatedAtMs] so the latest valid
     * playback activity drives both subtitle and recent ordering. Preserves missing metadata
     * (such as `anilistId` or `thumbnailUrl`) from other entries in the same canonical group.
     * Never merges entries whose identity is uncertain.
     */
    fun deduplicateWatchHistory(
        entries: List<WatchHistoryEntry>,
        resolveAniListId: (String) -> Int? = { null }
    ): List<WatchHistoryEntry> {
        if (entries.size <= 1) return entries
        val grouped = LinkedHashMap<String, MutableList<WatchHistoryEntry>>()
        entries.forEach { entry ->
            val aid = entry.anilistId?.takeIf { it > 0 } ?: resolveAniListId(entry.animeId)?.takeIf { it > 0 }
            val key = canonicalAnimeKey(aid, entry.sourceId, entry.animeId)
            grouped.getOrPut(key) { mutableListOf() }.add(entry)
        }
        return grouped.values.map { group ->
            val latest = group.maxWithOrNull(
                compareBy<WatchHistoryEntry> { it.lastWatchedAtMs }
                    .thenBy { it.updatedAtMs }
            ) ?: group.first()
            val maxLastWatched = group.maxOf { it.lastWatchedAtMs }
            val mergedAniListId = latest.anilistId?.takeIf { it > 0 }
                ?: group.firstNotNullOfOrNull { it.anilistId?.takeIf { id -> id > 0 } }
                ?: resolveAniListId(latest.animeId)?.takeIf { it > 0 }
            val mergedThumb = latest.thumbnailUrl ?: group.firstNotNullOfOrNull { it.thumbnailUrl }
            if (mergedAniListId == latest.anilistId &&
                mergedThumb == latest.thumbnailUrl &&
                maxLastWatched == latest.lastWatchedAtMs
            ) {
                latest
            } else {
                latest.copy(
                    anilistId = mergedAniListId,
                    thumbnailUrl = mergedThumb,
                    lastWatchedAtMs = maxLastWatched
                )
            }
        }.sortedWith(
            compareByDescending<WatchHistoryEntry> { it.lastWatchedAtMs }
                .thenByDescending { it.updatedAtMs }
                .thenBy {
                    val aid = it.anilistId?.takeIf { id -> id > 0 } ?: resolveAniListId(it.animeId)?.takeIf { id -> id > 0 }
                    canonicalAnimeKey(aid, it.sourceId, it.animeId)
                }
        )
    }

    /**
     * Deduplicates saved anime entries into one canonical representation per anime identity.
     * Preserves favorites, verified AniList IDs, thumbnails, media types, and explicit MANUAL
     * watchlist status overrides when reconciling older source-specific duplicates.
     * Never merges entries whose identity is uncertain.
     */
    fun deduplicateSavedAnime(
        entries: List<SavedAnimeEntry>,
        resolveAniListId: (String) -> Int? = { null }
    ): List<SavedAnimeEntry> {
        if (entries.size <= 1) return entries
        val grouped = LinkedHashMap<String, MutableList<SavedAnimeEntry>>()
        entries.forEach { entry ->
            val aid = entry.anilistId?.takeIf { it > 0 } ?: resolveAniListId(entry.id)?.takeIf { it > 0 }
            val key = canonicalAnimeKey(aid, entry.sourceId, entry.id)
            grouped.getOrPut(key) { mutableListOf() }.add(entry)
        }
        return grouped.values.map { group ->
            if (group.size == 1) {
                val single = group.first()
                val aid = single.anilistId?.takeIf { it > 0 } ?: resolveAniListId(single.id)?.takeIf { it > 0 }
                if (aid != single.anilistId) single.copy(anilistId = aid) else single
            } else {
                val primary = group.maxByOrNull { it.addedAtMs } ?: group.first()
                val manualOverride = group.firstOrNull { it.statusMode == WatchlistStatusMode.MANUAL && it.status != null }
                val mergedAniListId = primary.anilistId?.takeIf { it > 0 }
                    ?: group.firstNotNullOfOrNull { it.anilistId?.takeIf { id -> id > 0 } }
                    ?: resolveAniListId(primary.id)?.takeIf { it > 0 }
                primary.copy(
                    title = primary.title.ifBlank { group.firstOrNull { it.title.isNotBlank() }?.title ?: "Untitled" },
                    thumbnailUrl = primary.thumbnailUrl ?: group.firstNotNullOfOrNull { it.thumbnailUrl },
                    mediaType = primary.mediaType ?: group.firstNotNullOfOrNull { it.mediaType },
                    status = manualOverride?.status ?: primary.status ?: group.firstNotNullOfOrNull { it.status },
                    statusMode = manualOverride?.statusMode ?: primary.statusMode,
                    isFavorite = group.any { it.isFavorite },
                    anilistId = mergedAniListId
                )
            }
        }
    }
}

enum class PreferredAnimeVersion(val label: String) {
    SUBBED("Subbed"),
    DUBBED("Dubbed");

    companion object {
        fun fromNameOrDefault(raw: String?): PreferredAnimeVersion =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: SUBBED
    }
}
