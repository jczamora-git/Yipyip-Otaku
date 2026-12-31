<div align="center">

<img src="design/yipyip-otaku-mark.svg" alt="Yipyip Otaku Logo" width="96" />

# Yipyip Otaku

**Watch your way.**

An independent, open-source, local-first Android anime experience built with Kotlin and Jetpack Compose.

Developed by **Jeizi Productions**.

<p>
  <a href="https://github.com/jczamora-git/Yipyip-Otaku/actions/workflows/android-ci.yml"><img src="https://github.com/jczamora-git/Yipyip-Otaku/actions/workflows/android-ci.yml/badge.svg" alt="Android CI" /></a>
  <a href="https://github.com/jczamora-git/Yipyip-Otaku/releases/latest"><img src="https://img.shields.io/github/v/release/jczamora-git/Yipyip-Otaku?label=stable&color=2d2d31" alt="Latest Stable Release" /></a>
  <a href="https://github.com/jczamora-git/Yipyip-Otaku/releases"><img src="https://img.shields.io/github/downloads/jczamora-git/Yipyip-Otaku/total?color=2d2d31" alt="Downloads" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0-2d2d31" alt="GPL-3.0 License" /></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-2d2d31?logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-2.4.21-2d2d31?logo=kotlin&logoColor=white" alt="Kotlin 2.4.21" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-2d2d31?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
</p>

</div>

---

## Release Status

| Track | Version | Status |
| --- | --- | --- |
| **Latest Stable Release** | **v1.4.0** — *Discovery & Experience Update* | [GitHub Releases](https://github.com/jczamora-git/Yipyip-Otaku/releases/latest) |

> **Note:** Official APKs and `SHA256SUMS.txt` are published on [GitHub Releases](https://github.com/jczamora-git/Yipyip-Otaku/releases). See [CHANGELOG.md](CHANGELOG.md) for the complete version history.

---

## About Yipyip Otaku

**Yipyip Otaku** is an independent Android application designed around a strict AMOLED black monochrome aesthetic and local-first privacy.

- **Local-first with no mandatory account** — no login, no cloud sync requirement, and no built-in analytics or tracking.
- **AniList-powered discovery** — rich anime metadata, charts, genres, and airing schedules cached locally.
- **Optional third-party extensions** — CloudStream-compatible extensions provide streaming sources under explicit user approval. Yipyip Otaku does **not** host, upload, or distribute anime streams.
- **Native playback & tracking** — AndroidX Media3 playback, automatic episode completion, viewing statistics, personalized local recommendations, and optional smart watchlist reminders.

---

## Features

### Discovery, Search & Home Personalization
Yipyip Otaku builds on AniList public GraphQL discovery:
- **Discovery 2.1 Home feeds:** Auto-rotating single-card **For You** and **This Season** featured carousels (2-second interval with smooth slides and manual swiping), ranked **Trending Now**, compact 3-row **Recently Aired**, **Top Rated**, **Genres**, and **Calendar** carousels with `56dp` square thumbnails, and compact below-anchor **Genres** and **Calendar** dropdowns with persisted selections.
- **Pinned Anime:** Pin priority anime directly from Anime Details. Whenever at least one anime is pinned, **Pinned** appears as the very first section on Home (above Continue Watching) with long-press **Unpin from Home**.
- **Continue Watching Management:** Compact `16:9` landscape cards sorted by authoritative `lastWatchedAtMs` playback activity (5-second real playback threshold) with long-press removal + Undo, keeping watch history and progress intact.
- **Advanced Search & Shuffle:** Search with live suggestions, local history, release status, season, decade-based year picker, multi-select genres/tags, and **Shuffle / Surprise Me** (up to 12 random anime suggestions).
- **Because You Watched Multi-Group Feed:** Browse paginated recommendation groups inspired by multiple watched titles, with Hide Group, Undo, and Restore.
- **Genres & Airing Calendar:** Single/multi-genre browsing and upcoming 7-day airing schedule.
- **Anime Details:** Three-button primary action row (`Watch / Continue Watching`, `Manage Library`, and direct monochrome `Favorites` Heart), **Share** button, **Pin/Unpin**, stronger top scrolling vignette, compact streaming **Source dropdown** beside `Episodes (N)`, synopsis, cast, relations, and recommendations.

### Home Customization
- **Edit Home** button in the top-right header with drag-and-drop section sorting, swipe/button hiding into `Hidden Sections`, and `Reset to Default` confirmation.
- **Pinned priority:** `Pinned` stays fixed as the first Home section when populated without disturbing the saved ordering of other sections.
- **Persistent ordering and visibility** backed by stable section IDs that automatically accommodate future sections.

### Yipyip Share Cards
*(Implemented — pending device verification)*
- **Recommend This Anime:** From Anime Details, create shareable Story (`1080×1920`, 9:16) and Post (`1080×1350`, 4:5) recommendation cards with 3 templates (`Spotlight`, `Editorial`, `Minimal`), full-color poster artwork, optional recommendation text + presets, monochrome Yipyip branding, Gallery save, and Android Sharesheet.
- **My Anime Shelf:** From Library or a Custom Collection, pick up to 6 anime from **Favorites**, **Watchlist**, or **Collections**, choose from 3 templates (`Top Picks`, `Otaku Shelf`, `Collection`), add a custom heading, and save or share locally.

### Library, Collections & Watch Progress
- **Local watchlist** with statuses (`Watching`, `Plan to Watch`, `Completed`, `On Hold`, `Dropped`) and **Favorites**.
- **Custom Library Collections:** create Spotify-style personal collections (`My Collections` in Library) with custom names, optional descriptions, derived poster cover artwork, rename/delete with confirmation, and multi-collection membership independent of watchlist status.
- **Unified Add to Library:** a single `Add to Library` / `Manage Library` button on Anime Details opens one bottom sheet with separate `WATCHLIST STATUS` and `CUSTOM COLLECTIONS` sections—anime can belong to collections without assigning a watchlist status.
- **Smart Auto Watch Status:** `Auto (Recommended)` mode automatically sets `Watching` on meaningful playback progress and `Completed` when all unique canonical episodes of a confirmed finished season are watched, recalculates on manual `Mark Watched` / `Mark Unwatched`, never overrides manually chosen statuses, and never marks ongoing seasons complete prematurely.
- **Continue Watching** and **Watch History** with playback resume positions stored locally.
- **Automatic episode completion**: default **90%** threshold with configurable **80%**, **90%**, and **95%** options.
- **Manual controls:** `Mark Watched` / `Mark Unwatched` overrides per episode that synchronize canonically across sources without overwriting resume positions.
- **Status indicators:** `Watched` and `In Progress` badges plus watched episode counts in the episode list.
- **Centralized episode tracking:** canonical episode identity deduplicates unique episodes across compatible CloudStream providers and Subbed/Dubbed variants, preserving safe resume positions when switching sources.

### Data Dashboard
Accessible via **Yipyip → Data**:
- **Viewing statistics:** `Episodes Watched`, `Anime Completed`, `Currently Watching`, `Total Watch Time`, and **Watching Streak** (current streak, longest streak, and 7-day activity with a 5-minute playback threshold).
- **Activity panels:** `Last Watched Episode`, `Recently Watched`, `Watching Activity`, and `Watchlist Overview`.
- **Honest tracking:** watch time reflects only actual tracked playback ticks and never fabricates historic durations for older pre-v1.1.0 sessions.
- **Permanent destinations:**
  - `Yipyip → Data → Recommendations`
  - `Yipyip → Data → Watchlist Reminders`
  - `Yipyip → Data → Watch History`
  - `Yipyip → Data → Library / Watchlist`

### Personalized Recommendations
- **Local-first scoring** based on viewing activity, completed anime, favorites, genres, AniList community recommendations, and explicit feedback—no external AI model and no account required.
- **Home sections:** `For You` and contextual `Because You Watched <Title>` rails appear when sufficient viewing activity exists.
- **Dedicated page** (`Yipyip → Data → Recommendations`): permanent `For You`, `Because...`, and `Interested` tabs.
- **Card feedback actions:** `Interested` (adds to the Interested collection without altering your Library), `Save to Watchlist` (duplicate-safe), and `Not for me` (suppresses the title and stays reversible).
- **Reversible preferences:** restore hidden `Not for me` titles or clear feedback in **App Settings → Recommendations**.
- **Surprise Recommendations:** occasional monochrome bottom sheet shown only when idle on Home after a short delay, with a 7-day cooldown, once-per-session limit, and neutral `Maybe Later` dismissal. Can be disabled in Settings without removing the permanent Recommendations page.

### Smart Watchlist Reminders
Accessible via **Yipyip → Data → Watchlist Reminders**:
- **Eligibility rules:**
  - `Watching`: inactive for **30 days** by default (configurable: 14 / 30 / 60 days) with unfinished progress.
  - `Plan to Watch`: saved for **60 days** by default without starting playback (configurable: 30 / 60 / 90 days).
  - `Completed` and `Dropped`: always excluded.
  - `On Hold`: not automatically reminded by default.
- **Actions:** `Open Anime`, `Continue Watching`, `Snooze` (7 / 30 / 60 days), `Unsnooze`, `Mark On Hold`, and `Don't Remind Me`.
- **Optional Android notifications:**
  - Powered by periodic **WorkManager** local checks (no background networking or plugin execution).
  - **OFF by default** and subject to Android background scheduling.
  - Requests `POST_NOTIFICATIONS` on Android 13+ only when explicitly enabled.
  - Enforces a maximum of one notification per week overall with `Open / Continue` and `Remind Later` actions.
  - Passive reminders in `Data` stay fully functional even if notifications are disabled or denied.

### Extension Management
- **CloudStream-compatible extension manager** with repository management, Installed/Available views, and explicit trust approval.
- **Recommended suggestions** resolved dynamically from configured repositories: `RaghavAnime`, `GoTaku`, `AniKotoAnime`, `AniChan`, and `ReAnime`.
  - Extensions are **not** bundled with Yipyip Otaku; availability depends on your configured third-party repositories.
- **Clear state distinction:** downloading/installing an extension does not automatically make it an active streaming provider until approved and loaded.
- **Automatic extension restoration**: previously approved and enabled extensions restore automatically after app restarts while respecting manual unloads and trust settings.
- **Source matching & recovery:** automatic AniList-to-source matching, manual match correction, alternate source switching, and troubleshooting guidance.

### Onboarding & What's New
- **Four-step first-launch onboarding:**
  1. **Welcome to Yipyip Otaku**
  2. **Make It Yours**
  3. **Your Anime Sources**
  4. **You're All Set**
- Reuses the existing extension manager for recommended source selection, per-extension progress, explicit trust confirmation, `Skip for Now`, partial failure retry, and real installed vs. active counts.
- **Upgrade-safe:** existing v1.0.0 users with local data are not forced through first-launch onboarding.
- **Reopenable:** launch the walkthrough anytime via **App Settings → Help & Guides → Show Onboarding** without erasing existing preferences or data.
- **What's New sheet:** version-gated release highlights shown once after qualifying updates and accessible anytime from App Settings.

### Navigation, Yipyip Hub, Motion & Settings
- **Minimal AMOLED Startup:** Pure black (`#000000`) background with the original centered Yipyip Y logo gliding smoothly into the Home header.
- **Motion System v2:** Four floating bottom navigation tabs (`Home`, `Search`, `Library`, `Yipyip`) with a single sliding active pill, direction-aware fade-through transitions, and preserved tab state.
- **Redesigned Yipyip Hub:** Compact `Yipyip Otaku` header, preserved `YOUR SPACE` hero, 2×2 bento grid (`Extensions`, `Data`, `About`, `Help & Guides`), grouped `App Settings` utility panel with quick shortcuts, and bottom `App Version / Check Updates` card.
- **Bento App Settings & Live Search:** Inline playback speed, completion threshold, parallel downloads, and anime version controls, direct `Preferred Streaming Source` and `Subtitles` sheets, unified `Notifications & Reminders`, searchable subtitle language picker, and ranked Settings Search.
- **Interactive Help Center:** Two-mode Player guide (`Gestures` / `Controls`), expanded 5-step Getting Started guide, and filterable accordion Troubleshooting.

### Experimental Offline Downloads (Beta)
> **Status: Experimental / Beta.** Initial episode downloading, queue controls (pause, resume, cancel, retry), storage location options, Wi-Fi-only preference, parallel downloads slider (1–4), and offline playback attempts are included for testing. Compatibility and reliability vary by streaming source and format—background downloading, adaptive HLS/DASH completion verification, and offline subtitle handling continue to receive improvements.

### Player, Orientation & Subtitles
- **AndroidX Media3 (`ExoPlayer`)** supporting HLS, DASH, and progressive streams.
- **Preferred Anime Version:** defaults to **Subbed**, with a global `Subbed` / `Dubbed` preference in **App Settings → Playback**, graceful fallback when a version is unavailable, and manual switching preserved on the Watch page.
- **Orientation restoration & tablet compatibility:** defaults to sensor landscape with immersive bars during fullscreen playback and reliably restores portrait on phones or flexible orientation on tablets when leaving the player or transitioning through background/foreground lifecycle events.
- **Playback gestures:** double-tap seek, horizontal scrubbing, vertical brightness/volume controls, and screen lock.
- **Server & quality selection:** grouped streams, audio tracks, and playback speed controls.
- **Subtitle appearance customization:** live preview, vertical position override, font scale, bold/italic, font families, colors, background opacity, and edge styles—shared between Settings and the Player.
- **Subtitle synchronization:** per-episode/language timing offsets (`-1s`, `-0.25s`, `+0.25s`, `+1s`, Reset).
- **Skip Opening / Ending & AniSkip Diagnostics:** Contextual `Skip Opening` / `Skip Ending` buttons and proportional monochrome OP/ED seekbar markers backed by AniSkip v2 (`op`, `mixed-op`, `ed`, `mixed-ed`), with expandable **`ANISKIP STATUS`** diagnostics and a clearly separated **`Skip 95s (Manual)`** fallback. Availability depends on crowdsourced coverage and matching video edits.
- **ED-Aware Up Next & Configurable Player Controls:** Separate floating **`Up Next`** card near episode end (using validated ED timing or an independent `max(93%, duration - 90s)` fallback), unified left-center **`Lock / Unlock`**, **`Episode List`** drawer button, and configurable **`Skip Button Position`**, **`Up Next Position`**, and **`Swap Side Buttons`** in App Settings.
- **Watch History & Continue Watching:** Deterministic last-watched recency sorting in Continue Watching, plus long-press **`Remove from Watch History`** with persistent deletion and **Undo**.

> *Screen casting / TV casting is not currently implemented.*

---

## Screenshots

No verified application screenshots are currently included in this repository. Planned gallery captures: `Home`, `Data`, `Recommendations`, `Yipyip Hub`, `App Settings`, and `Player & Subtitles`.

---

## Download

Official stable APKs are published on [GitHub Releases](https://github.com/jczamora-git/Yipyip-Otaku/releases/latest).

1. Open the [GitHub Releases page](https://github.com/jczamora-git/Yipyip-Otaku/releases) to view the latest published release.
2. Download the signed universal APK attached to that release (`Yipyip-Otaku-vX.Y.Z.apk`) and optionally verify it against `SHA256SUMS.txt`.
3. Install the APK on your Android device when prompted.
4. Check for future updates anytime via **Yipyip → Update** or **App Settings → UPDATE**.

---

## Requirements

| Requirement | Value |
| --- | --- |
| Minimum Android Version | Android 8.0 (API 26) |
| Target SDK | API 36 |
| Compile SDK | API 37 |
| Build JDK | JDK 21 (Kotlin JVM Toolchain 21) |
| Java Bytecode Target | Java 17 |
| Gradle | 9.9.1 (via included wrapper) |
| Internet | Required for AniList metadata, update checks, and third-party streams |
| Extensions | Optional; required only for streaming playback |

---

## Build from Source

See [docs/BUILDING.md](docs/BUILDING.md) for full details.

**Prerequisites:** JDK 21 and Android SDK (API 37).

**Windows (PowerShell):**
```powershell
.\gradlew.bat :app:assembleDebug
```

**Linux / macOS:**
```bash
./gradlew :app:assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

For automated release signing and publishing, see [docs/RELEASING.md](docs/RELEASING.md).

---

## Architecture

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for the complete module breakdown.

- **UI Layer:** Jetpack Compose + Material 3 with a strict monochrome design system (`OtakuTheme`, `OtakuComponents`, `OtakuIcons`, `OtakuModals`), covering `HomeScreen`, `SearchScreen`, `LibraryScreen`, `YipyipScreen`, `DataDashboardScreen`, `EditHomeSheet`, `RecommendationsScreen`, `SurpriseRecommendationSheet`, `WatchlistRemindersScreen`, `OnboardingScreen`, `WhatsNewSheet`, `SettingsScreen`, `AnimeDetailsScreen`, and `OtakuPlayerScreen`.
- **State & Navigation:** `OtakuViewModel` with unidirectional `StateFlow` state and stack-based `OtakuOverlay` routing across the 4-tab floating dock.
- **Metadata & Cache:** `AniListClient` (public GraphQL API) backed by `AniListPersistentCache`.
- **Extensions & Routing:** `CloudStreamRepositoryManager`, `CloudStreamPersistence`, `CloudStreamEngineAdapter`, `SourceMatcher`, `SourceRegistry`, and `SourceRouter`.
- **Library, Collections, Completion & Home Order:** `OtakuLibraryStore`, `CustomCollectionStore`, `AutoStatusLogic`, `EpisodeCompletionLogic`, `ViewingStats`, and `HomeSectionOrder`.
- **Settings Search:** `SettingsSearchIndex`.
- **Recommendations:** `RecommendationEngine`, `RecommendationModels`, and `RecommendationStore`.
- **Watchlist Reminders:** `WatchlistReminderLogic`, `WatchlistReminderStore`, and `WatchlistReminderWorker` (WorkManager).
- **Onboarding & What's New:** `OnboardingLogic`, `OnboardingStore`, `OnboardingScreen`, and `WhatsNewSheet`.
- **Playback & Orientation:** AndroidX Media3 (`MinimalMedia3Player`, `OtakuPlayerScreen`, `OtakuOrientationPolicy`, `SubtitleAppearanceHelper`, `SubtitleSyncHelper`).
- **Updates:** `UpdateRepository`, `UpdatePreferencesStore`, and `UpdateViewModel` using GitHub Releases and `FileProvider`.

---

## Contributing

Contributions, bug reports, and feature suggestions are welcome. Please read [CONTRIBUTING.md](CONTRIBUTING.md) and [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) before opening a pull request or issue.

For support and troubleshooting, see [SUPPORT.md](SUPPORT.md).  
For security disclosures, see [SECURITY.md](SECURITY.md).

---

## Open-Source License

Yipyip Otaku is licensed under the **GNU General Public License v3.0 (GPL-3.0)** to remain compatible with the integrated CloudStream plugin host runtime.

- Full license text: [LICENSE](LICENSE)
- Third-party notices and provenance: [NOTICE.md](NOTICE.md)

---

## Disclaimer

Yipyip Otaku is an independent open-source project developed by **Jeizi Productions**. It is **not** affiliated with, endorsed by, or officially partnered with AniList, CloudStream, third-party extension developers, or any anime distributor or streaming service. Yipyip Otaku does not host, upload, or distribute copyrighted media content.

---

## Other Projects by Jeizi Productions

<table>
  <tr>
    <td width="76" align="center" valign="middle">
      <a href="https://github.com/jczamora-git/Yipyip"><img src="https://raw.githubusercontent.com/jczamora-git/Yipyip/main/yipyip-logo.png" alt="Yipyip Logo" width="52" /></a>
    </td>
    <td>
      <strong>Yipyip</strong> · <em>Original Project</em><br />
      <em>Your videos. Your way.</em><br />
      An open-source, local-first Android video client focused on YouTube discovery and playback, developed by <strong>Jeizi Productions</strong>.<br />
      <a href="https://github.com/jczamora-git/Yipyip">Repository</a> · <a href="https://github.com/jczamora-git/Yipyip/releases">Releases</a>
    </td>
  </tr>
</table>

> **Yipyip** is the original YouTube-focused video application. **Yipyip Otaku** is a separate, independent anime-focused application built under the same Jeizi Productions brand with its own repository, architecture, and release cycle.

---

## Credits

- **Developer:** Jeizi Productions (`jczamora-git`)
- **Open-Source Dependencies:** CloudStream contributors, AndroidX Media3, AndroidX WorkManager, Jetpack Compose, OkHttp, Coil, Gson, Jackson, jsoup, NiceHttp, Rhino, and Kotlin.
- **Metadata Service:** AniList public GraphQL API.
- **Design Inspiration:** Original Yipyip branding/navigation philosophy, minimalist rounded UI discipline, and structured anime information architecture.
