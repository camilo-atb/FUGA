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
| Reference device | Motorola edge 60 fusion, Android 16 (API 36), listed as `device` (authorized) by `adb devices -l` |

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

## `:domain` module and test stack (task 2.1 part, 4.x)

`:domain` is plain Kotlin/JVM (plugin `org.jetbrains.kotlin.jvm`, no Android plugin). `:app` does not depend on it yet. Versions were checked against Maven Central metadata (`maven-metadata.xml`) on the build date; "newest" is what the metadata listed then.

| Component | Version | Why |
|---|---|---|
| Kotlin Gradle plugin `org.jetbrains.kotlin.jvm` | 2.2.10 | Same version as the Kotlin that AGP 9.1.1 uses and as the Compose compiler plugin. Exists on Maven Central (newest listed: 2.5.0-Beta2). Declared once in `gradle/libs.versions.toml` and loaded `apply false` in the root build so `:app` and `:demo-feed` still resolve. Both `:app:assembleDebug` and `:demo-feed:assembleDebug` build with it. |
| JUnit Jupiter (via `junit-bom`) | 5.13.4 | Exists on Maven Central (newest listed: 6.1.3). Conservative, widely used line; not tried against 6.x. |
| JUnit Platform launcher | from the BOM | Needed at runtime by Gradle with Jupiter. |
| Kotest property (`io.kotest:kotest-property`) | 5.9.1 | DD7. Exists on Maven Central (newest listed: 6.2.6). 5.9.1 was chosen as the last 5.x release; 6.x was not tried. |
| kotlinx-coroutines-core (tests only) | 1.10.2 | Exists on Maven Central (newest listed: 1.11.0). Needed to run Kotest `checkAll` from JUnit. |
| Java/Kotlin target | 17 | Same as `:app`. JDK 21 (JBR) runs Gradle. |

Run the domain tests (PowerShell, repository root; redirect output because shell output can be garbled):

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat :domain:test --console=plain > scratch\dom-test.txt 2>&1
```

Observed: first `:domain:compileKotlin` took about 1 min 32 s (daemon start and plugin resolution); a later full `:domain:test` run took 28 s; `:app:assembleDebug :demo-feed:assembleDebug` took 6 min 34 s on that run.

## Increment B additions (`:app`, 8 November 2026)

Versions were read from `dl.google.com/dl/android/maven2/.../maven-metadata.xml` on this date and pinned in `gradle/libs.versions.toml`. Newest stable listed in brackets; the conservative line was chosen and not tried against the newer one.

| Component | Version | Why |
|---|---|---|
| `androidx.navigation:navigation-compose` | 2.9.8 | Main navigation [newest 2.10.2]. |
| `androidx.appcompat:appcompat` | 1.7.1 | Per-app language backport for API 29 to 32 and `AppCompatDelegate.setApplicationLocales`; `MainActivity` extends `AppCompatActivity` and uses a `Theme.AppCompat.DayNight.NoActionBar` theme [newest 1.8.0]. On API 33+ it delegates to the platform `LocaleManager`. |
| `androidx.compose.material:material-icons-core` | from the Compose BOM | Core icon set only (no extended set). |
| `androidx.compose.ui:ui-test-junit4`, `ui-test-manifest` | from the Compose BOM | `androidTest` navigation test (compiles; needs a device to run). |
| `androidx.test.ext:junit` | 1.3.0 | androidTest [newest listed 1.4.0-alpha03]. |
| `androidx.test:runner` | 1.7.0 | androidTest [newest listed 1.8.0-alpha03]. |
| JUnit Jupiter (same BOM as `:domain`) | 5.13.4 | `:app` JVM tests. |

The merged debug manifest still holds only the self-defined `com.fuga.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (see Observed notes). AppCompat adds one non-exported, disabled service (`AppLocalesMetadataHolderService`).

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

## Increment C additions (8 November 2026)
| Component | Version | Why |
|---|---|---|
| `androidx.datastore:datastore-preferences` | 1.2.1 | Onboarding progress and Theme_Mode. Google Maven metadata listed 1.3.0 as newest stable; 1.2.1 (last 1.2.x) was chosen as the conservative line and 1.3.0 was not tried. |

Battery exemption: the onboarding and Home open the settings LIST (`ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS`), which needs no permission. The direct request dialog needs `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, which is not declared (D12 open). Manifest permissions now: `PACKAGE_USAGE_STATS` (`tools:ignore="ProtectedPermissions"`) and `POST_NOTIFICATIONS`.

## Increment D additions (9 November 2026)

Versions read from Maven metadata on this date (`repo1.maven.org` for KSP and Robolectric, `dl.google.com` for Room). Newest listed is in brackets.

| Component | Version | Why |
|---|---|---|
| KSP plugin `com.google.devtools.ksp` | 2.3.12 | Since 2.3.0 the version no longer follows Kotlin. 2.3.1 added AGP 9 built-in Kotlin support, and 2.3.10 fixed R-class resolution with built-in Kotlin. [2.3.13 is newest, but its release notes report a regression with concurrent KSP runs, so it was skipped.] |
| `androidx.room` (runtime, ktx, compiler, Gradle plugin) | 2.8.5 | Latest stable patch [newest stable]. The Room Gradle plugin exports the schema to `app/schemas` (task 3.3). |
| `org.robolectric:robolectric` (tests only) | 4.16.1 | Runs the Room and Compose tests on the JVM without a device [4.17 stable and 4.18-beta-1 listed; not tried]. `robolectric.properties` pins SDK 35. |
| `org.junit.vintage:junit-vintage-engine` (tests only) | from `junit-bom` 5.13.4 | Robolectric tests are JUnit 4; the vintage engine runs them on the JUnit Platform next to the Jupiter tests. |
| `androidx.test:core` (tests only) | 1.7.0 | `ApplicationProvider` in Robolectric tests. |
| `kotlinx-coroutines-test` (tests only) | 1.10.2 | Same version as the existing coroutines dependency. |
| Compose `ui-test-junit4` (unit tests) | from the Compose BOM | Robolectric Compose tests (it was already used for androidTest). |


No new dependency in Increment E. `androidx.room:room-testing` 2.8.5 (`MigrationTestHelper`) was tried on 14 Nov 2026 and not kept: on Robolectric the unit-test source set cannot see the exported schema JSON as assets, and adding the schemas to the main assets would ship them in the APK. The migration test uses a real SQLite database instead (see `MigrationTest`).

`testOptions.unitTests.isIncludeAndroidResources = true` was added for Robolectric. The merged debug manifest keeps exactly the same permissions as in Increment C.

### Second machine: owner's work PC (no Android Studio)

Set up on 9 November 2026 to work without the phone:

- JDK: Eclipse Temurin 17.0.21+9, installed with `winget install EclipseAdoptium.Temurin.17.JDK`, at `C:\Program Files\Eclipse Adoptium\jdk-17.0.21.9-hotspot`.
- Android SDK: command-line tools only, at `%LOCALAPPDATA%\Android\Sdk`. Installed with `sdkmanager` and with the licenses accepted:
  - `platform-tools`
  - `platforms;android-36`
  - `build-tools;36.0.0`
- `JAVA_HOME` and `ANDROID_HOME` are set as user environment variables. `local.properties` holds `sdk.dir` (git-ignored).
- No emulator and no system image. Instrumented tests cannot run on this PC.
- Downloads: `Invoke-WebRequest` in Windows PowerShell 5.1 was extremely slow because of its progress bar; `curl.exe` fetched the 153 MB command-line tools in about 15 s.

Observed timings:
- Baseline before Increment D, `:domain:test :app:testDebugUnitTest :app:assembleDebug` (second run, cache warm): 58 s, green.
- `:domain:test :app:assembleDebug` right after adding Room and KSP (their download included): 5 min 48 s.
- `:domain:test :app:testDebugUnitTest :app:assembleDebugAndroidTest` with the cache warm: 2 min 52 s. The first Robolectric run also downloads the SDK 35 android-all jar.

Release signing: see `docs/release-signing.md`. `assembleRelease` builds unsigned unless signing data is supplied from outside the repository.
