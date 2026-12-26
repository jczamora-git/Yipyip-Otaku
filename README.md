<div align="center">

<img src="design/yipyip-otaku-mark.svg" alt="Yipyip Otaku Logo" width="96" />

# Yipyip Otaku

**Watch your way.**

An independent, open-source, local-first anime experience.

Developed by **Jeizi Productions**.

<p>
  <a href="https://github.com/jczamora-git/Yipyip-Otaku/actions/workflows/android-ci.yml"><img src="https://github.com/jczamora-git/Yipyip-Otaku/actions/workflows/android-ci.yml/badge.svg" alt="Android CI" /></a>
  <a href="https://github.com/jczamora-git/Yipyip-Otaku/releases"><img src="https://img.shields.io/github/v/release/jczamora-git/Yipyip-Otaku?label=release&color=2d2d31" alt="Latest Release" /></a>
  <a href="https://github.com/jczamora-git/Yipyip-Otaku/releases"><img src="https://img.shields.io/github/downloads/jczamora-git/Yipyip-Otaku/total?color=2d2d31" alt="Downloads" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0-2d2d31" alt="GPL-3.0 License" /></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-2d2d31?logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-2.4.21-2d2d31?logo=kotlin&logoColor=white" alt="Kotlin 2.4.21" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-2d2d31?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
</p>

</div>

---

## About Yipyip Otaku

**Yipyip Otaku** is an independent Android application built with native Kotlin and Jetpack Compose, designed around a strict AMOLED black monochrome aesthetic.

- **Local-first by design** — no mandatory account, no cloud sync requirement, no built-in tracking or analytics.
- **Privacy-respecting** — your library, watch history, subtitle preferences, and player settings stay on your device.
- **Extensible** — metadata discovery is powered by AniList, while optional streaming playback is powered by user-installed third-party CloudStream-compatible extensions.

---

## Features

### Discovery & Catalog
- **AniList-powered discovery**: Trending Now, Top Rated, Popular Anime, Recently Aired, Seasonal Anime, and See All lists.
- **Anime search** with live suggestions and local search history.
- **Genres** filtering and browsing.
- **Airing Calendar** to track upcoming episode releases.
- **Rich anime details**: synopsis, metadata, genres, ratings, status, and related recommendations.

### Library & Personal Hub
- **Yipyip Hub** (`Your Otaku.`): centralized access to My Library, Watch History, Extensions, App Settings, App Updates, Help & Guides, and About.
- **Local Library**: save anime with watching statuses and favorites.
- **Continue Watching & Watch History** stored locally on device.
- **Floating monochrome icon-only navigation dock** (`Home`, `Search`, `Library`, `Yipyip`).

### Playback & Subtitles
- **Native AndroidX Media3 player** (HLS, DASH, and progressive streams).
- **Compact landscape Playback Settings**: Quality/server grouping, Audio, Subtitles, and Speed tabs.
- **Customizable Subtitle Appearance**: live preview, vertical position override (including positioned cues), font size, bold/italic style, text colors, background opacity, and edge styles — shared between Settings and the Player.
- **Subtitle timing adjustment** (`-1s`, `-0.25s`, `+0.25s`, `+1s`, and reset).
- **Player gestures** for seeking, brightness, volume, and screen lock.
- **Skip Opening** and **Up Next** / Autoplay Next Episode controls.

### Extensions & Updates
- **CloudStream-compatible extension manager** with repository management, curated Recommended list, Installed/Available views, and explicit trust approval.
- **Smart source matching** with manual match correction and alternate source switching.
- **Friendly source error recovery** with troubleshooting guidance.
- **In-app GitHub Releases update checker**: daily background checks (non-blocking), semantic version comparison, SHA-256 verification when provided, and user-approved installation.
- **Hidden Developer Mode** (tap version 7 times in About) for runtime diagnostics.

---

## Screenshots

> Screenshots will be added after the first public v1.0.0 release capture.
>
> Planned captures: Home · Search · Anime Details · Library · Yipyip Hub · Player & Subtitles

---

## Download

Official releases are published on the [GitHub Releases](https://github.com/jczamora-git/Yipyip-Otaku/releases) page.

1. Open [Releases](https://github.com/jczamora-git/Yipyip-Otaku/releases) and select the latest published stable release.
2. Download the universal release APK (`Yipyip-Otaku-vX.Y.Z.apk`).
3. Open the APK on your Android device and approve installation when prompted.
4. Once installed, you can check for future updates in **Yipyip → App Updates** or **Settings → UPDATE**.

> **Note:** Check the Releases page to confirm a stable build has been published before expecting a downloadable APK.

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

## Getting Started

1. **Install Yipyip Otaku** from a release APK or build from source.
2. **Browse & Discover** trending, seasonal, top-rated, and upcoming anime from the **Home** tab.
3. **Search** for titles in the **Search** tab or filter by **Genres** and **Airing Calendar**.
4. **Add Streaming Sources** via **Yipyip → Extensions**, add a repository, install an extension, approve trust, and load it.
5. **Save Locally** using the **Library** tab to track your watchlist and resume watching seamlessly.

---

## Extensions

Yipyip Otaku does **not** bundle any copyrighted anime streams or third-party streaming content.

Inside **Yipyip → Extensions**:
- **Available**: extensions discovered in configured repositories that are not yet downloaded.
- **Downloaded / Installed**: plugin files stored locally on your device, not yet active.
- **Loaded / Active**: installed plugins that you have explicitly approved and loaded into the runtime.
- **Recommended**: curated community extension suggestions resolved dynamically from your configured repositories.

Downloading an extension and loading it are intentionally separate steps to preserve explicit user trust approval. Third-party extension repositories and providers operate independently of Yipyip Otaku.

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

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for the full overview.

- **UI Layer:** Jetpack Compose + Material 3 with a unified monochrome design system (`OtakuTheme`, `OtakuComponents`, `OtakuIcons`, `OtakuModals`).
- **State Layer:** `OtakuViewModel` with unidirectional `StateFlow` state and stack-based overlay navigation.
- **Metadata:** `AniListClient` (GraphQL) with local `AniListPersistentCache`.
- **Extensions & Routing:** `CloudStreamRepositoryManager`, `CloudStreamEngineAdapter`, `SourceMatcher`, `SourceRegistry`, and `SourceRouter`.
- **Persistence:** `OtakuLibraryStore` (local library, watch history, search history, player & subtitle preferences).
- **Playback:** AndroidX Media3 (`ExoPlayer`) with HLS/DASH/OkHttp data sources and custom `SubtitleAppearanceHelper` / `SubtitleSyncHelper`.
- **Updates:** `core.update` (`UpdateRepository`, `UpdatePreferencesStore`, `UpdateViewModel`) using GitHub Releases and `FileProvider`.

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

## Credits

- **Developer:** Jeizi Productions (`jczamora-git`)
- **Open-Source Dependencies:** CloudStream contributors, AndroidX Media3, Jetpack Compose, OkHttp, Coil, Gson, Jackson, jsoup, NiceHttp, Rhino, and Kotlin.
- **Metadata Service:** AniList public GraphQL API.
- **Design Inspiration:** Original Yipyip branding/navigation philosophy, minimalist rounded UI discipline, and structured anime information architecture.
