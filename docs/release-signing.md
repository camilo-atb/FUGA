# Release signing

Status (1 Dec 2026): the release build type is prepared, the owner created the keystore (`C:\Users\USER\.fuga-signing\fuga-release.jks`, alias `fuga`, two copies, one off the PC) and signed both APKs. See "Signed APKs (1 Dec 2026)" at the end. The keystore stays outside the repository and must not be regenerated.

## Words you need
- **Keystore**: one file (`.jks`) that holds your signing key. Anyone with the file and its password can publish apps as you.
- **Key alias**: the name of the key inside the keystore (for example `fuga`). A keystore can hold several keys.
- Android only accepts an update if it is signed with the **same key** as the installed app. Lose the key and nobody can update FUGA from that APK line; it would have to be a new app. Back it up.

## What the build reads (nothing is stored in the repo)
In order:
1. Environment variables `FUGA_KEYSTORE_FILE`, `FUGA_KEYSTORE_PASSWORD`, `FUGA_KEY_ALIAS`, `FUGA_KEY_PASSWORD` (all four).
2. A properties file with the keys `storeFile`, `storePassword`, `keyAlias`, `keyPassword`. Its path comes from env `FUGA_SIGNING_FILE`, `-PfugaSigning=<path>`, or `fuga.signing.file=<path>` in `~/.gradle/gradle.properties`.

With none of these, `assembleRelease` produces `app-release-unsigned.apk`. Debug builds, tests and lint never need signing data. Incomplete data fails with a message that names the missing item, never its value.
Release settings: no minify, no resource shrinking, not debuggable. Same `applicationId` (`com.fuga.app`) as debug; no suffix.

## Create the key (later, once)
Run in PowerShell. keytool **asks** for the passwords; never type them on the command line.
```
& "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -v -keystore "$env:USERPROFILE\.fuga-signing\fuga-release.jks" -alias <ALIAS> -keyalg RSA -keysize 4096 -validity 10000
```
Create the folder `%USERPROFILE%\.fuga-signing\` first (outside the repository `C:\Users\USER\Documents\kiroween`). Meaning of the options: `-keyalg RSA -keysize 4096` is the key type and size; `-validity 10000` is the validity in days (about 27 years); `-alias` is the key name, which you will use later as `FUGA_KEY_ALIAS`. keytool also asks for your name and organization: they go inside the certificate that anyone can read in the APK, so write only what you are happy to make public. With the default keystore format (PKCS12) the key password is the same as the keystore password; use that same value for `FUGA_KEY_PASSWORD`. Do this once, only after the owner decides to publish; the agent never runs this command.

## Where to keep it
Keep **two copies** of the keystore file, in two different places, and keep it **outside the repository** in all of them:
1. The working copy in your user folder, `%USERPROFILE%\.fuga-signing\` (protected by your Windows account).
2. A backup copy: an external drive or USB stick kept offline, or an encrypted archive (for example a password-protected archive of the `.jks`) in cloud storage. An unencrypted copy in a cloud folder is not acceptable: the file plus its password is the whole identity of the app.
The two passwords and the alias go in a **password manager** (not in a text file, a chat, a screenshot or the README). Write the alias next to the file name in the manager entry.

## Do not lose the password
- Save the password in the manager **before** you create the key; copy it from there into the keytool prompt. Do not rely on memory.
- After creating the key, test it once: run the `keytool -list` command below with the saved password. If it fails, create the key again before anything is signed with it.
- Keep the backup copy and its password entry separate from the working copy, so one accident cannot take both.
```
& "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -list -keystore "$env:USERPROFILE\.fuga-signing\fuga-release.jks"
```

## Make sure Git cannot take it
The keystore is outside the repository, so Git does not see it. As a second barrier:
- `.gitignore` blocks `*.jks`, `*.keystore`, `*.p12`, `signing.properties` and `keystore.properties` (lines 16 to 22). Check it with `git check-ignore -v fuga-release.jks` (it must print the `*.jks` rule) and `git ls-files "*.jks" "*.keystore" "*.p12"` (it must print nothing).
- `.kiro\hooks\scripts\check-privacy.ps1` (hook `privacy-check`) fails if the main build declares INTERNET or if source or build files hold URLs or a literal secret such as `password = "..."`. It does **not** look for keystore files by name, so the `.gitignore` check above is the barrier for the file itself. The Gradle file reads the passwords from environment variables or an external properties file; it never contains them.
- Before every push: `git status --short` must show no `.jks` and no `signing.properties`.

## If you lose the keystore or its password
**Warning:** Android only accepts an update signed with the same key as the installed app. Without the keystore (or its password) you cannot publish an update signed with the same key: users would have to uninstall FUGA (losing their data) and install a new build signed with a new key, and Play-style updates are impossible. If it happens: restore the backup first; otherwise create a new key, keep both backups, and tell users to reinstall. Make the two backups before the first signed APK exists.

## Build signed (variables live only in this PowerShell session)
```
$env:FUGA_KEYSTORE_FILE="$env:USERPROFILE\.fuga-signing\fuga-release.jks"
$env:FUGA_KEY_ALIAS="<ALIAS>"
$s = Read-Host "Keystore password" -AsSecureString
$env:FUGA_KEYSTORE_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($s))
$s = Read-Host "Key password" -AsSecureString
$env:FUGA_KEY_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($s))
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:assembleRelease
```
The signed file is `app\build\outputs\apk\release\app-release.apk`. If the variables are incomplete, the build stops and names the missing variable (never its value). Type the passwords at your own prompt, not in a saved script. Close the window afterwards.
Alternative: Android Studio, Build > Generate Signed Bundle / APK, using the same keystore.

The unsigned build is `app-release-unsigned.apk`. For the Release, give the signed file a clear name: copy it to `fuga-1.0.0.apk` (see "Demo feed APK" for the second file). The tools below live in `%LOCALAPPDATA%\Android\Sdk\build-tools\<version>\` (this PC has 35.0.0, 36.0.0, 36.1.0 and 37.0.0; all tools below were found in 36.1.0 and 37.0.0).

## Check the APK
Set the variables once for the session:
```
$bt = "$env:LOCALAPPDATA\Android\Sdk\build-tools\37.0.0"
$apk = "app\build\outputs\apk\release\app-release.apk"
```
1. **Signature.** It must print one signer, its SHA-256 digest and no errors; keep the digest as a record of the signing key:
```
& "$bt\apksigner.bat" verify --print-certs $apk
```
2. **Not debuggable.** Nothing may match (a debuggable APK prints `application-debuggable`):
```
& "$bt\aapt2.exe" dump badging $apk | Select-String "debuggable"
```
3. **Permissions, no INTERNET.** The list must hold only `PACKAGE_USAGE_STATS`, `POST_NOTIFICATIONS`, `NFC`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE` and the AndroidX self-defined `com.fuga.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (not a platform permission; see `docs/build-environment.md`). Any `android.permission.INTERNET` is a failure. The same command on the unsigned release APK was run read-only on 29 Nov 2026 and printed exactly that list:
```
& "$bt\aapt2.exe" dump permissions $apk
& "$bt\aapt2.exe" dump permissions $apk | Select-String "INTERNET"
```
(The second command must print nothing. `apkanalyzer manifest permissions` gives the same list if you have the command-line tools installed; they are not on this PC.)
4. **SHA-256 of the APK file**, for the Release notes. Compute it after the final build and write it in the notes together with the file name; if the APK is rebuilt, compute it again:
```
(Get-FileHash $apk -Algorithm SHA256).Hash
```
5. **Version.** `aapt2 dump badging` prints `versionName='1.0.0'` and `versionCode='1'`, which must match the tag `v1.0.0`.

## Data safety: installing over the debug build (read before installing anything)
- The phone has the **debug** build, signed with the debug key. A release APK signed with a new key **cannot be installed over it**: Android refuses with `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, so `adb install -r` cannot be used.
- The only way is `adb uninstall com.fuga.app`, which **deletes ALL FUGA data on the phone** (Intentions, Spaces, History, Stays, settings). Make the read-only backup and get the owner's approval first (`docs/demo-data-cleanup.md`, option 2). The agent never uninstalls or installs on its own, and nothing in this project uninstalls automatically.
- For the demo choose on purpose:
  - (a) Keep recording with the debug build. Data stays.
  - (b) Clean install of the release build, after the owner approves cleaning the data (see `docs/demo-data-cleanup.md`).
- GitHub Release APK: the **signed release** is preferred. A debug APK uses the shared debug key and is debuggable, so `run-as` can read the app data on a phone with USB debugging. It is acceptable only if the owner prefers it for simplicity; say so in the release notes.

## Demo feed APK (second file of the Release)

**What it is.** `:demo-feed` is FUGA's own small feed app, with no third-party brand, so the judges can test detection without observing a real social app. Data read from `settings.gradle.kts`, `demo-feed/build.gradle.kts` and its manifest (29 Nov 2026):

| Item | Value |
|---|---|
| Gradle module | `:demo-feed` (included in `settings.gradle.kts`) |
| applicationId | `com.fuga.demofeed` |
| versionName / versionCode | `0.1.0` / `1` |
| Build types | Only the default `debug` and `release`. `release` is defined (`isMinifyEnabled = false`) and has **no signing configuration**, so `assembleRelease` always gives `demo-feed-release-unsigned.apk`. The environment variables of `:app` do not apply to it. |
| Permissions | None declared in its manifest. The merged debug manifest holds only the AndroidX self-defined `com.fuga.demofeed.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. **No INTERNET.** |
| Backup | `allowBackup="false"` |
| Built so far | Only `demo-feed-debug.apk` exists on this PC. The release APK has not been built. |

The build is not changed for this. Two options for the Release:

- **Option A (recommended): sign the release APK with the same key as FUGA, using `apksigner`.** No code or Gradle change; the same key, one identity.
- **Option B: attach `demo-feed-debug.apk`.** Debuggable and signed with the shared debug key. Acceptable for a test helper only if the notes say so (warning below).

### Build both APKs
```
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:assembleRelease :demo-feed:assembleRelease
```
(Set the `FUGA_*` variables first, as in "Build signed", so `:app` comes out signed. `:demo-feed` still comes out unsigned.) Outputs:
- `app\build\outputs\apk\release\app-release.apk` (signed) -> copy as `fuga-1.0.0.apk`.
- `demo-feed\build\outputs\apk\release\demo-feed-release-unsigned.apk` -> sign as `fuga-demo-feed-0.1.0.apk` (the file name carries the module version `0.1.0`; the Release tag is `v1.0.0`).

### Sign the demo feed with the same key (Option A)
`apksigner` asks for the password at its own prompt; do not type it in the command.
```
$bt = "$env:LOCALAPPDATA\Android\Sdk\build-tools\37.0.0"
$in = "demo-feed\build\outputs\apk\release\demo-feed-release-unsigned.apk"
& "$bt\zipalign.exe" -c -v 4 $in
& "$bt\apksigner.bat" sign --ks "$env:USERPROFILE\.fuga-signing\fuga-release.jks" --ks-key-alias "<ALIAS>" --out "fuga-demo-feed-0.1.0.apk" $in
```
If `zipalign -c` reports the file as not aligned, run `zipalign.exe -p -f 4 $in aligned.apk` and sign `aligned.apk` instead (align **before** signing). Keep the output outside the repository tree or in an ignored folder; do not commit APKs.

### Check the demo feed APK
```
$apk2 = "fuga-demo-feed-0.1.0.apk"
& "$bt\apksigner.bat" verify --print-certs $apk2
& "$bt\aapt2.exe" dump badging $apk2 | Select-String "debuggable|package:"
& "$bt\aapt2.exe" dump permissions $apk2
& "$bt\aapt2.exe" dump permissions $apk2 | Select-String "INTERNET"
(Get-FileHash $apk2 -Algorithm SHA256).Hash
```
Expected: one signer whose digest equals the one of `fuga-1.0.0.apk`; no `application-debuggable`; `package: name='com.fuga.demofeed' versionCode='1' versionName='0.1.0'`; permissions only `com.fuga.demofeed.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`; the INTERNET search prints nothing. These are the expected values from the sources, not measured on a built release APK yet.

### Warning if Option B is used
The debug APK is debuggable and uses the shared debug key, so on a phone with USB debugging `run-as` can read its data (it holds none that matters: the demo feed stores nothing). Say in the notes that it is a test helper and that its signature differs from FUGA's.

### Two APKs, record both
Compute the SHA-256 of **each** file after the final build and write both in the Release notes (`docs/release-devpost-checklist.md`). Rebuilding changes the hash; compute again.

## Pre-check of the unsigned release APKs (29 Nov 2026)

Read-only check, no keystore, no `FUGA_*` variables (0 in the session before building). Command: `gradlew.bat :app:assembleRelease :demo-feed:assembleRelease` (BUILD SUCCESSFUL), then `aapt2` 37.0.0 and `zipalign` 37.0.0. Nothing was installed, signed or published, and the phone was not touched. Built from the code frozen on 29 Nov 2026.

| Item | `app-release-unsigned.apk` (FUGA) | `demo-feed-release-unsigned.apk` (Demo Feed) |
|---|---|---|
| Package | `com.fuga.app` | `com.fuga.demofeed` |
| versionName / versionCode | `1.0.0` / `1` | `0.1.0` / `1` |
| minSdkVersion / targetSdkVersion | 29 / 36 | 29 / 36 |
| `application-debuggable` in `dump badging` | Absent (nothing printed) | Absent (nothing printed) |
| Permissions (`dump permissions`) | `android.permission.PACKAGE_USAGE_STATS`, `POST_NOTIFICATIONS`, `NFC`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, and the AndroidX self-defined `com.fuga.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (declared and used) | Only the AndroidX self-defined `com.fuga.demofeed.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (declared and used) |
| `android.permission.INTERNET` | None (0 matches) | None (0 matches) |
| `zipalign -c -v 4` | Not run (the Gradle build signs and aligns FUGA when it is signed) | `Verification successful` (exit code 0): already aligned, so it can be signed as is |

Both lists equal the expected ones in the sections above. **The signature and the final SHA-256 do not exist yet:** they are computed after signing, from the final files `fuga-1.0.0.apk` and `fuga-demo-feed-0.1.0.apk` (a signed file has a different hash from the unsigned one; do not publish the unsigned hashes). The only difference with the signed FUGA APK should be the signature block.

## Signed APKs (1 Dec 2026)

The owner built and signed both APKs in his own session from commit `e278336` (its code equals the approved build `0b93084`). The agent verified them read-only with `apksigner` and `aapt2` from build-tools 37.0.0. Location, outside the repository: `C:\Users\USER\fuga-release\`. Keystore: `C:\Users\USER\.fuga-signing\fuga-release.jks`, alias `fuga` (no password is recorded anywhere in the repository).

| Item | `fuga-1.0.0.apk` (FUGA) | `fuga-demo-feed-0.1.0.apk` (Demo Feed) |
|---|---|---|
| Signature | Verified, 1 signer, scheme v2 | Verified, 1 signer, scheme v3 |
| Signer certificate SHA-256 | `638fbdd8e898e515e6c80753d4d8031e4270a8d6ed7694b3b75610b71998aa2a` | Same certificate |
| Package | `com.fuga.app` | `com.fuga.demofeed` |
| versionName / versionCode | `1.0.0` / `1` | `0.1.0` / `1` |
| minSdk / targetSdk | 29 / 36 | 29 / 36 |
| Debuggable | No | No |
| Permissions | `PACKAGE_USAGE_STATS`, `POST_NOTIFICATIONS`, `NFC`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, and the internal `com.fuga.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | Only the internal `com.fuga.demofeed.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` |
| `android.permission.INTERNET` | 0 | 0 |
| File SHA-256 | `9DA8BD1FE04637D897FDA21145B844F5A46C3FF40483F37B9384195BE2D4BDA4` | `88473D36AD93C93014819F115FEFF6A3B0330871B5039C7228BFC9C9395D8C17` |

Notes:
- The certificate holds the owner's name (CN/OU/O) and L/ST = Bogotá, C=CO. The owner accepted that this is public.
- `apksigner` also wrote `fuga-demo-feed-0.1.0.apk.idsig` (scheme v4 signature). It is **not** attached to the Release (owner decision); only the two `.apk` files are.
- The Demo Feed has no icon of its own (`icon=''`), so Android shows its default icon; the app is named "Demo Feed".
- Not done yet, pending the owner's confirmation: the tag `v1.0.0`, the GitHub Release, making the repository public, and the clean install of the signed FUGA on the phone (it deletes all app data). The repository stays private.
