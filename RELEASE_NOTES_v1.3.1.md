# Yipyip Otaku v1.3.1

**Player Reliability & Experience Patch**

A focused maintenance update improving AniSkip integration and diagnostics, Up Next reliability, player control consistency, Continue Watching recency sorting, Watch History management, and Share Cards Help & Guides.

---

## What's New

- **AniSkip OP/ED Seekbar Markers & Contextual Skip Buttons:** Displays proportional monochrome OP/ED markers directly on the Media3 seekbar and controls-independent **`Skip Opening`** / **`Skip Ending`** buttons when validated AniSkip timestamps are available.
- **Separate Floating `Up Next` Card:** Appears near the end of an episode using validated ED timestamps or the independent `max(93% of duration, duration - 90s)` fallback, with manual **`Play Next`**, session-specific dismiss, and **`UP NEXT STATUS`** diagnostics.
- **Configurable Player Controls:** Configure **`Skip Button Position`**, **`Up Next Position`** (`Bottom Right`, `Bottom Left`, `Top Right`, `Top Left`), and **`Swap Side Buttons`** under **App Settings → Playback & Audio → Player Controls**.
- **Watch History Long-Press Removal:** Long-press an anime card in Watch History to remove it permanently with an **Undo** Snackbar, leaving Watchlist, Favorites, Pinned Anime, Collections, progress, and Downloads intact.
- **Share Cards Help & Guides:** Added a dedicated **Share Cards** guide, sharing Quick Help entries, and a **Sharing** troubleshooting category.

---

## Improvements & Fixes

- **Fixed AniSkip v2 `episodeLength` parsing** (now reads `results[i].episodeLength` instead of `results[i].interval.episodeLength`).
- **Improved AniSkip diagnostics:** Separately displays primary vs. `episodeLength=0` probe HTTP status/counts, raw candidate duration diffs, exact rejection reasons, and manual **`Retry`**.
- **Improved MAL ID availability & duration handling:** Refreshes stale pre-`idMal` AniList cache entries, adds a lightweight `idMal` fallback lookup, uses conservative explicit episode-number parsing, and re-queries when settling HLS durations move to a new 5-second bucket.
- **Fixed missing `Up Next` duration fallback:** Replaced a stale `LaunchedEffect` closure with a reactive state update so `Up Next` triggers independently of AniSkip and controls visibility.
- **Unified `Lock / Unlock` position** and renamed the opposite side drawer button to **`Episode List`** (preserving its existing icon and behavior).
- **Fixed Continue Watching recency sorting:** Resuming an older anime reliably moves it to the front and persists across restarts.
- **Distinguished manual skip fallback:** Labeled **`Skip 95s (Manual)`** so it is never confused with an AniSkip match or drawn as fake OP/ED markers.

---

## Known Limitations

- **AniSkip coverage varies:** Timestamp availability and video-edit compatibility depend on crowdsourced AniSkip entries and provider durations.
- **Offline Downloads remain Experimental / Beta:** Compatibility and reliability continue to vary by streaming source and format.

---

## Installation

1. Download **`Yipyip-Otaku-v1.3.1.apk`** attached to the release on Android 8.0 (API 26) or newer.
2. Existing v1.3.0 users can update directly without uninstalling (same signing identity and package ID).
3. Future updates can be checked via **Yipyip → Update**.
