# Architecture Overview

**Yipyip Otaku** (`com.jeiziproductions.yipyip.otaku`) is a native Kotlin + Jetpack Compose Android application organized around clear separation between UI, state management, metadata discovery, third-party extension hosting, local persistence, personalization, reminders, onboarding, playback, and updates.

## Layers

### 1. UI Layer (`ui/`)
- **`ui/theme/OtakuTheme.kt`** — Strict AMOLED black monochrome color tokens, typography scale, spacing/shape metrics.
- **`ui/components/`** — Shared rounded components (`OtakuComponents.kt`, `OtakuIcons.kt`, `OtakuModals.kt`, `OtakuErrorUi.kt`).
- **`ui/screens/`** — Screen-level composables and sheets:
  - Root tabs: `HomeScreen`, `SearchScreen`, `LibraryScreen`, `YipyipScreen`
  - Discovery & catalog: `AnimeDetailsScreen`, `DiscoverySeeAllScreen`, `GenresScreen`, `AiringCalendarScreen`, `BrowseResultsScreen`
  - Personalization & hub *(v1.1.0 dev)*: `DataDashboardScreen`, `EditHomeSheet`, `RecommendationsScreen`, `SurpriseRecommendationSheet`, `WatchlistRemindersScreen`, `OnboardingScreen`, `WhatsNewSheet`
  - Management & info: `ExtensionsScreen`, `SettingsScreen`, `SubtitleSettingsScreen`, `AboutAndHelpScreens` (`AboutOtakuScreen`, `OpenSourceLicensesSheet`, `HelpGuideScreen`), `UpdateBottomSheet`
- **`ui/player/`** — Player gestures, compact landscape Playback Settings panels, `SubtitleAppearanceScreen`, `SubtitleAppearanceHelper`, and `SubtitleSyncHelper`.
- **`ui/stream/`** — Stream/server grouping, `StreamSelectorSheet`, and `SourceSwitcherSheet`.
- **`ui/diagnostic/`** — Hidden Developer Diagnostics (unlocked via 7 taps on version in About).

### 2. State & Navigation (`ui/app/OtakuViewModel.kt`, `MainActivity.kt`)
- Unidirectional `StateFlow<OtakuAppState>` combining local library/home order, extension runtime state, recommendations, and reminders.
- 4-tab floating icon-only root navigation (`HOME`, `SEARCH`, `LIBRARY`, `YIPYIP`).
- Stack-based `OtakuOverlay` routing for subpages (`AnimeDetailsRoute`, `PlayerRoute`, `DataRoute`, `RecommendationsRoute`, `WatchlistRemindersRoute`, `ExtensionsRoute`, `SettingsRoute`, `SubtitleSettingsRoute`, `AboutRoute`, `HelpRoute`, `DiagnosticsRoute`, etc.).
- Safe notification deep-link resolution and root-level onboarding / What's New gating in `MainActivity.kt`.

### 3. Metadata & Discovery (`core/anilist/`)
- `AniListClient` queries the public AniList GraphQL API with rate limiting and in-flight deduplication.
- `AniListPersistentCache` caches discovery and metadata responses locally.

### 4. Extensions & Source Routing (`core/cloudstream/`, `core/routing/`, `core/matching/`, `core/error/`)
- `CloudStreamRepositoryManager` manages configured repositories, downloading, checksum verification, trust approval, loading, unloading, and startup auto-restore of approved `.cs3` plugins.
- `CloudStreamPersistence` stores repository URLs, verified checksums, approvals, and `autoRestoreEnabled` flags locally.
- `CloudStreamEngineAdapter` & `CloudStreamAnimeAdapter` isolate CloudStream runtime interactions behind `AnimeSourceProvider`.
- `SourceRegistry` and `SourceRouter` track registered providers and route search/detail/episode/stream requests without duplicate registrations.
- `SourceMatcher` resolves AniList entries against installed streaming sources.
- `SourceErrorMapper` classifies missing providers, missing dependencies (`LinkageError`), and network errors into friendly recovery states.

### 5. Local Library, Completion & Statistics (`core/library/`)
- `OtakuLibraryStore` persists saved anime, favorites, statuses, watch history, per-episode progress/overrides, search history, AniList-to-provider mappings, player/subtitle preferences, and `HomeSectionOrder`.
- `EpisodeCompletionLogic` handles configurable auto-watched thresholds (80% / 90% / 95%), manual override precedence, canonical episode deduplication (sub/dub and alternate sources), and capped watch-time deltas.
- `ViewingStats` defines local-first summary and per-anime statistics models derived strictly from persisted records.

### 6. Home Customization & Settings Search (`core/home/`, `core/settings/`)
- `HomeSectionOrder.kt` defines stable `HomeSectionId` identifiers and `HomeSectionOrdering` normalization/serialization so saved order persists and accommodates newly introduced sections automatically.
- `SettingsSearchIndex.kt` provides live, token-based ranked search across setting titles, descriptions, sections, and nested keywords.

### 7. Personalized Recommendations (`core/recommendations/`)
- `RecommendationModels.kt` defines snapshot, recommendation item, anchor group, preferences, and `SurpriseRecommendationPolicy` cooldown rules.
- `RecommendationEngine.kt` computes deterministic local-first `For You` and `Because You Watched` suggestions from viewing stats, library statuses, favorites, genres, AniList community recommendations, and user feedback.
- `RecommendationStore.kt` persists `Interested` snapshots, reversible `Not for me` suppressions, surprise cooldown timestamps, and toggle preferences.

### 8. Smart Watchlist Reminders (`core/reminders/`)
- `WatchlistReminderLogic.kt` evaluates inactive `Watching` and unstarted `Plan to Watch` entries, excludes `Completed`, `Dropped`, `On Hold`, and known unreleased entries, and enforces weekly notification cooldowns and runtime delivery gates.
- `WatchlistReminderStore.kt` persists notification preferences (default OFF), thresholds, snoozed deadlines, per-anime suppressions, and last notification timestamps.
- `WatchlistReminderWorker.kt` schedules unique periodic local **WorkManager** checks (`ExistingPeriodicWorkPolicy.KEEP`), verifies `POST_NOTIFICATIONS` and `areNotificationsEnabled()`, catches `SecurityException` safely, handles `Remind Later` via a non-exported `BroadcastReceiver`, and records delivery only after posting succeeds.

### 9. First-Launch Onboarding & What's New (`core/onboarding/`)
- `OnboardingLogic.kt` defines curated extension resolution against real configured catalogs, installed vs. active summaries, existing-user launch gating, and semver gating for `WhatsNewSheet`.
- `OnboardingStore.kt` persists onboarding completion/skip state, current step across process recreation, and last acknowledged version for What's New.

### 10. Playback (`player/MinimalMedia3Player.kt`, `ui/screens/OtakuPlayerScreen.kt`)
- Built on **AndroidX Media3** (`ExoPlayer`) with HLS, DASH, and OkHttp data source support.
- Custom single viewport-aware `SubtitleView` with `Cue.Builder` vertical positioning override, live styling, and subtitle timing sync.

### 11. In-App Updater (`core/update/`)
- `UpdateRepository` fetches stable releases from `https://api.github.com/repos/jczamora-git/Yipyip-Otaku/releases/latest`, filters drafts/prereleases, downloads universal APKs via OkHttp, and verifies SHA-256 digest (when provided), package ID, `versionCode`, and signing compatibility.
- `UpdatePreferencesStore` persists 24-hour check throttling, auto-check toggle, and dismissed release tag.
- `UpdateViewModel` drives non-blocking startup checks and user-approved `FileProvider` installation.
