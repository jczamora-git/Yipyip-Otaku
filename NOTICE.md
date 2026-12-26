# Third-Party Notices & Provenance

**Yipyip Otaku** (`com.jeiziproductions.yipyip.otaku`) is licensed under the **GNU General Public License v3.0 (GPL-3.0)** (see [LICENSE](LICENSE)) to maintain license compatibility with the integrated CloudStream plugin runtime.

## Bundled Dependencies

| Component | Repository / Artifact | License | Purpose |
| --- | --- | --- | --- |
| CloudStream library | `com.github.recloudstream.cloudstream:library-android:4.9.1` (`https://github.com/recloudstream/cloudstream`) | **GPL-3.0** | Host plugin API/ABI (`MainAPI`, `BasePlugin`, `APIHolder`, `ExtractorLink`) |
| CloudStream `Plugin` & bridge stubs | `app/src/main/java/com/lagradost/cloudstream3/` (adapted, UI-free) | **GPL-3.0** | Minimal host runtime shims required by `.cs3` plugins |
| AndroidX Core / Lifecycle / Activity | `androidx.core:core-ktx:1.18.0`, `lifecycle-*:2.10.0`, `activity-compose:1.12.0` | Apache 2.0 | Android platform & lifecycle support |
| Jetpack Compose & Material 3 | `androidx.compose:compose-bom:2025.05.00`, `material3:1.3.2` | Apache 2.0 | Declarative Android UI toolkit |
| AndroidX Media3 | `androidx.media3:media3-*:1.7.1` | Apache 2.0 | Video playback (ExoPlayer, HLS, DASH, OkHttp DataSource, SubtitleView) |
| Kotlin Coroutines & Reflect | `kotlinx-coroutines-*:1.10.2`, `kotlin-reflect:2.4.21` | Apache 2.0 | Concurrency and runtime reflection |
| OkHttp | `com.squareup.okhttp3:okhttp:4.12.0` | Apache 2.0 | HTTP networking and GitHub Releases updater |
| Coil | `io.coil-kt.coil3:coil-compose:3.3.0`, `coil-network-okhttp:3.3.0` | Apache 2.0 | Image loading |
| Gson | `com.google.code.gson:gson:2.11.0` | Apache 2.0 | JSON runtime dependency required by certain CloudStream plugins |
| Jackson Kotlin / Databind | `com.fasterxml.jackson.module:jackson-module-kotlin:2.13.1`, `jackson-databind:2.13.1` | Apache 2.0 | JSON serialization used by CloudStream plugins |
| NiceHttp | `com.github.Blatzar:NiceHttp:0.4.18` | Apache 2.0 | HTTP client wrapper used by CloudStream plugins |
| jsoup | `org.jsoup:jsoup:1.22.1` | MIT | HTML parser used by CloudStream plugins |
| Rhino | `org.mozilla:rhino:1.8.1` | MPL-2.0 | JavaScript engine declared by `library-android:4.9.1` |
| cryptography-kotlin | `dev.whyoleg.cryptography:*:0.6.0` | Apache 2.0 | Cryptography provider declared by `library-android:4.9.1` |

## Clear Distinction of Non-Bundled Items
- **Optional Downloaded Extensions:** Third-party `.cs3` plugins are **not** bundled with Yipyip Otaku and are fetched/loaded only upon explicit user action and trust approval. Each extension carries its own license and terms.
- **External Metadata Services:** Anime discovery metadata is queried from the public **AniList GraphQL API**. Yipyip Otaku is not affiliated with or endorsed by AniList.
- **Design Inspirations:** Visual hierarchy, branding philosophy, and UI organization were inspired independently by original Yipyip (`jeizi-ytprem`), minimalist rounded UI conventions, and structured anime catalogs. No proprietary branding or unrelated application code is bundled.
- **Icons & Branding Assets:** `Yipyip Otaku Monochrome Logo.png`, `design/*.svg`, and vector icons in `OtakuIcons.kt` are original project assets.

## Isolation Boundaries
- CloudStream UI, navigation, and player screens are **not** included.
- `Yipyip Otaku` keeps its own Jetpack Compose UI, `SourceRouter`, Media3 player, and `com.jeiziproductions.yipyip.otaku` application ID.
- CloudStream interaction is isolated inside `com.jeiziproductions.yipyip.otaku.core.cloudstream.*` and minimal bridges under `com.lagradost.cloudstream3.*`.

## GPL-3.0 Distribution Compliance Note
Any binary APK distribution of Yipyip Otaku that links against `recloudstream/cloudstream` GPL-3.0 components must:
1. Include or make accessible the full GPL-3.0 [LICENSE](LICENSE) text and this `NOTICE.md`.
2. Provide access to the complete corresponding source code of the combined application under GPL-3.0 (via this GitHub repository and release tags).
3. Preserve upstream copyright notices and clearly state modifications.

*Note on upstream CloudStream license variant:* Verify upstream `recloudstream/cloudstream` `LICENSE` before re-licensing any derived files; this repository ships the standard GPL-3.0 license text (`Version 3, 29 June 2007`).
