package com.jeiziproductions.yipyip.otaku.core.recommendations

import com.jeiziproductions.yipyip.otaku.core.anilist.AniListMedia

/**
 * Lightweight local snapshot of an anime saved in the user's Interested collection
 * or rejected list so feedback remains browsable and reversible even offline.
 */
data class RecommendationSnapshot(
    val anilistId: Int,
    val title: String,
    val coverImageUrl: String? = null,
    val format: String? = null,
    val averageScore: Int? = null,
    val seasonYear: Int? = null,
    val genres: List<String> = emptyList(),
    val savedAtMs: Long = 0L
) {
    fun toAniListMedia(): AniListMedia = AniListMedia(
        id = anilistId,
        titleRomaji = title,
        titleEnglish = title,
        format = format,
        coverImageUrl = coverImageUrl,
        genres = genres,
        averageScore = averageScore,
        seasonYear = seasonYear
    )

    companion object {
        fun from(media: AniListMedia, nowMs: Long = System.currentTimeMillis()): RecommendationSnapshot =
            RecommendationSnapshot(
                anilistId = media.id,
                title = media.displayTitle,
                coverImageUrl = media.coverImageUrl,
                format = media.format,
                averageScore = media.averageScore,
                seasonYear = media.seasonYear,
                genres = media.genres,
                savedAtMs = nowMs
            )
    }
}

data class RecommendationItem(
    val media: AniListMedia,
    val score: Double,
    val reason: String,
    val anchorTitle: String? = null
)

data class BecauseYouWatchedGroup(
    val anchorAniListId: Int?,
    val anchorTitle: String,
    val items: List<RecommendationItem>,
    val anchorCoverImageUrl: String? = null
) {
    val heading: String get() = "Because You Watched $anchorTitle"

    fun toSnapshot(nowMs: Long = System.currentTimeMillis()): RecommendationSnapshot? {
        val id = anchorAniListId?.takeIf { it > 0 } ?: return null
        return RecommendationSnapshot(
            anilistId = id,
            title = anchorTitle,
            coverImageUrl = anchorCoverImageUrl,
            savedAtMs = nowMs
        )
    }
}

object BecauseYouWatchedPagination {
    const val INITIAL_PAGE_SIZE: Int = 4
    const val PAGE_STEP: Int = 4

    fun <T> slice(items: List<T>, visibleCount: Int): List<T> =
        if (visibleCount <= 0) emptyList() else items.take(visibleCount.coerceAtMost(items.size))
}

data class RecommendationPreferences(
    val personalizedEnabled: Boolean = true,
    val surpriseEnabled: Boolean = true,
    val lastSurpriseShownAtMs: Long = 0L
)

data class RecommendationFeed(
    val forYou: List<RecommendationItem> = emptyList(),
    val becauseYouWatched: List<BecauseYouWatchedGroup> = emptyList(),
    val hasSufficientActivity: Boolean = false
)

/**
 * Pure policy for deciding whether an automatic Surprise Recommendation sheet may appear.
 */
object SurpriseRecommendationPolicy {
    const val COOLDOWN_MS: Long = 7L * 24L * 60L * 60L * 1000L
    const val SHOW_PROBABILITY: Double = 0.20
    const val IDLE_DELAY_MS: Long = 4_000L

    fun isEligible(
        surpriseEnabled: Boolean,
        personalizedEnabled: Boolean,
        isFirstLaunch: Boolean,
        hasSufficientActivity: Boolean,
        shownThisSession: Boolean,
        lastShownAtMs: Long,
        nowMs: Long,
        isIdleOnHome: Boolean,
        hasActiveOverlayOrDialog: Boolean,
        isScrolling: Boolean,
        randomRoll: Double,
        hasCandidate: Boolean
    ): Boolean {
        if (!surpriseEnabled || !personalizedEnabled) return false
        if (isFirstLaunch) return false
        if (!hasSufficientActivity) return false
        if (shownThisSession) return false
        if (!isIdleOnHome || hasActiveOverlayOrDialog || isScrolling) return false
        if (!hasCandidate) return false
        if (lastShownAtMs > 0L && (nowMs - lastShownAtMs) < COOLDOWN_MS) return false
        return randomRoll >= 0.0 && randomRoll < SHOW_PROBABILITY
    }
}
