package com.jeiziproductions.yipyip.otaku.core.recommendations

import com.jeiziproductions.yipyip.otaku.core.anilist.AniListMedia
import com.jeiziproductions.yipyip.otaku.core.library.LibraryStatus
import com.jeiziproductions.yipyip.otaku.core.library.SavedAnimeEntry
import com.jeiziproductions.yipyip.otaku.core.library.ViewingStats
import java.util.Locale
import kotlin.math.ln

/**
 * Deterministic, local-first recommendation engine.
 * - Uses only local viewing history, library entries, explicit feedback, and public AniList metadata.
 * - Never assumes 1 watched episode means loving an entire genre.
 * - Never treats unfinished anime as disliked.
 * - Excludes completed anime, explicitly rejected titles, and duplicates while preserving distinct seasons.
 */
object RecommendationEngine {

    private const val MAX_FOR_YOU_ITEMS = 20
    private const val MAX_ITEMS_PER_ANCHOR = 12

    fun hasSufficientViewingActivity(
        stats: ViewingStats,
        savedAnime: List<SavedAnimeEntry>,
        interested: Collection<RecommendationSnapshot>
    ): Boolean {
        if (stats.completedAnimeCount >= 1) return true
        if (stats.uniqueEpisodesWatched >= 2) return true
        if (savedAnime.any { it.isFavorite || it.status == LibraryStatus.WATCHING || it.status == LibraryStatus.COMPLETED }) {
            return true
        }
        return interested.size >= 2
    }

    fun generate(
        candidatePool: List<AniListMedia>,
        savedAnime: List<SavedAnimeEntry>,
        stats: ViewingStats,
        interested: Map<Int, RecommendationSnapshot>,
        rejected: Map<Int, RecommendationSnapshot>,
        knownMediaById: Map<Int, AniListMedia> = emptyMap(),
        personalizedEnabled: Boolean = true,
        hiddenGroupSourceIds: Set<Int> = emptySet()
    ): RecommendationFeed {
        if (!personalizedEnabled) {
            return RecommendationFeed(hasSufficientActivity = false)
        }
        val sufficient = hasSufficientViewingActivity(stats, savedAnime, interested.values)
        if (!sufficient) {
            return RecommendationFeed(hasSufficientActivity = false)
        }

        val mediaIndex = HashMap<Int, AniListMedia>(candidatePool.size + knownMediaById.size)
        knownMediaById.forEach { (id, m) -> mediaIndex[id] = m }
        candidatePool.forEach { m ->
            val prev = mediaIndex[m.id]
            if (prev == null || m.recommendations.size > prev.recommendations.size || m.genres.size > prev.genres.size) {
                mediaIndex[m.id] = m
            }
        }

        // Track exclusions: completed & explicitly rejected titles (by AniList ID + normalized season-aware title)
        val completedIds = HashSet<Int>()
        val completedTitles = HashSet<String>()
        val watchingOrSavedIds = HashSet<Int>()
        savedAnime.forEach { entry ->
            when (entry.status) {
                LibraryStatus.COMPLETED -> {
                    entry.anilistId?.takeIf { it > 0 }?.let { completedIds += it }
                    completedTitles += normalizeDistinctSeasonKey(entry.title)
                }
                LibraryStatus.DROPPED -> {
                    // Respect dropped entries by excluding them from proactive recs
                    entry.anilistId?.takeIf { it > 0 }?.let { completedIds += it }
                }
                else -> {
                    entry.anilistId?.takeIf { it > 0 }?.let { watchingOrSavedIds += it }
                }
            }
        }
        stats.perAnime.values.forEach { s ->
            if (s.isCompleted) {
                s.anilistId?.takeIf { it > 0 }?.let { completedIds += it }
                completedTitles += normalizeDistinctSeasonKey(s.title)
            }
        }
        val rejectedIds = rejected.keys

        // Build genre & community recommendation affinities with restrained weights
        val genreAffinity = HashMap<String, Double>()
        val communityBoost = HashMap<Int, Pair<Double, String>>()

        fun addGenres(genres: List<String>, weight: Double) {
            if (weight == 0.0 || genres.isEmpty()) return
            for (g in genres) {
                val key = g.trim()
                if (key.isNotEmpty()) {
                    genreAffinity[key] = (genreAffinity[key] ?: 0.0) + weight
                }
            }
        }

        fun addCommunityRecs(media: AniListMedia, weight: Double) {
            if (weight <= 0.0) return
            val sourceTitle = media.displayTitle
            media.recommendations.forEach { rec ->
                if (rec.id > 0 && rec.id != media.id) {
                    val prev = communityBoost[rec.id]
                    val nextWeight = (prev?.first ?: 0.0) + weight
                    val reason = prev?.second ?: "Because you watched $sourceTitle"
                    communityBoost[rec.id] = nextWeight to reason
                    if (rec.id !in mediaIndex) {
                        mediaIndex[rec.id] = rec
                    }
                }
            }
        }

        // 1. Saved library signals (favorites, completed, watching, plan to watch)
        savedAnime.forEach { entry ->
            val aid = entry.anilistId ?: return@forEach
            val media = mediaIndex[aid] ?: return@forEach
            val animeKey = "anilist:$aid"
            val epsWatched = stats.perAnime[animeKey]?.uniqueEpisodesWatched ?: 0
            // One episode alone gives a gentle nudge; multiple episodes/completed/favorite carry more weight
            val episodeFactor = if (epsWatched >= 2) ln(epsWatched.toDouble() + 1.0) * 0.6 else 0.0
            val baseWeight = when {
                entry.isFavorite -> 2.4
                entry.status == LibraryStatus.COMPLETED -> 2.0
                entry.status == LibraryStatus.WATCHING && epsWatched >= 2 -> 1.1 + episodeFactor
                entry.status == LibraryStatus.WATCHING -> 0.45
                entry.status == LibraryStatus.PLAN_TO_WATCH -> 0.35
                else -> 0.0 // ON_HOLD / DROPPED / unfinished do not imply dislike
            }
            if (baseWeight > 0.0) {
                addGenres(media.genres, baseWeight)
                if (entry.isFavorite || entry.status == LibraryStatus.COMPLETED || epsWatched >= 3) {
                    addCommunityRecs(media, baseWeight * 1.4)
                }
            }
        }

        // 2. Viewing stats not already represented by savedAnime
        val savedAniListIds = savedAnime.mapNotNull { it.anilistId }.toSet()
        stats.perAnime.values.forEach { s ->
            val aid = s.anilistId ?: return@forEach
            if (aid in savedAniListIds) return@forEach
            val media = mediaIndex[aid] ?: return@forEach
            val weight = when {
                s.isCompleted -> 1.8
                s.uniqueEpisodesWatched >= 3 -> 1.2 + ln(s.uniqueEpisodesWatched.toDouble()) * 0.5
                s.uniqueEpisodesWatched == 2 -> 0.85
                s.uniqueEpisodesWatched == 1 -> 0.25 // Restraint: 1 episode != genre love
                else -> 0.0
            }
            if (weight > 0.0) {
                addGenres(media.genres, weight)
                if (s.isCompleted || s.uniqueEpisodesWatched >= 3) {
                    addCommunityRecs(media, weight * 1.25)
                }
            }
        }

        // 3. Explicit Interested feedback
        interested.values.forEach { snap ->
            addGenres(snap.genres, 1.5)
            mediaIndex[snap.anilistId]?.let { m ->
                addCommunityRecs(m, 2.0)
            }
        }

        // 4. Mild dampening for genres on explicitly rejected ("Not for me") titles
        rejected.values.forEach { snap ->
            addGenres(snap.genres, -0.35)
        }

        val topPositiveGenres = genreAffinity.entries
            .filter { it.value > 0.2 }
            .sortedByDescending { it.value }
            .map { it.key }
            .toSet()

        // Score deduplicated candidate pool
        val seenKeys = HashSet<String>()
        val scoredForYou = ArrayList<RecommendationItem>()

        for (media in mediaIndex.values) {
            if (media.id <= 0 || media.isAdult) continue
            if (media.id in completedIds || media.id in rejectedIds || media.id in watchingOrSavedIds) continue
            val seasonKey = normalizeDistinctSeasonKey(media.displayTitle)
            if (seasonKey in completedTitles) continue
            if (!seenKeys.add("id:${media.id}") || !seenKeys.add("title:$seasonKey")) continue

            val genreScore = media.genres.sumOf { (genreAffinity[it] ?: 0.0).coerceIn(-0.8, 3.0) }
            val comm = communityBoost[media.id]
            val commScore = comm?.first ?: 0.0
            val qualityBonus = ((media.averageScore ?: 0) / 100.0) * 0.9
            val interestedSelfBonus = if (media.id in interested) 0.4 else 0.0
            val totalScore = genreScore + commScore + qualityBonus + interestedSelfBonus

            if (totalScore <= 0.15) continue

            val matchedGenres = media.genres.filter { it in topPositiveGenres }.take(2)
            val reason = when {
                comm != null -> comm.second
                matchedGenres.isNotEmpty() -> "Matches your ${matchedGenres.joinToString(" & ")} taste"
                media.averageScore != null && media.averageScore >= 82 -> "Highly rated pick for you"
                else -> "Based on your recent activity"
            }

            scoredForYou += RecommendationItem(
                media = media,
                score = totalScore,
                reason = reason
            )
        }

        val forYou = scoredForYou
            .sortedWith(
                compareByDescending<RecommendationItem> { it.score }
                    .thenByDescending { it.media.averageScore ?: 0 }
                    .thenBy { it.media.id }
            )
            .take(MAX_FOR_YOU_ITEMS)

        // Build "Because You Watched <Title>" contextual groups (no permanent cap; UI paginates lazily)
        val anchors = buildAnchors(savedAnime, stats, mediaIndex)
            .filter { it.anilistId !in hiddenGroupSourceIds }
        val becauseGroups = ArrayList<BecauseYouWatchedGroup>()
        val usedAcrossGroups = HashMap<Int, Int>()
        for (anchor in anchors) {
            val anchorMedia = mediaIndex[anchor.anilistId] ?: continue
            val anchorGenres = anchorMedia.genres.toSet()
            val anchorCommIds = anchorMedia.recommendations.map { it.id }.toSet()
            val groupSeen = HashSet<String>()

            val groupItems = buildList {
                // Prioritize AniList community recs for this anchor first
                anchorMedia.recommendations.forEach { rec ->
                    if (rec.id <= 0 || rec.id == anchorMedia.id || rec.isAdult) return@forEach
                    if (rec.id in completedIds || rec.id in rejectedIds || rec.id in watchingOrSavedIds) return@forEach
                    val sk = normalizeDistinctSeasonKey(rec.displayTitle)
                    if (sk in completedTitles || !groupSeen.add("id:${rec.id}") || !groupSeen.add("title:$sk")) return@forEach
                    add(
                        RecommendationItem(
                            media = rec,
                            score = 10.0 + ((rec.averageScore ?: 0) / 100.0),
                            reason = "Similar to ${anchor.title}",
                            anchorTitle = anchor.title
                        )
                    )
                }

                // Supplement with high-overlap genre matches from cached pool, preferring less-repeated picks
                if (size < MAX_ITEMS_PER_ANCHOR && anchorGenres.isNotEmpty()) {
                    mediaIndex.values
                        .filter { cand ->
                            cand.id > 0 &&
                                cand.id != anchorMedia.id &&
                                !cand.isAdult &&
                                cand.id !in completedIds &&
                                cand.id !in rejectedIds &&
                                cand.id !in watchingOrSavedIds &&
                                cand.id !in anchorCommIds
                        }
                        .mapNotNull { cand ->
                            val overlap = cand.genres.intersect(anchorGenres)
                            if (overlap.size < 2 && !(anchorGenres.size == 1 && overlap.size == 1)) return@mapNotNull null
                            val sk = normalizeDistinctSeasonKey(cand.displayTitle)
                            if (sk in completedTitles) return@mapNotNull null
                            Triple(cand, overlap.size, overlap.take(2).joinToString(" & "))
                        }
                        .sortedWith(
                            compareBy<Triple<AniListMedia, Int, String>> { usedAcrossGroups[it.first.id] ?: 0 }
                                .thenByDescending { it.second }
                                .thenByDescending { it.first.averageScore ?: 0 }
                                .thenBy { it.first.id }
                        )
                        .forEach { (cand, overlapCount, label) ->
                            if (size >= MAX_ITEMS_PER_ANCHOR) return@forEach
                            val sk = normalizeDistinctSeasonKey(cand.displayTitle)
                            if (!groupSeen.add("id:${cand.id}") || !groupSeen.add("title:$sk")) return@forEach
                            add(
                                RecommendationItem(
                                    media = cand,
                                    score = overlapCount.toDouble() + ((cand.averageScore ?: 0) / 100.0),
                                    reason = "Shares $label with ${anchor.title}",
                                    anchorTitle = anchor.title
                                )
                            )
                        }
                }
            }.take(MAX_ITEMS_PER_ANCHOR)

            if (groupItems.isNotEmpty()) {
                groupItems.forEach { item ->
                    usedAcrossGroups[item.media.id] = (usedAcrossGroups[item.media.id] ?: 0) + 1
                }
                becauseGroups += BecauseYouWatchedGroup(
                    anchorAniListId = anchor.anilistId,
                    anchorTitle = anchor.title,
                    items = groupItems,
                    anchorCoverImageUrl = anchorMedia.coverImageUrl
                )
            }
        }

        return RecommendationFeed(
            forYou = forYou,
            becauseYouWatched = becauseGroups,
            hasSufficientActivity = true
        )
    }

    private data class AnchorCandidate(
        val anilistId: Int,
        val title: String,
        val weight: Double,
        val recencyMs: Long
    )

    private fun buildAnchors(
        savedAnime: List<SavedAnimeEntry>,
        stats: ViewingStats,
        mediaIndex: Map<Int, AniListMedia>
    ): List<AnchorCandidate> {
        val map = LinkedHashMap<Int, AnchorCandidate>()
        savedAnime.forEach { entry ->
            val aid = entry.anilistId ?: return@forEach
            if (aid !in mediaIndex) return@forEach
            val s = stats.perAnime["anilist:$aid"]
            val eps = s?.uniqueEpisodesWatched ?: 0
            val eligible = entry.isFavorite || entry.status == LibraryStatus.COMPLETED || eps >= 2
            if (!eligible) return@forEach
            val weight = (if (entry.isFavorite) 3.0 else 0.0) +
                (if (entry.status == LibraryStatus.COMPLETED) 2.5 else 0.0) +
                (eps.coerceAtMost(24) * 0.15)
            map[aid] = AnchorCandidate(
                anilistId = aid,
                title = mediaIndex[aid]?.displayTitle ?: entry.title,
                weight = weight,
                recencyMs = s?.lastWatchedAtMs ?: entry.addedAtMs
            )
        }
        stats.perAnime.values.forEach { s ->
            val aid = s.anilistId ?: return@forEach
            if (aid in map || aid !in mediaIndex) return@forEach
            if (s.isCompleted || s.uniqueEpisodesWatched >= 2) {
                map[aid] = AnchorCandidate(
                    anilistId = aid,
                    title = mediaIndex[aid]?.displayTitle ?: s.title,
                    weight = (if (s.isCompleted) 2.5 else 0.0) + (s.uniqueEpisodesWatched.coerceAtMost(24) * 0.15),
                    recencyMs = s.lastWatchedAtMs
                )
            }
        }
        return map.values
            .sortedWith(
                compareByDescending<AnchorCandidate> { it.weight }
                    .thenByDescending { it.recencyMs }
            )
    }

    /**
     * Normalizes a title for duplicate suppression while explicitly preserving season/part
     * markers so Season 2 and Season 1 remain distinguishable.
     */
    fun normalizeDistinctSeasonKey(raw: String): String {
        val lower = raw.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return lower
    }
}
