# Building Yipyip Otaku from Source

## Prerequisites

- **JDK 21** (required by `kotlin { jvmToolchain(21) }`)
- **Android SDK** with **Compile SDK 37** and Build-Tools installed
- **Gradle 9.9.1** (provided automatically via the included wrapper)

## Local Debug Build

### Windows (PowerShell)
```powershell
.\gradlew.bat :app:assembleDebug
```

### Linux / macOS
```bash
./gradlew :app:assembleDebug
```

Output APK: `app/build/outputs/apk/debug/app-debug.apk`

## Running Unit Tests

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

## Installing Locally

```powershell
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Environment Notes

- `local.properties` (containing your local `sdk.dir`) is ignored by Git and should never be committed.
- Release builds require the environment variables `ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` (see [RELEASING.md](RELEASING.md)).
