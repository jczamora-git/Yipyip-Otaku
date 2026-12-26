# CloudStream Engine Status — Yipyip Otaku v0.1.0

Last updated: 2026-12-26

## Pinned Upstream Contract

| Component | Version / Reference |
| --- | --- |
| CloudStream library | `com.github.recloudstream.cloudstream:library-android:4.9.1` |
| Upstream source | `https://github.com/recloudstream/cloudstream` (GPL-3.0) |
| Host `Plugin` superclass | `app/src/main/java/com/lagradost/cloudstream3/plugins/Plugin.kt` (adapted, UI-free) |
| Kotlin / AGP | Kotlin `2.4.21` / AGP `9.5.2` (library-android:4.9.1 metadata declares `kotlin-stdlib:2.4.0`, `kotlin-reflect:2.4.0`) |
| Cryptography | `dev.whyoleg.cryptography:*:0.6.0` (JDK provider) |
| Transitive libs | `NiceHttp:0.4.18`, `jsoup:1.22.1`, `jackson-module-kotlin:2.13.1`, `jackson-databind:2.13.1`, `rhino:1.8.1` |
| Primary test repository | `https://raw.githubusercontent.com/KSHITIJ8473/raghav/builds/repo.json` (target plugin: GoTaku v15) |

## Root Cause of Standalone APK `SetsKt` Failure (Evidence)

Inspection of the existing APK artifacts and R8 release mapping confirmed:

- `app/build.gradle.kts` previously enabled `isMinifyEnabled = true` and `isShrinkResources = true` for `release`.
- Both `app/build/outputs/apk/release/app-release.apk` (4.39 MB, 1 DEX) and `.kodok/dist/com.jeiziproductions.yipyip.otaku-preview.apk` (4.39 MB, 1 DEX, identical build timestamp) were minified by R8.
- `app/build/outputs/mapping/release/usage.txt` and `mapping.txt` show R8:
  - **Removed** `kotlin.collections.SetsKt`, `SetsKt__SetsJVMKt`, `SetsKt__SetsKt`, and `SetsKt___SetsKt`.
  - **Renamed** `kotlin.collections.CollectionsKt -> hw`, `kotlin.jvm.internal.Intrinsics -> te1`, `kotlin.jvm.internal.Reflection -> vw2`, `dev.whyoleg.cryptography.CryptographySystem -> w60`, and `dev.whyoleg.cryptography.providers.jdk.JdkCryptographyProviderContainer -> vg1`.
  - **Renamed** `META-INF/services/*` entries (including `dev.whyoleg.cryptography.CryptographyProviderContainer`) to obfuscated names (`a52`, `af2`, `ck1`, `ld2`, `s60`, `v7`, `x50`).
- `app/build/outputs/apk/debug/app-debug.apk` (20.84 MB, 13 DEXes, non-minified) contains all 11 checked Kotlin, CloudStream, and cryptography classes plus intact `META-INF/services/` descriptors.

**Fix applied:** Aligned `release` with upstream CloudStream by setting `isMinifyEnabled = false` and `isShrinkResources = false` in `app/build.gradle.kts`, and expanded `app/proguard-rules.pro` to preserve required dynamic plugin packages in case minification is ever revisited.

## Build Variant Behavior

| Environment | Minified | `META-INF/services` & `kotlin_builtins` | Recommended Use |
| --- | --- | --- | --- |
| Kodok fast-deploy (`InMemoryDexClassLoader`) | No (uses overlay classloader) | `ServiceLoader` & `kotlin-reflect` resources may be omitted | Rapid UI iteration only |
| Standard `debug` APK (`app-debug.apk`) | No | Intact | Primary CloudStream plugin compatibility testing |
| Standard `release` APK (`app-release.apk`) | No (updated in this repair) | Intact after rebuild | Distribution & release verification |

## Supported Plugin Contract

- `.cs3` archives with `classes.dex`, valid `manifest.json` (`pluginClassName`), and `apiVersion == 1`
- Plugins extending `com.lagradost.cloudstream3.plugins.BasePlugin` or `com.lagradost.cloudstream3.plugins.Plugin`
- Repo-scoped plugin identity (`CloudStreamPluginIdentity.stableKey(repoUrl, internalName)`)
- SHA-256 verification before atomic replacement and again before execution
- Android 14+ read-only archive check prior to `PathClassLoader` loading using the host adapter's classloader as parent
- `MainAPI` registration via `APIHolder.allProviders` and `APIHolder.addPluginMapping`
- `ExtractorApi` registration via `extractorApis`, with identity-based rollback on failure and cleanup on unload
- Typed `CloudStreamAnimeAdapter`:
  - `search(query, page)` with `NotImplementedError` fallback to `search(query)`
  - `getMainPage(page, request)` when `hasMainPage == true`
  - `AnimeLoadResponse` (Sub/Dub variants, season & episode ordering)
  - `TvSeriesLoadResponse`
  - `MovieLoadResponse` (no synthetic episode numbers or seasons)
  - `ExtractorLink` (`allHeaders`, quality, stream type, `audioTracks`) and `SubtitleFile` tracks
  - `MinimalMedia3Player` with HLS, DASH, progressive MIME inference (`.mp4`/`.webm`/`.mkv`), subtitle MIME inference (`.vtt`/`.srt`/`.ass`/`.ssa`), and `OkHttpDataSource` request headers

## Unsupported Host Capabilities (Explicitly Rejected or Omitted)

- Plugins declaring `requiresResources = true` (plugin-specific `Resources` are not mounted yet)
- Upstream `:app`-only classes absent from `library-android:4.9.1`: `CloudflareKiller`, `DdosGuardKiller`, `CommonActivity`, `AcraApplication`, `CloudStreamApp`, `VideoClickAction`
- `MainAPI.quickSearch` and `Latest` listings (not exposed as supported)
- DRM, paywall, or authentication bypasses

## Status Matrix

| Area | Status | Notes |
| --- | --- | --- |
| Release & debug non-minified packaging | **IMPLEMENTED** | Not yet rebuilt (Gradle builds intentionally skipped) |
| Expanded R8 safeguard rules | **IMPLEMENTED** | Safeguard only; release uses `isMinifyEnabled = false` |
| Kotlin runtime & classloader checks (`SetsKt`, chain, build type) | **IMPLEMENTED** | Needs runtime check on rebuilt APK |
| `ServiceLoader`-first, idempotent cryptography init (`0.6.0`) | **IMPLEMENTED** | Thread-safe; avoids duplicate registration |
| Repo-scoped plugin identity & lifecycle persistence | **IMPLEMENTED** | Preserves approval, update detection, and rollback |
| Typed `CloudStreamAnimeAdapter` (`Movie`, Sub/Dub, `allHeaders`, `audioTracks`) | **IMPLEMENTED** | Includes 60s `load()` cache across details -> episodes |
| Media3 MIME inference & player keying | **IMPLEMENTED** | Not yet verified against live authorized stream |
| Diagnostic Dashboard (`FUNCTIONAL` vs `LOADED`, build info, classloader chain) | **IMPLEMENTED** | Keeps existing 4-tab layout |
| Regression tests (`CloudStreamAnimeAdapterTest`, `CloudStreamLifecycleAndIdentityTest`) | **IMPLEMENTED / NOT RUN** | Written; not executed because Gradle was not run |
| GoTaku v15 end-to-end runtime test | **NOT TESTED** | Pending user-initiated APK build & device install |

## Known Limitations

- `load()` cache is in-memory per adapter instance (60s TTL, cleared on refresh/unload).
- Existing downloaded `.cs3` files stored under legacy `<internalName>.cs3` names are still read during repository refresh but copied to `<stableKey>.cs3` in `cs3_readonly` when loaded.
- `AudioFile` in `library-android:4.9.1` carries `url` and `headers` without a language tag, so mapped `AudioTrack.language` defaults to `"und"`.
- Historical logs are not persisted across process restarts; the Logs tab explicitly labels entries as current-process events.
- `.cs3` plugins execute in-process and are **not** sandboxed. Keep explicit user approval and SHA-256 verification enforced.

## Verification Commands (Run Manually)

```powershell
# 1. Run JVM unit tests (includes new CloudStream regression tests)
.\gradlew.bat testDebugUnitTest

# 2. Build non-minified debug APK for CloudStream plugin testing
.\gradlew.bat assembleDebug

# 3. Build non-minified release APK to verify standalone packaging
.\gradlew.bat assembleRelease

# 4. Install debug APK onto connected Android 14 device/emulator
adb install -r app\build\outputs\apk\debug\app-debug.apk
```
