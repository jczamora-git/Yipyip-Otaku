package com.jeiziproductions.yipyip.otaku.core.changelog

import com.jeiziproductions.yipyip.otaku.core.update.UpdateRepository

enum class ChangelogCategory(val label: String) {
    WHATS_NEW("What's New"),
    IMPROVEMENTS("Improvements"),
    FIXES("Fixes"),
    KNOWN_LIMITATIONS("Known Limitations")
}

data class ChangelogSection(
    val category: ChangelogCategory,
    val items: List<String>
)

data class ChangelogRelease(
    val version: String,
    val title: String? = null,
    val releaseDate: String? = null,
    val sections: List<ChangelogSection>
)

/**
 * Bundled offline-readable changelog synchronized with the repository's `CHANGELOG.md`.
 *
 * To add release notes for a future version (e.g. `1.3.2`):
 * 1. Add the verified entry to `CHANGELOG.md`.
 * 2. Prepend a matching [ChangelogRelease] to [RELEASES] below.
 * No UI files need to be modified.
 */
object AppChangelog {
    const val FULL_CHANGELOG_URL = "${UpdateRepository.REPOSITORY_URL}/blob/main/CHANGELOG.md"

    val RELEASES: List<ChangelogRelease> = listOf(
        ChangelogRelease(
            version = "1.4.0",
            title = "Discovery & Experience Update",
            releaseDate = "2026-12-31",
            sections = listOf(
                ChangelogSection(
                    category = ChangelogCategory.WHATS_NEW,
                    items = listOf(
                        "Discovery 2.1 Home sections: independent Genres and Calendar sections with compact Watchlist-style dropdowns, persisted selections, and 3-row horizontal carousels.",
                        "Auto-rotating single-card For You and This Season featured carousels advancing every 2 seconds with smooth horizontal slides and manual swipe support.",
                        "Library Watchlist long-press menu with Change Status, Remove from Watchlist, and Undo Snackbar without affecting Favorites, Collections, History, or Downloads.",
                        "Dedicated offline-readable What's New / Changelog bottom sheet on the App Version card, separate from Check Updates.",
                        "About Page 2.0 featuring a welcoming anime-lover introduction, 2x2 feature showcase bento cards, and Jeizi Productions signature.",
                        "Shared network error classifier, bounded retry/backoff for AniList, validated connectivity monitor, and slow-buffering player hint."
                    )
                ),
                ChangelogSection(
                    category = ChangelogCategory.IMPROVEMENTS,
                    items = listOf(
                        "Compact 16:9 landscape Continue Watching cards with authoritative lastWatchedAtMs recency updated only after 5 seconds of real playback.",
                        "Compact 56dp 1:1 square thumbnails and narrower 248dp columns across Recently Aired, Top Rated, Genres, and Calendar.",
                        "One-time Home layout migration placing Recently Aired after Continue Watching and replacing Explore with independent Genres and Calendar sections.",
                        "Narrow, 3-row below-anchor Genres and Calendar dropdowns with subtle scroll chevrons and selected-option visibility on open."
                    )
                ),
                ChangelogSection(
                    category = ChangelogCategory.FIXES,
                    items = listOf(
                        "Fixed featured carousel auto-rotation cancelling itself mid-animation by keying on manual drag state instead of isScrollInProgress.",
                        "Fixed oversized Genres and Calendar popups and upward Calendar placement.",
                        "Fixed Kotlin compilation issues across HomeScreen, YipyipScreen, LibraryScreen, and NetworkConnectivityMonitor."
                    )
                ),
                ChangelogSection(
                    category = ChangelogCategory.KNOWN_LIMITATIONS,
                    items = listOf(
                        "Offline Downloads remain Experimental / Beta; reliability varies by streaming source and media format.",
                        "AniSkip coverage and timestamp compatibility vary by crowdsourced entries and provider video duration."
                    )
                )
            )
        ),
        ChangelogRelease(
            version = "1.3.1",
            title = "Player Reliability & Experience Patch",
            releaseDate = "2026-12-30",
            sections = listOf(
                ChangelogSection(
                    category = ChangelogCategory.WHATS_NEW,
                    items = listOf(
                        "Contextual AniSkip OP/ED support with proportional seekbar markers, controls-independent Skip Opening / Skip Ending buttons, and expandable ANISKIP STATUS diagnostics.",
                        "ED-aware floating Up Next card using validated AniSkip ED timestamps or the independent max(93%, duration - 90s) fallback, with manual Play Next and dismiss.",
                        "Configurable Player Controls: Skip Button Position, Up Next Position, and Swap Side Buttons under App Settings -> Playback & Audio.",
                        "Watch History long-press removal with Undo Snackbar without affecting Watchlist, Favorites, Pinned Anime, Collections, progress, or Downloads.",
                        "Share Cards Help & Guides section, sharing Quick Help entries, and a Sharing troubleshooting category."
                    )
                ),
                ChangelogSection(
                    category = ChangelogCategory.IMPROVEMENTS,
                    items = listOf(
                        "Unified Lock and Unlock onto the same side-center position and renamed the opposite side drawer button to Episode List.",
                        "Deterministic Continue Watching recency sorting so resuming an older anime reliably moves it to the front and persists across restarts.",
                        "Added AniList MAL ID (idMal) caching and fallback resolution for AniSkip lookups.",
                        "Conservative explicit episode-number parsing and 5-second duration bucket key for settling HLS durations."
                    )
                ),
                ChangelogSection(
                    category = ChangelogCategory.FIXES,
                    items = listOf(
                        "Fixed AniSkip v2 episodeLength parsing to read results[i].episodeLength instead of interval.episodeLength.",
                        "Fixed missing Up Next duration fallback caused by a stale LaunchedEffect(exoPlayer) closure.",
                        "Fixed missing title parameters on AboutGroupCard in the Share Cards Help & Guides screen.",
                        "Renamed the fixed-duration manual skip fallback to Skip 95s (Manual) so it is never confused with an AniSkip match."
                    )
                ),
                ChangelogSection(
                    category = ChangelogCategory.KNOWN_LIMITATIONS,
                    items = listOf(
                        "AniSkip coverage and timestamp compatibility vary by crowdsourced entries and provider video duration.",
                        "Offline Downloads remain Experimental / Beta; reliability varies by streaming source and media format."
                    )
                )
            )
        ),
        ChangelogRelease(
            version = "1.3.0",
            title = "Smart Streaming, Personalization & Sharing Update",
            releaseDate = "2026-12-30",
            sections = listOf(
                ChangelogSection(
                    category = ChangelogCategory.WHATS_NEW,
                    items = listOf(
                        "Yipyip Share Cards (Recommend This Anime & My Anime Shelf) with Story/Post formats, templates, Gallery save, and Sharesheet sharing.",
                        "Pinned Anime priority Home section with long-press Unpin from Home.",
                        "Continue Watching long-press dismissal with Undo and automatic restore on new playback.",
                        "Direct monochrome Favorites Heart button on Anime Details and simplified Manage Library sheet.",
                        "Watching Streak (5-minute daily threshold with yesterday grace period) in Data dashboard.",
                        "Advanced AniList Search filters, Shuffle / Surprise Me discovery, and multi-group Because You Watched browsing.",
                        "Automatic source selection, last working playback server memory, and optional skipped-update reminder notifications."
                    )
                ),
                ChangelogSection(
                    category = ChangelogCategory.IMPROVEMENTS,
                    items = listOf(
                        "Compact streaming source dropdown on Anime Details, stronger top vignette, and minimal AMOLED startup splash.",
                        "Motion System v2 tab transitions, sliding bottom-nav indicator, Yipyip Hub bento layout, and flattened App Settings.",
                        "Discovery-style Library layout with header Downloads count and Share shortcuts.",
                        "Default-enabled Volume Boost for fresh installs with a unified 0%-200% vertical volume indicator."
                    )
                ),
                ChangelogSection(
                    category = ChangelogCategory.FIXES,
                    items = listOf(
                        "Fixed duplicate anime entries using canonical anime identity across Home, Library, Watch History, and Data.",
                        "Fixed overlapping double rounded pill on the bottom navigation bar.",
                        "Fixed Edit Home drag index handling for fixed-priority Pinned Anime."
                    )
                ),
                ChangelogSection(
                    category = ChangelogCategory.KNOWN_LIMITATIONS,
                    items = listOf(
                        "Offline Downloads remain Experimental / Beta across streaming hosts and formats."
                    )
                )
            )
        ),
        ChangelogRelease(
            version = "1.2.0",
            title = "Library & Playback Experience Update",
            releaseDate = "2026-12-27",
            sections = listOf(
                ChangelogSection(
                    category = ChangelogCategory.WHATS_NEW,
                    items = listOf(
                        "Custom library collections with poster cover artwork and unified Add to Library / Manage Library sheet.",
                        "Smart Auto Watch Status mode that tracks Watching and Completed states automatically.",
                        "Preferred Anime Version setting (Subbed default / Dubbed).",
                        "Up Next panel watched checkmarks, in-progress bars, and immediate loading feedback."
                    )
                ),
                ChangelogSection(
                    category = ChangelogCategory.FIXES,
                    items = listOf(
                        "Fixed Edit Home drag-and-drop jumping and gesture conflicts.",
                        "Fixed inconsistent watched states across alternate providers and Subbed/Dubbed versions.",
                        "Fixed overlapping simultaneous subtitles and improved orientation restoration on exit."
                    )
                )
            )
        ),
        ChangelogRelease(
            version = "1.1.0",
            title = "Personalization & Experience Update",
            releaseDate = "2026-12-27",
            sections = listOf(
                ChangelogSection(
                    category = ChangelogCategory.WHATS_NEW,
                    items = listOf(
                        "Persistent extension auto-restore for approved and enabled sources.",
                        "Automatic episode completion tracking with configurable thresholds and manual overrides.",
                        "Local-first Viewing Statistics & Data dashboard and searchable App Settings.",
                        "Customizable Home section ordering, personalized recommendations, and smart watchlist reminders."
                    )
                )
            )
        )
    )

    fun normalizeVersion(raw: String): String {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
        return cleaned.substringBefore("-").substringBefore("+").trim()
    }

    fun resolveForVersion(
        installedVersion: String,
        releases: List<ChangelogRelease> = RELEASES
    ): ChangelogRelease? {
        val target = normalizeVersion(installedVersion)
        if (target.isBlank()) return null
        return releases.firstOrNull { normalizeVersion(it.version).equals(target, ignoreCase = true) }
    }

    fun visibleSections(release: ChangelogRelease): List<ChangelogSection> {
        val order = ChangelogCategory.entries
        return order.mapNotNull { cat ->
            val items = release.sections
                .filter { it.category == cat }
                .flatMap { it.items }
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            if (items.isEmpty()) null else ChangelogSection(cat, items)
        }
    }
}
