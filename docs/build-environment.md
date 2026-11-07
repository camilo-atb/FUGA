# Build environment (task 1.1)

Observed on 7 November 2026. Values marked "observed" were read from the machine; values marked "official" come from the Android developer pages listed under Sources.

## Machine (observed)

| Item | Value |
|---|---|
| Android Studio | `C:\Program Files\Android\Android Studio` (bundled JBR) |
| JDK used for Gradle | JBR OpenJDK 21.0.10 (`C:\Program Files\Android\Android Studio\jbr`) |
| `java`, `JAVA_HOME`, `ANDROID_HOME` | not set globally; set per command |
| Android SDK | `%LOCALAPPDATA%\Android\Sdk`; platforms 34, 35, 36, 36.1; build-tools 35.0.0, 36.0.0, 36.1.0, 37.0.0 |
| adb | 37.0.0 at `%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe` (not on PATH) |
| Cached Gradle distributions | `gradle-8.14.3-all`, `gradle-9.3.1-all` in `%USERPROFILE%\.gradle\wrapper\dists` |
| Reference device | Motorola edge 60 fusion, serial `ZY22LRP2DG`, Android 16 (API 36), listed as `device` (authorized) by `adb devices -l` |

## Chosen combination

| Component | Version | Why |
|---|---|---|
| Android Gradle Plugin | 9.1.1 | Latest stable 9.1.x. Its minimum Gradle (9.3.1) matches a distribution already cached. Supports API 37 and lower, so compileSdk 36 is covered. |
| Gradle | 9.3.1 (`-all` distribution, via the wrapper) | Minimum and default Gradle for AGP 9.1.1. |
| JDK | 21.0.10 (Android Studio JBR) | AGP 9.1.1 requires JDK 17 as the minimum and default. JDK 21 is above the minimum; the build succeeded with it. Java/Kotlin bytecode target is set to 17. |
| SDK Build Tools | 36.0.0 (installed) | Minimum and default for AGP 9.1.1. |
| Kotlin | 2.2.10 | AGP 9 compiles Kotlin itself (built-in Kotlin), so `org.jetbrains.kotlin.android` is not applied. 2.2.10 is the minimum and default Kotlin Gradle plugin for AGP 9.1.1. The Compose compiler plugin version must equal the Kotlin version, so `org.jetbrains.kotlin.plugin.compose` is pinned to 2.2.10 in `gradle/libs.versions.toml`. I did not independently print the resolved Kotlin version; the build compiled with these declarations. |
| Compose BOM | 2026.01.00 | Conservative choice. The newest BOM (2026.09.00) is built against newer Kotlin and was not tried. Compose and Material 3 compiled and ran on the device with this BOM. |
| activity-compose | 1.12.4 | Stable release available on Google Maven. |

### Why not AGP 9.5 or 9.4

AGP 9.4 and 9.5 require Gradle 9.6.0, which is not cached and would need a download. The installed Android Studio (AI-261, "Quail") is documented as supporting AGP up to 9.3 or 9.4 depending on the patch release, so 9.1.1 is inside its range. No functional reason to move up was found. Revisit only for a concrete need.

## How to run Gradle

PowerShell, from the repository root:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat :demo-feed:assembleDebug :app:assembleDebug
```

`local.properties` (git-ignored) holds `sdk.dir`. Create it on a new machine; it is never committed.

Install and launch with the full adb path:

```powershell
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb install -r demo-feed\build\outputs\apk\debug\demo-feed-debug.apk
& $adb install -r app\build\outputs\apk\debug\app-debug.apk
& $adb shell am start -n com.fuga.demofeed/.FeedActivity
& $adb shell am start -n com.fuga.app/.MainActivity
```

## Observed notes

- The first Gradle run prints a warning that the SDK XML is newer than the reading tool understands. The build is not affected.
- The first full build of both modules took about 6 min 50 s (dependency download included).
- Compose dependencies add a self-defined permission `<applicationId>.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` to the merged manifest (it appears in `aapt2 dump permissions`). It is not a platform permission and it is not INTERNET. The merged-manifest check in task 2.6 must treat it explicitly (allow it or remove it with `tools:node="remove"`).

## Sources

- AGP 9.1.1 release notes (minimum Gradle 9.3.1, JDK 17, Build Tools 36.0.0, KGP 2.2.10, API 37): https://developer.android.com/build/releases/agp-9-1-0-release-notes
- AGP to Gradle table and Android Studio to AGP table: https://developer.android.com/build/releases/about-agp
- AGP 9.5 compatibility (Gradle 9.6.0): https://developer.android.com/build/releases/gradle-plugin
- Built-in Kotlin in AGP 9: https://developer.android.com/build/migrate-to-built-in-kotlin
- Compose Compiler Gradle plugin (version equals the Kotlin version): https://developer.android.com/develop/ui/compose/compiler
- Version listings: https://dl.google.com/dl/android/maven2/ (AGP, Compose BOM, activity-compose) and https://repo1.maven.org/maven2/org/jetbrains/kotlin/plugin/compose/
