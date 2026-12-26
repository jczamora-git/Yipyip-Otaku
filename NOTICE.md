# Third-Party Notices & Provenance

**Yipyip Otaku** (`com.jeiziproductions.yipyip.otaku`) is licensed under the **GNU General Public License v3.0 (GPL-3.0)** (see [LICENSE](LICENSE)) to maintain license compatibility with the integrated CloudStream plugin runtime.

## Integrated Upstream & Transitive Components

| Component | Repository / Artifact | License | Purpose |
| --- | --- | --- | --- |
| CloudStream library | `com.github.recloudstream.cloudstream:library-android:4.9.1` (`https://github.com/recloudstream/cloudstream`) | **GPL-3.0** | Host plugin API/ABI (`MainAPI`, `BasePlugin`, `APIHolder`, `ExtractorLink`) |
| CloudStream `Plugin` base class | `app/src/main/java/com/lagradost/cloudstream3/plugins/Plugin.kt` (adapted, UI-free) | **GPL-3.0** | Android `Plugin : BasePlugin()` superclass required by `.cs3` plugins |
| NiceHttp | `com.github.Blatzar:NiceHttp:0.4.11` | Apache 2.0 | HTTP client wrapper used by CloudStream plugins |
| jsoup | `org.jsoup:jsoup:1.18.3` | MIT | HTML parser used by CloudStream plugins |
| Jackson Kotlin / Databind | `com.fasterxml.jackson.module:jackson-module-kotlin:2.13.1`, `jackson-databind:2.13.1` | Apache 2.0 | JSON serialization used by CloudStream plugins (pinned <= 2.13.1 for Android API compatibility) |
| OkHttp / Media3 / Coil / Coroutines | AndroidX & Square | Apache 2.0 | Networking, playback, image rendering, concurrency |
| Mihon / Tachiyomi extension conventions | `https://github.com/mihonapp/mihon` | Apache 2.0 | Manga extension manifest discovery & clean-room adapter interface |

## Isolation Boundaries
- CloudStream UI, navigation, and player screens are **not** included.
- `Yipyip Otaku` keeps its own Jetpack Compose UI, `SourceRouter`, Media3 player, and `com.jeiziproductions.yipyip.otaku` application ID.
- CloudStream interaction is isolated inside `com.jeiziproductions.yipyip.otaku.core.cloudstream.*`.
- Original `Yipyip` (`jeizi-ytprem`) and `Yipyip Drama` (`yipyip-drama`) repositories are separate and untouched.

## Distribution Compliance Note
Any binary APK distribution of Yipyip Otaku that links against `recloudstream/cloudstream` GPL-3.0 components must:
1. Include the GPL-3.0 `LICENSE` text and this `NOTICE.md`.
2. Provide access to the complete corresponding source code of the combined application under GPL-3.0.
3. Preserve upstream copyright notices and clearly state modifications.
