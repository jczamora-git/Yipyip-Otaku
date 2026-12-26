# Releasing Yipyip Otaku

This document describes the complete development, signing, and stable release workflow for **Yipyip Otaku** (`com.jeiziproductions.yipyip.otaku`).

---

## Development Flow

Normal development happens directly on `main`:

1. Changes are committed and pushed to `origin/main`.
2. GitHub Actions (`android-ci.yml`) automatically runs:
   - Gradle wrapper validation
   - Unit tests (`:app:testDebugUnitTest`)
   - Android Lint (`:app:lintDebug`)
   - Debug APK build (`:app:assembleDebug`)
3. A debug APK artifact (`Yipyip-Otaku-debug`) is uploaded to the workflow run.
4. CI **never** publishes a stable release automatically.

---

## One-Time Signing Setup

In-place updates on Android require every official release APK to be signed with the **same** signing key. Never commit a `.jks` or `.keystore` file to Git.

### 1. Generate a Release Keystore (only once)
If you do not already have a release keystore for Yipyip Otaku:

```bash
keytool -genkeypair -v \
  -keystore yipyip-otaku-release.jks \
  -alias yipyip-otaku \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000
```

**Back up `yipyip-otaku-release.jks` and both passwords securely offline.** If the keystore is lost, future releases will not be able to update existing installations in-place.

### 2. Encode the Keystore as Base64
- **Windows (PowerShell):**
  ```powershell
  [Convert]::ToBase64String([IO.File]::ReadAllBytes("yipyip-otaku-release.jks")) | Set-Clipboard
  ```
- **Linux / macOS:**
  ```bash
  base64 -w 0 yipyip-otaku-release.jks
  ```

### 3. Add GitHub Actions Secrets
Open **GitHub Repository → Settings → Secrets and variables → Actions → New repository secret** and add:

| Secret Name | Value |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Base64-encoded keystore contents |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password |
| `ANDROID_KEY_ALIAS` | Key alias (e.g. `yipyip-otaku`) |
| `ANDROID_KEY_PASSWORD` | Key password |

---

## Publishing a Stable Release

### Step 1: Prepare the Version
1. Update `versionCode` (increment monotonically) and `versionName` (`MAJOR.MINOR.PATCH`) in `app/build.gradle.kts`.
   - Keep `applicationId = "com.jeiziproductions.yipyip.otaku"` unchanged.
2. Update `CHANGELOG.md` with a `## [X.Y.Z] - YYYY-MM-DD` section.
3. Commit and push to `origin/main`.
4. Confirm **Yipyip Otaku Android CI** passes on `main`.

### Step 2: Run the Release Workflow
**Option A — Manual (`workflow_dispatch`, recommended):**
1. Go to **Actions → Publish Stable Release → Run workflow**.
2. Enter the version (e.g. `1.0.0`).
3. The workflow validates secrets/version/main membership, builds and signs the APK, verifies signature/package/version with `apksigner` and `aapt2`, generates `SHA256SUMS.txt`, creates the tag **after** verification succeeds, and publishes the GitHub Release in the same run.

**Option B — Tag-based:**
```bash
git tag -a v1.0.0 -m "Yipyip Otaku v1.0.0"
git push origin v1.0.0
```

### Release Artifacts
Each published release contains:
- `Yipyip-Otaku-vX.Y.Z.apk` — signed universal release APK
- `SHA256SUMS.txt` — SHA-256 checksum generated after signing

---

## Versioning Convention

- Format: `vMAJOR.MINOR.PATCH` (`v1.0.0`, `v1.0.1`, `v1.1.0`, `v2.0.0`).
- `versionCode` must strictly increase with every published release.
- `BuildConfig.VERSION_NAME`, the About screen, the in-app updater, the Git tag, the APK filename, and `CHANGELOG.md` all use the same version.

---

## Troubleshooting

- **Missing signing secrets:** Add all four secrets listed above under Repository Secrets.
- **Tag or release already exists:** Bump `versionName` and `versionCode` rather than overwriting an existing stable release.
- **Signature mismatch on device:** Debug builds and differently signed release builds cannot update each other in-place. Uninstall the debug build before installing the first signed release APK.
- **GitHub manual settings not configurable via CLI:** Set repository description, topics, Discussions, and Private Vulnerability Reporting manually in **Settings** on GitHub.
