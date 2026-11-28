# Release signing

Status: the release build type is prepared. **No keystore exists yet.** The owner creates it later, outside the repository.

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
Create the folder `%USERPROFILE%\.fuga-signing\` first.

## Where to keep it
- The keystore in `%USERPROFILE%\.fuga-signing\` (protected by your Windows account), plus a second copy on an external drive or in encrypted cloud storage.
- The passwords in a password manager.
- Never in the repository, chat, screenshots or the README. `.gitignore` already blocks `*.jks`, `*.keystore`, `*.p12`, `signing.properties`, `keystore.properties`.

## Build signed (variables live only in this PowerShell session)
```
$env:FUGA_KEYSTORE_FILE="$env:USERPROFILE\.fuga-signing\fuga-release.jks"
$env:FUGA_KEY_ALIAS="<ALIAS>"
$s = Read-Host "Keystore password" -AsSecureString
$env:FUGA_KEYSTORE_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($s))
$s = Read-Host "Key password" -AsSecureString
$env:FUGA_KEY_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($s))
.\gradlew.bat :app:assembleRelease
```
Type the passwords at your own prompt, not in a saved script. Close the window afterwards.
Alternative: Android Studio, Build > Generate Signed Bundle / APK, using the same keystore.

## Verify
```
& "$env:LOCALAPPDATA\Android\Sdk\build-tools\<version>\apksigner.bat" verify --print-certs app\build\outputs\apk\release\app-release.apk
```
It must print one signer certificate and no errors.

## Data safety (read before installing anything)
- The phone has the **debug** build, signed with the debug key. A release APK signed with a new key **cannot be installed over it**: Android refuses with `INSTALL_FAILED_UPDATE_INCOMPATIBLE`.
- The only way is to uninstall the debug app, which **deletes all FUGA data on the phone**. Nothing in this project uninstalls automatically, and nothing should.
- For the demo choose on purpose:
  - (a) Keep recording with the debug build. Data stays.
  - (b) Clean install of the release build, after the owner approves cleaning the data (see `docs/demo-data-cleanup.md`).
- GitHub Release APK: the **signed release** is preferred. A debug APK uses the shared debug key and is debuggable, so `run-as` can read the app data on a phone with USB debugging. It is acceptable only if the owner prefers it for simplicity; say so in the release notes.

## If the key is lost
Restore the backup. Without it, an APK signed with a new key installs only after uninstalling the old one (data lost), and Play-style updates are impossible. Create a new key, keep both backups, and tell users to reinstall.
