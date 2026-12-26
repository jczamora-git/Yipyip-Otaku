# Changelog

All notable changes to **Yipyip Otaku** (`com.jeiziproductions.yipyip.otaku`) are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project uses [Semantic Versioning](https://semver.org/spec/v2.0.0.html) (`vMAJOR.MINOR.PATCH`).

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
