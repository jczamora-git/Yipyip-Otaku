# Changelog

All notable changes to **Yipyip Otaku** (`com.jeiziproductions.yipyip.otaku`) are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project uses [Semantic Versioning](https://semver.org/spec/v2.0.0.html) (`vMAJOR.MINOR.PATCH`).

## [1.4.0] - 2026-12-31

**Discovery & Experience Update**

### Added
- **Discovery 2.1 Editorial Home Sections:** Independent **Genres** and **Calendar** Home sections replacing the old Explore shortcut cards, each with a compact Watchlist-style dropdown, `See All` navigation preserving the active selection, local preference persistence, and a 3-row horizontally swipeable carousel.
- **Auto-Rotating Featured Carousels:** Shared `AutoRotatingFeaturedCarousel` (`HorizontalPager`) powering single-card **For You** and **This Season** sections with 2-second auto-advance, smooth `400ms` horizontal transitions, manual left/right swiping that resets the countdown, wraparound, and lifecycle/viewport visibility pausing.
- **Library Watchlist Long-Press Management:** Long-press any anime card in **Library → Watchlist** or **Watchlist → See All** to open a monochrome context menu with **Change Status** (all existing `LibraryStatus` options with checkmark indicator and manual override persistence) and **Remove from Watchlist** with an **Undo** Snackbar that restores the original status and mode without affecting Favorites, Pinned Anime, Collections, Watch History, progress, or Downloads.
- **App Version What's New / Changelog Sheet:** Tapping the **App Version** card in Yipyip Hub now opens a dedicated offline-readable monochrome **What's New** bottom sheet with a compact logo-left header, dynamic installed version, categorized release notes, `View Full Changelog` link, and fixed `Done` button. **Check Updates** remains an independent action.
- **About Page 2.0:** Welcoming anime-lover hero introduction (`Hi, anime lovers!`), free/local-first philosophy, 2×2 monochrome feature showcase bento cards with subtle Canvas motifs, editorial collection card, and `Made with love by Jeizi Productions.` signature while preserving all technical details, 7-tap Developer Mode unlock, GPL-3.0, GitHub link, and third-party attributions.
- **Shared Network Reliability Foundation:** Added `NetworkErrorClassifier` (12 error kinds distinguishing offline, timeout, connection loss, 403/404, 429 `Retry-After`, 5xx, and invalid JSON), bounded exponential-backoff `NetworkRetryPolicy` integrated into `AniListClient` (with stale cache fallback), lifecycle-safe `NetworkConnectivityMonitor` checking `NET_CAPABILITY_VALIDATED`, and progressive extended-buffering feedback (`Video is taking longer to load...`) in `OtakuPlayerScreen`.

### Improved
- **Compact Continue Watching Landscape Cards:** Resized to responsive `16:9` landscape cards (`190–215dp` wide) preferring banner artwork with safe `ContentScale.Crop` fallback, 2-line title cap, compact Resume button, thin progress bar, and preserved long-press removal + Undo.
- **Authoritative `lastWatchedAtMs` Recency:** Introduced persisted `lastWatchedAtMs` on `WatchHistoryEntry` updated only after 5 seconds of genuine active playback (never on opening, pausing, seeking, or server changes), with canonical deduplication across providers, dismissal restoration only on qualified playback, and one-time backward-compatible legacy migration.
- **Compact Three-Row Horizontal Lists:** Reduced **Recently Aired**, **Top Rated**, **Genres**, and **Calendar** thumbnails to crisp `56dp` `1:1` rounded squares (`60dp` min row height, `6dp` vertical gap, `248dp` column width) so more content and a wider next-column preview fit cleanly in the viewport.
- **Discovery Section Ordering & Migration:** One-time versioned Home layout migration placing **Recently Aired** directly after **Continue Watching** and replacing legacy `explore` slots in-place with independent **Genres** and **Calendar** sections while preserving custom ordering and hidden states.
- **Compact Below-Anchor Dropdowns:** Updated `Genres` and `Calendar` dropdowns to narrow (`148–188dp`), compact (`3` visible `48dp` rows) popups that prefer opening directly below their trigger pill, display subtle up/down scroll chevrons when more items exist, and reset stale scroll offsets so the selected option is always visible on open.

### Fixed
- **Fixed featured carousel auto-rotation stalling:** Keyed auto-rotation on manual user drag state (`interactionSource.collectIsDraggedAsState()`) instead of `pagerState.isScrollInProgress`, preventing programmatic `animateScrollToPage` transitions from cancelling themselves mid-flight.
- **Fixed dropdown overflow & upward flipping:** Replaced oversized unconstrained menus with bounded `Popup` positioning and tight row padding while keeping Library **Watchlist** and Settings dropdowns unchanged.
- **Fixed Kotlin compilation issues:** Fixed `OtakuErrorBanner` parameter names (`actionLabel` / `onAction`) in `HomeScreen.kt`, misplaced `onOpenChangelog` reference in `YipyipScreen.kt`'s `HubBentoCard`, missing `Spacer` import in `LibraryScreen.kt`, and nullable `ConnectivityManager?` receivers in `NetworkConnectivityMonitor.kt`.
- **Updated Home section tests:** Aligned `Phase2InterfaceAndDataTest` and `PinnedAnimeLogicTest` with retired `EXPLORE` slot replaced by `GENRES` and `CALENDAR`.

### Known Limitations
- **Offline Downloads remain Experimental / Beta:** Compatibility and reliability continue to vary by streaming source and media format.
- **AniSkip coverage varies:** Timestamp availability depends on crowdsourced AniSkip entries and provider video durations.

## [1.3.1] - 2026-12-30

**Player Reliability & Experience Patch**

### Added
- **Contextual AniSkip OP/ED Support & Timeline Markers:** Integrated AniSkip v2 (`op`, `mixed-op`, `ed`, `mixed-ed`) with proportional monochrome OP/ED markers directly on the Media3 seekbar, controls-independent **`Skip Opening`** / **`Skip Ending`** buttons, and expandable **`ANISKIP STATUS`** diagnostics (with `MAL ID`, episode number, duration, separate primary vs. `episodeLength=0` probe HTTP status/counts, raw candidate diffs & rejection reasons, and manual **`Retry`**).
- **ED-Aware Floating `Up Next` Card:** Separate contextual card appearing near the end of an episode using validated AniSkip ED timestamps or the independent `max(93% of duration, duration - 90s)` fallback, with manual **`Play Next`**, session-specific dismiss, and expandable **`UP NEXT STATUS`** diagnostics in Playback Settings.
- **Configurable Player Controls:** Added **`Skip Button Position`**, **`Up Next Position`** (`Bottom Right`, `Bottom Left`, `Top Right`, `Top Left`), and **`Swap Side Buttons`** under **App Settings → Playback & Audio → Player Controls**, with collision-free vertical stacking when Skip and Up Next share a corner.
- **Watch History Long-Press Removal:** Long-press any anime card on the Watch History page to permanently remove that canonical anime with an **Undo** Snackbar (guarded against `Clear All`), keeping Watchlist, Favorites, Pinned Anime, Collections, playback progress, and Downloads intact.
- **Share Cards Help & Guides:** Added a dedicated **Share Cards** guide (`Recommend This Anime`, `My Anime Shelf`, `Story vs Post`, `Save or Share?`), two sharing Quick Help entries, a **Sharing** troubleshooting category (5 issues), Watch History removal help, and AniSkip / Up Next Quick Help.

### Improved
- **Player Lock & Episode List Clarity:** Unified `Lock` and `Unlock` onto the exact same side-center position (default left-center), renamed the opposite side drawer button to **`Episode List`** (preserving its existing icon and behavior), and updated the interactive Player Controls guide to match.
- **Continue Watching Recency Sorting:** Deterministically sorted Continue Watching (and Watch History load) by most recent actual playback timestamp (`updatedAtMs` descending) so resuming an older anime reliably moves it to the front and persists across restarts.
- **AniList MAL ID Availability:** Added `idMal` to `AniListMedia` and `fetchMediaDetails`, targeted one-time cache refresh for pre-`idMal` cached entries (preserving legitimate `null` entries), and a lightweight `resolveMalIdFromAniList` fallback.
- **Episode Number Mapping & Duration Lifecycle:** Added conservative explicit episode-number parsing for unambiguous provider titles (flagging inferred vs. explicit in diagnostics) and switched the AniSkip lookup key to a 5-second duration bucket so settling HLS durations re-query without request spam.

### Fixed
- **Fixed AniSkip v2 `episodeLength` parsing:** Read `episodeLength` from `results[i].episodeLength` (instead of `results[i].interval.episodeLength`), resolving the issue where valid API responses with `found: true` dropped all intervals and reported `0/0`.
- **Fixed missing `Up Next` duration fallback:** Replaced a stale `LaunchedEffect(exoPlayer)` closure with a reactive `LaunchedEffect` so the `max(93%, duration - 90s)` fallback triggers reliably even when AniSkip is loading, missing, or offline.
- **Fixed missing `title` parameters on `AboutGroupCard`** in the new Share Cards Help & Guides screen.
- **Fixed manual skip labeling:** Renamed the fixed-duration fallback to **`Skip 95s (Manual)`** so it is never confused with an AniSkip match or drawn as fake OP/ED markers.

### Known Limitations
- **AniSkip coverage varies:** Timestamp availability and edit compatibility depend on crowdsourced AniSkip entries and provider video duration; season-specific MAL offsets and split-cour absolute numbering are not auto-remapped. Full on-device verification of OP/ED matching across all providers remains ongoing.
- **Offline Downloads remain Experimental / Beta:** Compatibility and reliability continue to vary by streaming source and media format.

## [1.3.0] - 2026-12-30

**Smart Streaming, Personalization & Sharing Update**

### Added
- **Yipyip Share Cards (Phase 1 & Phase 2 — pending device verification):**
  - *Recommend This Anime*: Share entry point in Anime Details (beside Pin) generating high-resolution Story (`1080×1920`, 9:16) and Post (`1080×1350`, 4:5) cards with 3 templates (`Spotlight`, `Editorial`, `Minimal`), full-color anime poster artwork, optional recommendation text (up to 120 characters + quick presets), monochrome AMOLED Yipyip branding, Gallery save (`MediaStore` on Android 10+, `ACTION_CREATE_DOCUMENT` on Android 8–9), and Android Sharesheet sharing via `FileProvider`.
  - *My Anime Shelf*: Share entry points from Library header and Collection Details to showcase up to 6 selected anime from `Favorites`, `Watchlist`, or `Custom Collections` with preserved ordering, 3 templates (`Top Picks`, `Otaku Shelf`, `Collection`), optional custom heading + presets, Story/Post formats, Save Image, and Share.
- **Pinned Anime & Priority Home Section:** Pin/Unpin anime from Anime Details (upper-right beside Back), persisted canonically and independently of Favorites/Watchlist/Collections. Pinned always appears as the **first** Home content section whenever at least one anime is pinned (above Continue Watching), is omitted when empty, supports long-press **Unpin from Home**, and is shown as a fixed-priority notice in Edit Home without disrupting saved ordering of other sections.
- **Continue Watching Dismissal:** Long-press context menu on Home Continue Watching cards to remove an anime from Continue Watching with an Undo snackbar, persisted locally without deleting watch history, playback progress, or Watchlist membership, and automatically restored upon new actual playback.
- **Direct Favorites Heart Button on Anime Details:** Three-button primary action row (`[ Continue Watching / Watch ] [ Library ] [ Heart ]`) with a monochrome filled white Heart state, animated transition respecting reduced motion, reusing existing Favorites storage.
- **Watching Streak (Viewing Activity):** Local-first Current Streak, Longest Streak, and 7-day activity integrated into the Data dashboard using a 5-minute actual playback qualification threshold with yesterday grace period.
- **Advanced AniList Search Filters & Shuffle:** Release status, season, decade-based year picker, multi-select genres and tags, and **Shuffle / Surprise Me** discovery (up to 12 unique random anime suggestions from AniList).
- **Because You Watched Multi-Group Browsing:** Paginated recommendation feed with multiple watched-anime groups, Load More, Hide Group with Undo, and Restore Hidden Groups.
- **Automatic Source Selection & Last Working Server:** Automatically picks an eligible installed provider when opening Anime Details, remembers per-anime manually linked sources, remembers the last working playback server per anime, and supports automatic fallback across providers.
- **Persistent Update Reminder Notifications:** Optional reminder notifications for skipped app updates.

### Changed
- **Compact Streaming Source Dropdown on Anime Details:** Replaced the large full-width source card on the Watch tab with a compact anchored dropdown aligned beside `Episodes (N)` (matching Library's Watchlist dropdown style), preserving active provider display, match status (`Auto-matched` / `Manually linked`), alternate source switching, and `Find Sources`.
- **Manage Library Simplification:** Removed the redundant `Bookmark Anime` / `Bookmarked` row from the Manage Library sheet now that Favorites has its own dedicated Heart button, keeping `Watchlist Status` and `Custom Collections`.
- **Minimal AMOLED Startup Splash:** Simplified the startup overlay to a pure black (`#000000`) background with the original centered Yipyip Y logo smoothly scaling and gliding into the Home header (`~900ms`), with no decorative background artwork and reduced-motion support.
- **Motion System v2 & Navigation Polish:** Direction-aware fade-through transitions between root tabs, single sliding active bottom-nav pill, `SaveableStateHolder` tab state preservation, poster image crossfades, and refined dropdown/loading animations.
- **Yipyip Hub Redesign:** Compact `Yipyip Otaku` / `Your anime hub` header, preserved `YOUR SPACE` hero, 2×2 bento cards (`Extensions`, `Data`, `About`, `Help & Guides`), grouped `App Settings` utility panel with quick shortcuts, and `App Version / Check Updates` card positioned at the bottom.
- **Bento App Settings & Flattened Navigation:** Removed redundant intermediate `Streaming Sources` and `Subtitles` pages (direct bottom sheets instead), replaced speed/completion/parallel-download pickers with compact inline sliders and controls, unified `Notifications & Reminders` across App Settings and Yipyip Hub, and updated Settings Search indexing.
- **Discovery-Style Library & Downloads Header Shortcut:** Sectioned Library layout (`Watchlist` with status dropdown, `My Collections`, `Favorites`) with a compact Downloads count button and Share button in the Library header.
- **Interactive Help Center & Troubleshooting:** Two-mode Player guide (`Gestures` / `Controls`), expanded 5-step Getting Started guide, and filterable accordion Troubleshooting guide with numbered steps.
- **Volume Boost & Unified Volume Indicator:** Default-enabled Volume Boost for fresh installs (respecting explicitly saved preferences), real audio amplification, and a single continuous `0%–200%` vertical volume indicator in fullscreen playback.
- **Stronger Top Vignette on Anime Details:** Upgraded `OtakuTopVignette` to a taller (`132.dp` + status bar) multi-stop dark gradient scrim (`0.94f` → transparent) for improved status-bar readability while scrolling. (Uses a smooth gradient scrim rather than full-screen pixel backdrop blur.)

### Fixed
- Fixed duplicate anime entries across Home Continue Watching, Library Watchlist, Watch History, and Data Recently Watched by reusing canonical anime identity.
- Fixed the overlapping double rounded pill behind the selected bottom navigation tab.
- Fixed `OtakuViewModel`, `AboutAndHelpScreens`, `AnimeDetailsScreen`, `LastWorkingServerLogic`, and `LibraryScreen` (`OtakuIconButton`) compilation issues encountered during v1.3.0 development.
- Updated outdated test expectations for `DownloadsUiHelpersTest`, `LibraryFilterLogicTest`, `Phase3RecommendationsTest`, and `Phase2InterfaceAndDataTest` (Settings Search).
- Fixed `EditHomeSheet` drag index handling so `Pinned` remains fixed-priority and cannot cause off-by-one swaps.

### Experimental
- **Offline Downloads (Beta):** Initial episode downloading, download queue management (pause/resume/cancel/retry), storage location options, Wi-Fi-only preference, parallel downloads slider (1–4), and offline playback attempts are available for testing. Reliability varies by streaming provider and format (HLS/DASH vs. progressive MP4).

### Known Limitations
- **Downloads remain experimental / beta:** Background durability without a full foreground download service, HTTP cookie/session forwarding on certain hosts, extractor mirror identity, adaptive HLS/DASH completion verification, orphaned cache cleanup on cancellation, and offline subtitle reliability continue to receive improvements.
- **Device validation notes:** Unit tests and Android lint passed (`yipyip testunit`). Share Cards export/sharing, Watching Streak, and the latest Anime Details layout refinements continue to benefit from real-world device feedback.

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
