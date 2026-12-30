# Yipyip Otaku v1.3.0

**Smart Streaming, Personalization & Sharing Update**

Yipyip Otaku **v1.3.0** focuses on smarter streaming, richer anime discovery, more personal Home and Library organization, refined playback and motion polish, and native **Share Cards**—all in the same local-first, monochrome AMOLED experience.

---

## What's New

- **Yipyip Share Cards** *(pending device verification)*
  - **Recommend This Anime:** Share directly from Anime Details as high-resolution Story (`1080×1920`, 9:16) or Post (`1080×1350`, 4:5) cards with 3 templates (`Spotlight`, `Editorial`, `Minimal`), full-color poster artwork, optional recommendation note + presets, Save to Gallery, and Android Sharesheet.
  - **My Anime Shelf:** Share up to 6 anime from **Favorites**, **Watchlist**, or **Custom Collections** directly from Library or Collection Details with 3 templates (`Top Picks`, `Otaku Shelf`, `Collection`) and custom headings.
- **Pinned Anime (Always First on Home):** Pin priority anime from Anime Details (upper-right beside Back). Whenever at least one anime is pinned, **Pinned** appears first on Home above Continue Watching, with long-press **Unpin from Home**.
- **Continue Watching Dismissal:** Long-press any Continue Watching card to remove it with Undo—without losing history, progress, or Watchlist status. New playback brings it back automatically.
- **Direct Favorites Heart on Anime Details:** Anime Details now shows three aligned main actions: **Continue Watching / Watch**, **Manage Library**, and a dedicated monochrome **Heart** button for Favorites.
- **Watching Streak:** Track your **Current Streak**, **Longest Streak**, and 7-day viewing activity in **Data** (5 minutes of actual playback per qualifying day, with yesterday grace period).
- **Advanced AniList Search & Shuffle:** Filter by release status, season, decade-based year picker, multiple genres, and multiple tags—or tap **Shuffle** for up to 12 random anime suggestions.
- **Because You Watched Multi-Group Browsing:** Paginated recommendation feed with multiple watched-title groups, Load More, Hide Group with Undo, and Restore Hidden Groups.
- **Automatic Source Selection & Last Working Server:** Automatically picks an eligible installed provider, remembers manually linked sources per anime, remembers the last working playback server per anime, and supports automatic fallback.
- **Update Reminder Notifications:** Optional notifications for skipped app updates.

---

## Improvements

- **Compact Streaming Source Dropdown:** Replaced the large source card on Anime Details' Watch tab with a compact dropdown beside `Episodes (N)`, matching Library's Watchlist dropdown style while preserving source switching and `Find Sources`.
- **Streamlined Manage Library Sheet:** Removed the redundant `Bookmark Anime` row now that Favorites has its own dedicated Heart button.
- **Discovery-Style Library:** Clean sectioned Library with a header **Downloads** count shortcut and **Share** button.
- **Bento App Settings:** Flattened navigation (direct sheets for Streaming Sources and Subtitles), inline sliders for playback speed, completion threshold, and parallel downloads, unified `Notifications & Reminders`, and searchable subtitle language picker.
- **Interactive Help Center:** Two-mode Player guide (`Gestures` / `Controls`), expanded 5-step Getting Started guide, and filterable accordion Troubleshooting.
- **Volume Boost & Unified Volume Gesture UI:** Enabled by default for fresh installs (respecting saved preferences) with a single continuous `0%–200%` vertical volume indicator.

---

## UI & Experience

- **Minimal AMOLED Startup Splash:** Pure black (`#000000`) background with the original centered Yipyip Y logo gliding smoothly into the Home header (`~900ms`).
- **Motion System v2:** Direction-aware fade-through root tab transitions, single sliding active bottom-nav pill, preserved tab state, and poster crossfades.
- **Yipyip Hub Redesign:** Compact header, preserved `YOUR SPACE` hero, 2×2 bento cards (`Extensions`, `Data`, `About`, `Help & Guides`), grouped `App Settings` utility panel, and bottom `App Version / Check Updates` card.
- **Stronger Top Vignette on Anime Details:** Smooth taller multi-stop dark scrim behind the status bar for clearer readability while scrolling.

---

## Fixes

- Consolidated duplicate anime entries across Home Continue Watching, Library Watchlist, Watch History, and Data Recently Watched using canonical anime identity.
- Fixed the overlapping double pill highlight behind the active bottom navigation tab.
- Fixed `EditHomeSheet` drag index handling with `Pinned` kept as a fixed-priority section.
- Fixed compilation issues in `OtakuViewModel`, `AboutAndHelpScreens`, `AnimeDetailsScreen`, `LastWorkingServerLogic`, and `LibraryScreen` (`OtakuIconButton`).
- Updated test expectations for Downloads helpers, Library filtering, Recommendations pagination, and Settings Search.

---

## Experimental

### Offline Downloads (Beta)
Initial episode downloading and offline management features are available for testing. Compatibility and reliability may vary depending on streaming sources and media formats.

Background downloading, adaptive-stream (HLS/DASH) completion, and offline subtitle handling continue to receive improvements.

---

## Known Limitations

- **Downloads are still in beta** (see Experimental above) and are not guaranteed across every provider or stream format.
- Unit tests and Android lint passed prior to publication (`yipyip testunit`). Share Cards export/sharing, Watching Streak, and the latest Anime Details layout refinements continue to benefit from real-world device feedback.

---

## Ready-to-Publish Short Announcement Draft

> **Yipyip Otaku v1.3.0** *(draft — not yet live)*
>
> Big upgrade to Yipyip Otaku: smarter automatic source selection, last working server memory, **Pinned Anime** that always stays first on Home, **Continue Watching** long-press dismissal, a dedicated **Favorites Heart** & compact **Source dropdown** on Anime Details, **Advanced AniList Filters + Shuffle**, **Watching Streak**, a cleaner **Yipyip Hub & Settings** redesign, smoother **Motion System v2** with a minimal black Y-logo splash, and new **Yipyip Share Cards** to share recommendations and your anime shelf as Story/Post images!
>
> Also includes **Experimental Offline Downloads (Beta)** for early testing—compatibility varies by source and format while improvements continue.
