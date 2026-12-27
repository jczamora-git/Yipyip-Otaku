# Changelog

All notable changes to **Yipyip Otaku** (`com.jeiziproductions.yipyip.otaku`) are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project uses [Semantic Versioning](https://semver.org/spec/v2.0.0.html) (`vMAJOR.MINOR.PATCH`).

## [1.2.0] - 2026-12-27

**Library & Playback Experience Update**

### Added
- **Custom Library Collections**: Create personalized anime collections with custom names and optional descriptions, rename and delete collections with confirmation, view derived anime poster artwork and collection covers, and add or remove anime across multiple collections independently from watchlist status.
- **Unified Add to Library**: Combined `Add to List` and `Add to Collection` into a single `Add to Library` / `Manage Library` action and bottom sheet with separate `WATCHLIST STATUS` and `CUSTOM COLLECTIONS` sections, allowing anime to belong to collections without requiring a watchlist status.
- **Smart Auto Watch Status**: Added `Auto (Recommended)` mode that automatically sets `Watching` on meaningful playback progress, marks confirmed finished seasons as `Completed` when all unique canonical episodes are watched, recalculates on manual `Mark Watched` / `Mark Unwatched`, respects manual status overrides, and avoids premature `Completed` status for ongoing seasons.
- **Preferred Anime Version**: Set `Subbed` as the default anime viewing version and added a searchable `Preferred Anime Version` (`Subbed` / `Dubbed`) setting in App Settings while preserving manual Watch page switching and graceful fallback.
- **Up Next Status Indicators**: Added clear watched checkmarks, in-progress bars from saved progress, and immediate loading state feedback in the player's Up Next panel.

### Changed
- **Centralized Episode Tracking**: Synchronized canonical watched status and safe resume progress across compatible CloudStream providers and Subbed/Dubbed versions, avoided duplicate episode counting, and refreshed Watch page progress indicators reliably.
- **Up Next Episode Switching**: Immediately stops the previous video when selecting another episode, shows a dedicated loading state while resolving the new stream (with retry on failure), synchronizes indicators with centralized episode tracking, and preserves watched state alongside the currently playing highlight.
- **Home Customization**: Improved Edit Home drag-and-drop reordering, item positioning, animations, and stability while preserving section visibility controls (hide/restore), persisted ordering, and `Reset to Default` confirmation.
- **Library Organization**: Added `My Collections` to the existing Library screen while preserving all existing categories, watch history, and local library records.

### Fixed
- Fixed Edit Home drag-and-drop jumping, overlapping cards, gesture conflicts, and inconsistent spacing.
- Fixed inconsistent episode watched indicators after switching streaming sources.
- Fixed playback progress inconsistencies between compatible sources and Subbed/Dubbed versions.
- Fixed previous episode audio/video continuing while the next episode loads, missing transition feedback, stale results during rapid episode switching, and potential misattribution of playback progress during episode changes.
- Fixed missing or inconsistent watched indicators in the Up Next panel.
- Fixed overlapping simultaneous subtitles by preserving explicit cue positioning and stacking unpositioned cues vertically.
- Improved player orientation restoration when leaving fullscreen playback, keeping portrait restoration on phones and flexible orientation on tablets.
- Improved player lifecycle handling during navigation and background/foreground transitions.
- Fixed Android lint `ContextCastToActivity` error in `MainActivity.kt` by using `LocalActivity.current`.

## [1.1.0] - 2026-12-27

**Personalization & Experience Update**

### Added
- **Persistent extension auto-restore**: Previously approved and enabled CloudStream extensions restore automatically across app restarts while respecting manual unloads and trust approvals.
- **Automatic episode completion tracking**: Configurable completion thresholds (80% / 90% / 95%), canonical episode deduplication across sub/dub and alternate sources, actual watch-time tracking, and manual `Mark Watched` / `Mark Unwatched` overrides.
- **Viewing statistics and Data dashboard**: Local-first `Data` hub showing `Episodes Watched`, `Anime Completed`, `Currently Watching`, `Total Watch Time`, `Last Watched Episode`, `Recently Watched`, `Watching Activity`, `Watchlist Overview`, and permanent navigation entries.
- **Searchable App Settings**: Live ranked search across setting labels, descriptions, sections, and nested keywords, including all new recommendation, reminder, and onboarding settings.
- **Customizable Home section ordering**: Top-right **Edit Home** button with drag-and-drop sorting, persistence via stable section IDs, automatic accommodation of new sections, and `Reset to Default`.
- **Personalized anime recommendations**: Local-first `For You` and `Because You Watched` rails on Home and a permanent `Recommendations` page (`For You`, `Because...`, `Interested`) driven by viewing history, favorites, genres, and AniList community recommendations.
- **Recommendation feedback**: Overflow menu actions for `Interested`, reversible `Not for me`, and duplicate-safe `Save to Watchlist`, plus a Preferences sheet to restore hidden titles.
- **Surprise Recommendations**: Occasional idle-Home monochrome suggestion sheet with 7-day cooldown, once-per-session limit, neutral dismissal, and toggle in App Settings.
- **Smart Watchlist Reminders**: Permanent `Watchlist Reminders` page for inactive `Watching` and unstarted `Plan to Watch` entries with snooze (7 / 30 / 60 days), `Mark On Hold`, `Don't Remind Me`, configurable thresholds, and optional WorkManager weekly notifications (OFF by default).
- **First-launch onboarding & recommended extension setup**: Four-step monochrome walkthrough reusing the existing CloudStream extension manager with explicit approval before installing curated sources (`RaghavAnime`, `GoTaku`, `AniKotoAnime`, `AniChan`, `ReAnime`), per-extension progress, partial failure retry, and real installed vs. active counts.
- **What's New experience**: Version-gated, dismissible update highlights sheet shown once after qualifying version upgrades and accessible from App Settings.

### Changed
- **Redesigned Yipyip personal hub**: Preserves the monochrome Y hero branding and 4-tab floating dock with a compact 2×2 tile grid (`Extensions`, `Data`, `Update`, `About`) and full-width `App Settings` card.

### Fixed
- Fixed `OtakuLibraryStore.persistWatchHistory()` referencing `EpisodeProgressEntry`-only fields.
- Cleared transient onboarding install statuses after completion so real `Active` / `Installed` / `Failed` states are always shown.
- Updated `HomeSectionOrdering` round-trip test coverage for newly added `For You` and `Because You Watched` sections.

## [1.0.0] - Unreleased

First public stable release of **Yipyip Otaku**.

### Added
- Native Kotlin + Jetpack Compose AMOLED black monochrome UI and unified design system.
- Four-tab floating icon-only navigation dock (`Home`, `Search`, `Library`, `Yipyip`).
- **Yipyip Hub** (`Your Otaku.`) with quick access to My Library, Watch History, Extensions, App Settings, App Updates, Help & Guides, and About.
- **AniList Discovery**: Trending Now, Top Rated, Popular Anime, Recently Aired, Seasonal Anime, See All, Genres, and Airing Calendar.
- **Search** with live suggestions and local search history.
- **Local Library & Watch History** with favorites, status tracking, and Continue Watching.
- **CloudStream-compatible Extension Manager** with repository management, curated Recommended list, Installed/Available views, and explicit trust approval.
- **Source Matching & Recovery**: automatic AniList-to-source matching, manual match correction, alternate source switcher, and friendly error recovery cards.
- **Media3 Video Player**: HLS/DASH playback, server/quality grouping, audio tracks, playback speed, touch gestures, Skip Opening, and Up Next autoplay.
- **Subtitle Customization & Sync**: live preview, vertical position override, font size, bold/italic style, text colors, background opacity, edge styles, and subtitle timing offset (`-1s`, `-0.25s`, `+0.25s`, `+1s`, Reset).
- **In-App GitHub Releases Update Checker**: daily non-blocking checks, numeric semantic version comparison, APK checksum & signature verification, and user-approved installation.
- **About Yipyip Otaku** with build metadata, `Application ID`, GPL-3.0 notices, **Open-Source Licenses** bottom sheet, and hidden 7-tap Developer Mode.
- **Help & Guides**: Getting Started, Player Gestures, Extension Setup Guide, and Troubleshooting.
- GitHub Actions CI (`android-ci.yml`) and automated signed release workflow (`release.yml`).

### Fixed
- Real Media3 subtitle vertical positioning for cues with explicit line positions.
- Missing `com.google.gson` runtime dependency (`NoClassDefFoundError`) affecting certain CloudStream extensions.
- Accurate installed vs. active extension counts and lifecycle-safe loading/unloading.

### Notes
- Versioning convention: future releases follow `v1.0.1`, `v1.1.0`, `v1.2.0`, `v2.0.0`, with monotonically increasing `versionCode` in `app/build.gradle.kts`.
