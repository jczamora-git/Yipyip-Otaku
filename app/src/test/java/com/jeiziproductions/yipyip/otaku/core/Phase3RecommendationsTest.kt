package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.anilist.AniListMedia
import com.jeiziproductions.yipyip.otaku.core.library.AnimeViewingStats
import com.jeiziproductions.yipyip.otaku.core.library.LibraryStatus
import com.jeiziproductions.yipyip.otaku.core.library.SavedAnimeEntry
import com.jeiziproductions.yipyip.otaku.core.library.ViewingStats
import com.jeiziproductions.yipyip.otaku.core.recommendations.BecauseYouWatchedPagination
import com.jeiziproductions.yipyip.otaku.core.recommendations.RecommendationEngine
import com.jeiziproductions.yipyip.otaku.core.recommendations.RecommendationPreferences
import com.jeiziproductions.yipyip.otaku.core.recommendations.RecommendationSnapshot
import com.jeiziproductions.yipyip.otaku.core.recommendations.SurpriseRecommendationPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase3RecommendationsTest {

    private fun media(
        id: Int,
        title: String,
        genres: List<String>,
        score: Int = 80,
        recs: List<AniListMedia> = emptyList()
    ) = AniListMedia(
        id = id,
        titleRomaji = title,
        titleEnglish = title,
        genres = genres,
        averageScore = score,
        recommendations = recs
    )

    private fun saved(
        anilistId: Int,
        title: String,
        status: LibraryStatus = LibraryStatus.COMPLETED,
        isFavorite: Boolean = false
    ) = SavedAnimeEntry(
        id = "anilist:$anilistId",
        url = "https://anilist.co/anime/$anilistId",
        title = title,
        sourceId = "anilist",
        sourceName = "AniList",
        addedAtMs = 1000L,
        status = status,
        isFavorite = isFavorite,
        anilistId = anilistId
    )

    @Test
    fun `empty history returns no personalized recommendations`() {
        val pool = listOf(media(1, "Frieren", listOf("Fantasy", "Adventure")))
        val feed = RecommendationEngine.generate(
            candidatePool = pool,
            savedAnime = emptyList(),
            stats = ViewingStats(),
            interested = emptyMap(),
            rejected = emptyMap()
        )
        assertFalse(feed.hasSufficientActivity)
        assertTrue(feed.forYou.isEmpty())
        assertTrue(feed.becauseYouWatched.isEmpty())
    }

    @Test
    fun `completed and community recommendations rank above unrelated titles`() {
        val communityPick = media(20, "Dungeon Meshi", listOf("Fantasy", "Adventure"), score = 86)
        val anchor = media(10, "Frieren", listOf("Fantasy", "Adventure"), score = 91, recs = listOf(communityPick))
        val unrelated = media(30, "Generic Sports", listOf("Sports"), score = 80)

        val stats = ViewingStats(
            uniqueEpisodesWatched = 12,
            completedAnimeCount = 1,
            perAnime = mapOf(
                "anilist:10" to AnimeViewingStats(
                    animeKey = "anilist:10",
                    anilistId = 10,
                    title = "Frieren",
                    uniqueEpisodesWatched = 12,
                    isCompleted = true,
                    watchlistStatus = LibraryStatus.COMPLETED
                )
            )
        )

        val feed = RecommendationEngine.generate(
            candidatePool = listOf(anchor, communityPick, unrelated),
            savedAnime = listOf(saved(10, "Frieren", LibraryStatus.COMPLETED, isFavorite = true)),
            stats = stats,
            interested = emptyMap(),
            rejected = emptyMap(),
            knownMediaById = mapOf(10 to anchor)
        )

        assertTrue(feed.hasSufficientActivity)
        assertEquals(20, feed.forYou.first().media.id)
        assertFalse(feed.forYou.any { it.media.id == 10 })
        assertTrue(feed.becauseYouWatched.any { it.heading == "Because You Watched Frieren" })
    }

    @Test
    fun `completed anime and rejected titles are excluded and reversal restores them`() {
        val completed = media(10, "Done Show", listOf("Action"))
        val candidate = media(20, "Next Action", listOf("Action"), score = 85)
        val stats = ViewingStats(uniqueEpisodesWatched = 5, completedAnimeCount = 1)

        val suppressed = RecommendationEngine.generate(
            candidatePool = listOf(completed, candidate),
            savedAnime = listOf(saved(10, "Done Show", LibraryStatus.COMPLETED)),
            stats = stats,
            interested = emptyMap(),
            rejected = mapOf(20 to RecommendationSnapshot.from(candidate))
        )
        assertFalse(suppressed.forYou.any { it.media.id == 10 })
        assertFalse(suppressed.forYou.any { it.media.id == 20 })

        val restored = RecommendationEngine.generate(
            candidatePool = listOf(completed, candidate),
            savedAnime = listOf(saved(10, "Done Show", LibraryStatus.COMPLETED)),
            stats = stats,
            interested = emptyMap(),
            rejected = emptyMap()
        )
        assertTrue(restored.forYou.any { it.media.id == 20 })
    }

    @Test
    fun `interested feedback boosts related genre picks without requiring library entry`() {
        val liked = media(100, "Mystery Hit", listOf("Mystery", "Thriller"), score = 85)
        val similar = media(101, "Mystery Twin", listOf("Mystery", "Thriller"), score = 84)
        val other = media(102, "Comedy Show", listOf("Comedy"), score = 84)

        val feed = RecommendationEngine.generate(
            candidatePool = listOf(similar, other),
            savedAnime = emptyList(),
            stats = ViewingStats(uniqueEpisodesWatched = 3),
            interested = mapOf(
                100 to RecommendationSnapshot.from(liked),
                103 to RecommendationSnapshot(anilistId = 103, title = "Seed", genres = listOf("Mystery"))
            ),
            rejected = emptyMap()
        )
        assertEquals(101, feed.forYou.first().media.id)
    }

    @Test
    fun `duplicate titles collapse while distinct seasons stay identifiable`() {
        val season1 = media(1, "Solo Leveling", listOf("Action"))
        val season1Dup = media(2, "Solo Leveling!", listOf("Action"))
        val season2 = media(3, "Solo Leveling Season 2", listOf("Action"))
        val anchor = media(9, "Anchor", listOf("Action"))

        val feed = RecommendationEngine.generate(
            candidatePool = listOf(anchor, season1, season1Dup, season2),
            savedAnime = listOf(saved(9, "Anchor", LibraryStatus.COMPLETED)),
            stats = ViewingStats(uniqueEpisodesWatched = 6, completedAnimeCount = 1),
            interested = emptyMap(),
            rejected = emptyMap()
        )
        val titles = feed.forYou.map { it.media.displayTitle }
        assertTrue(titles.contains("Solo Leveling"))
        assertTrue(titles.contains("Solo Leveling Season 2"))
        assertFalse(titles.contains("Solo Leveling!"))
    }

    @Test
    fun `surprise policy respects first launch cooldown session limit probability and idle state`() {
        val now = 100L * 24L * 60L * 60L * 1000L
        val eightDaysAgo = now - (8L * 24L * 60L * 60L * 1000L)
        val threeDaysAgo = now - (3L * 24L * 60L * 60L * 1000L)

        // Eligible
        assertTrue(
            SurpriseRecommendationPolicy.isEligible(
                surpriseEnabled = true,
                personalizedEnabled = true,
                isFirstLaunch = false,
                hasSufficientActivity = true,
                shownThisSession = false,
                lastShownAtMs = eightDaysAgo,
                nowMs = now,
                isIdleOnHome = true,
                hasActiveOverlayOrDialog = false,
                isScrolling = false,
                randomRoll = 0.12,
                hasCandidate = true
            )
        )
        // First launch blocked
        assertFalse(
            SurpriseRecommendationPolicy.isEligible(
                surpriseEnabled = true,
                personalizedEnabled = true,
                isFirstLaunch = true,
                hasSufficientActivity = true,
                shownThisSession = false,
                lastShownAtMs = 0L,
                nowMs = now,
                isIdleOnHome = true,
                hasActiveOverlayOrDialog = false,
                isScrolling = false,
                randomRoll = 0.05,
                hasCandidate = true
            )
        )
        // 7-day cooldown blocked
        assertFalse(
            SurpriseRecommendationPolicy.isEligible(
                surpriseEnabled = true,
                personalizedEnabled = true,
                isFirstLaunch = false,
                hasSufficientActivity = true,
                shownThisSession = false,
                lastShownAtMs = threeDaysAgo,
                nowMs = now,
                isIdleOnHome = true,
                hasActiveOverlayOrDialog = false,
                isScrolling = false,
                randomRoll = 0.05,
                hasCandidate = true
            )
        )
        // Probability roll >= 0.20 blocked
        assertFalse(
            SurpriseRecommendationPolicy.isEligible(
                surpriseEnabled = true,
                personalizedEnabled = true,
                isFirstLaunch = false,
                hasSufficientActivity = true,
                shownThisSession = false,
                lastShownAtMs = eightDaysAgo,
                nowMs = now,
                isIdleOnHome = true,
                hasActiveOverlayOrDialog = false,
                isScrolling = false,
                randomRoll = 0.25,
                hasCandidate = true
            )
        )
        // Scrolling blocked
        assertFalse(
            SurpriseRecommendationPolicy.isEligible(
                surpriseEnabled = true,
                personalizedEnabled = true,
                isFirstLaunch = false,
                hasSufficientActivity = true,
                shownThisSession = false,
                lastShownAtMs = eightDaysAgo,
                nowMs = now,
                isIdleOnHome = true,
                hasActiveOverlayOrDialog = false,
                isScrolling = true,
                randomRoll = 0.05,
                hasCandidate = true
            )
        )
    }

    @Test
    fun `recommendation preferences default to enabled with no prior surprise`() {
        val prefs = RecommendationPreferences()
        assertTrue(prefs.personalizedEnabled)
        assertTrue(prefs.surpriseEnabled)
        assertEquals(0L, prefs.lastSurpriseShownAtMs)
    }

    @Test
    fun `multiple eligible watched anchors generate more than three groups without permanent cap`() {
        val anchors = (1..5).map { idx ->
            media(idx, "Anchor $idx", listOf("Action", "Fantasy"), score = 80)
        }
        val candidates = (101..110).map { idx ->
            media(idx, "Candidate $idx", listOf("Action", "Fantasy"), score = 82)
        }
        val savedList = anchors.map { a -> saved(a.id, a.displayTitle, LibraryStatus.COMPLETED) }

        val feed = RecommendationEngine.generate(
            candidatePool = anchors + candidates,
            savedAnime = savedList,
            stats = ViewingStats(uniqueEpisodesWatched = 20, completedAnimeCount = 5),
            interested = emptyMap(),
            rejected = emptyMap()
        )
        assertEquals(5, feed.becauseYouWatched.size)
        val pagedInitial = BecauseYouWatchedPagination.slice(feed.becauseYouWatched, BecauseYouWatchedPagination.INITIAL_PAGE_SIZE)
        assertEquals(4, pagedInitial.size)
        val pagedNext = BecauseYouWatchedPagination.slice(feed.becauseYouWatched, BecauseYouWatchedPagination.INITIAL_PAGE_SIZE + BecauseYouWatchedPagination.PAGE_STEP)
        assertEquals(5, pagedNext.size)
    }

    @Test
    fun `hidden source group excludes only that anchor without hiding individual recs`() {
        val anchorA = media(1, "Anchor A", listOf("Action", "Adventure"))
        val anchorB = media(2, "Anchor B", listOf("Action", "Adventure"))
        val rec = media(201, "Shared Pick", listOf("Action", "Adventure"), score = 85)

        val feed = RecommendationEngine.generate(
            candidatePool = listOf(anchorA, anchorB, rec),
            savedAnime = listOf(
                saved(1, "Anchor A", LibraryStatus.COMPLETED),
                saved(2, "Anchor B", LibraryStatus.COMPLETED)
            ),
            stats = ViewingStats(uniqueEpisodesWatched = 10, completedAnimeCount = 2),
            interested = emptyMap(),
            rejected = emptyMap(),
            hiddenGroupSourceIds = setOf(1)
        )
        assertEquals(listOf(2), feed.becauseYouWatched.mapNotNull { it.anchorAniListId })
        assertTrue(feed.becauseYouWatched.first().items.any { it.media.id == 201 })
        assertTrue(feed.forYou.any { it.media.id == 201 })
    }

    @Test
    fun `disabling personalized recommendations returns empty feed`() {
        val anchor = media(1, "Anchor", listOf("Action"))
        val rec = media(101, "Pick", listOf("Action"), score = 85)

        val feed = RecommendationEngine.generate(
            candidatePool = listOf(anchor, rec),
            savedAnime = listOf(saved(1, "Anchor", LibraryStatus.COMPLETED)),
            stats = ViewingStats(uniqueEpisodesWatched = 12, completedAnimeCount = 1),
            interested = emptyMap(),
            rejected = emptyMap(),
            personalizedEnabled = false
        )
        assertFalse(feed.hasSufficientActivity)
        assertTrue(feed.forYou.isEmpty())
        assertTrue(feed.becauseYouWatched.isEmpty())
    }
}
