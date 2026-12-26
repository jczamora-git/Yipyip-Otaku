# Architecture Overview

**Yipyip Otaku** (`com.jeiziproductions.yipyip.otaku`) is a native Kotlin + Jetpack Compose Android application organized around clear separation between UI, state management, metadata discovery, third-party extension hosting, local persistence, playback, and updates.

## Layers

### 1. UI Layer (`ui/`)
- **`ui/theme/OtakuTheme.kt`** — Strict AMOLED black monochrome color tokens, typography scale, spacing/shape metrics.
- **`ui/components/`** — Shared rounded components (`OtakuComponents.kt`, `OtakuIcons.kt`, `OtakuModals.kt`, `OtakuErrorUi.kt`).
- **`ui/screens/`** — Screen-level composables:
  - Root tabs: `HomeScreen`, `SearchScreen`, `LibraryScreen`, `YipyipScreen`
  - Subpages: `AnimeDetailsScreen`, `DiscoverySeeAllScreen`, `GenresScreen`, `AiringCalendarScreen`, `BrowseResultsScreen`, `ExtensionsScreen`, `SettingsScreen`, `SubtitleSettingsScreen`, `AboutAndHelpScreens` (`AboutOtakuScreen`, `OpenSourceLicensesSheet`, `HelpGuideScreen`), `UpdateBottomSheet`
- **`ui/player/`** — Player gestures, compact landscape Playback Settings panels, `SubtitleAppearanceScreen`, `SubtitleAppearanceHelper`, and `SubtitleSyncHelper`.
- **`ui/stream/`** — Stream/server grouping, `StreamSelectorSheet`, and `SourceSwitcherSheet`.
- **`ui/diagnostic/`** — Hidden Developer Diagnostics (unlocked via 7 taps on version in About).

### 2. State & Navigation (`ui/app/OtakuViewModel.kt`, `MainActivity.kt`)
- Unidirectional `StateFlow<OtakuAppState>` driving Compose UI.
- 4-tab floating icon-only root navigation (`HOME`, `SEARCH`, `LIBRARY`, `YIPYIP`).
- Stack-based `OtakuOverlay` routing for full-screen subpages (Details, Player, Extensions, Settings, Subtitles, About, Help, Diagnostics).

### 3. Metadata & Discovery (`core/anilist/`)
- `AniListClient` queries the public AniList GraphQL API.
- `AniListPersistentCache` caches discovery and metadata responses locally.

### 4. Extensions & Source Routing (`core/cloudstream/`, `core/routing/`, `core/matching/`, `core/error/`)
- `CloudStreamRepositoryManager` manages configured repositories, downloading, trust approval, loading, and unloading of `.cs3` plugins.
- `CloudStreamEngineAdapter` & `CloudStreamAnimeAdapter` isolate CloudStream runtime interactions behind `AnimeSourceProvider`.
- `SourceRegistry` and `SourceRouter` track registered providers and route search/detail/episode/stream requests.
- `SourceMatcher` resolves AniList entries against installed streaming sources.
- `SourceErrorMapper` classifies missing providers, missing dependencies (`LinkageError`), and network errors into friendly recovery states.

### 5. Local Persistence (`core/library/OtakuLibraryStore.kt`)
- Stores saved anime, favorites, statuses, watch history, search history, AniList-to-provider mappings, player preferences, subtitle appearance settings, and Developer Mode state locally.

### 6. Playback (`player/MinimalMedia3Player.kt`, `ui/screens/OtakuPlayerScreen.kt`)
- Built on **AndroidX Media3** (`ExoPlayer`) with HLS, DASH, and OkHttp data source support.
- Custom single viewport-aware `SubtitleView` with `Cue.Builder` vertical positioning override and live styling.

### 7. In-App Updater (`core/update/`)
- `UpdateRepository` fetches stable releases from `https://api.github.com/repos/jczamora-git/Yipyip-Otaku/releases/latest`, filters drafts/prereleases, downloads universal APKs via OkHttp, and verifies SHA-256 digest (when provided), package ID, `versionCode`, and signing compatibility.
- `UpdatePreferencesStore` persists 24-hour check throttling, auto-check toggle, and dismissed release tag.
- `UpdateViewModel` drives non-blocking startup checks and user-approved `FileProvider` installation.
