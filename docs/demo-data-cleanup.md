# Demo data cleanup

A checklist of what to clean on the demo phone before recording the video (the order of the steps is in `docs/delivery-runbook.md`, block 7). **Nothing here has been executed.** Each action needs the owner's approval first. Do not write the owner's Intention text, Space names, the device serial or any token in this file or in the repository.

Why clean: the phone holds test records from development (Invitations, Arrivals, test Spaces, test Intentions). The video must show real data, but not leftover test noise or private text.

**Safe cleanup starts with the read-only backup** (section "Read-only backup before any cleanup", below). **Nothing in this file is executed without the explicit confirmation of the owner**, step by step. The agent never deletes, uninstalls, installs or edits data on the phone.

## Decide first

| Question | If yes | If no |
|---|---|---|
| Are the existing Intention, Space and tag good enough for the video? | Keep them. Clean only the History and the demo limits. | Edit them in the app (see below). |
| Is a completely fresh start wanted (also shows the first launch)? | Clean install (last row of the table). | Use the targeted actions. |

## Actions

| What | How (in the app) | What it changes | Warning |
|---|---|---|---|
| Old Invitations, Arrivals and closed Stays in History | History screen, overflow menu, "Delete the History", confirm | Deletes the Invitation records, the Arrivals and the **closed** Stays ("Ratos") | **Irreversible.** An **active** Stay is not deleted (end it first with "End the stay"). Intentions, Spaces, observed apps and their settings, tags, and the daily limits and any Pause are **not** deleted or reset by this action. |
| An active Stay | Home or the stay screen, "End the stay" | Closes it (`ended_by = MANUAL`) and writes its duration | The Stay then appears in the History; delete the History afterwards if it must not show. |
| Demo mode | Settings, Demo mode switch off | Back to the normal Threshold and limits | Demo records already made keep their "Demo" label until the History is deleted. |
| Demo limits (cap 6 a day, quiet hours, pause, "Not now" count) | Settings, Demo mode, "Reset demo limits", confirm | Clears only the Demo counters | History, Arrivals, Intentions, Spaces, apps and your own (normal) limits stay. This is a separate action from the History deletion. |
| Test Spaces | Spaces screen, row overflow menu, "Delete", confirm | Removes the Space. Arrivals already noted are kept as "Space removed" | **A deleted Space needs its tag registered again** (touch the tag in "Register a Space"). Delete the History afterwards if the "Space removed" rows should not show. |
| Test Intentions | Intentions screen, overflow menu, "Archive" or "Delete" | Archive hides it from Invitations. Delete erases it from this phone | Delete cannot be undone. Rows in the History that used it show "Intention removed". An active Intention is required for an Invitation. |
| Observed apps | Observed apps screen, switch off the apps not needed | Keeps the configuration of deselected apps | Only the neutral `:demo-feed` should be observed in the video, so no other app's name appears. |
| Everything | Uninstall FUGA, install the build again | Deletes all data: Intentions, Spaces, History, settings and limits | **Loses everything.** Tags are not erased: they hold a token and will be reported as not registered until you register them again. The first launch steps (usage access, notifications) repeat. |

## Recommended order (needs approval of each step)

1. **Read-only backup first** (debug build only; section below). Nothing is deleted before it exists and the owner has checked the files are not 0 bytes.
2. Owner decides: keep or replace the Intention and the Space for the video.
3. Owner approves deleting the History. Run "Delete the History".
4. Run "Reset demo limits".
5. If test Spaces other than the one for the video exist, owner approves deleting them.
6. Check the observed apps list.
7. Do one dry run and look at History: it should be empty before the take, and contain the Invitation and the Arrival after it.

## Do not

- Do not edit the database with adb or delete app data from outside FUGA. Use the app's own actions.
- Do not commit database copies, screenshots with private text or `.validation-scratch/` files.
- Do not record the owner's Intention text if it is private. Use a neutral Intention for the take.

## Two options for the owner (nothing here is executed by the agent)

**No step below is run without the owner's explicit approval, and nothing is deleted before the backup in the next section exists.** The agent only prepares the text; the owner types the commands and taps the buttons.

### Option 1: clean from inside the app (data of the same install stays)
Use it when you keep the debug build for the video.
1. Back up first (next section).
2. End any active Stay ("End the stay").
3. History, overflow menu, "Delete the History", confirm. This deletes Invitations, Arrivals and closed Stays. It does **not** delete the limits (daily counter, Pause) nor an active Stay.
4. Rename or delete test Spaces and Intentions by hand (the rows above). A deleted Space needs its tag registered again.
5. Settings, Demo mode: use "Reset demo limits" (with its confirmation) before the take; switch Demo mode **off** after the recording.
6. Check the observed apps list: only the neutral `:demo-feed`.

### Option 2: clean install (all data is lost)
Use it when you install the **signed release** (needed anyway: the release APK cannot be installed over the debug build, see `docs/release-signing.md`, "Data safety: installing over the debug build").
1. Back up first (next section).
2. Owner approves the uninstall: `adb uninstall com.fuga.app` (or uninstall from the phone). **ALL FUGA data is lost**: Intentions, Spaces, Stays, History, settings and limits. The NFC tags keep their token and must be registered as Spaces again.
3. Install the signed APK (`adb install fuga-1.0.0.apk`, the copy of `app\build\outputs\apk\release\app-release.apk`) and, for the video, the signed `fuga-demo-feed-0.1.0.apk` (its debug version on the phone has another key: uninstall `com.fuga.demofeed` too, it holds no data). Repeat the first launch steps (usage access, notifications, optional battery and NFC), write a neutral Intention, register the tag as a Space.
4. This also gives the video a real first launch.

## Read-only backup before any cleanup (debug build only)
Only a debuggable build allows `run-as`; the signed release does not, so do this **before** installing the release. It only reads. Save outside the repository (for example `%USERPROFILE%\fuga-backup\`) and never commit it. The copies contain your Intention and Space text.
```
New-Item -ItemType Directory -Force "$env:USERPROFILE\fuga-backup" | Out-Null
cmd /c "adb exec-out run-as com.fuga.app cat databases/fuga.db > %USERPROFILE%\fuga-backup\fuga.db"
cmd /c "adb exec-out run-as com.fuga.app cat databases/fuga.db-wal > %USERPROFILE%\fuga-backup\fuga.db-wal"
cmd /c "adb exec-out run-as com.fuga.app cat databases/fuga.db-shm > %USERPROFILE%\fuga-backup\fuga.db-shm"
cmd /c "adb exec-out run-as com.fuga.app cat files/datastore/fuga_settings.preferences_pb > %USERPROFILE%\fuga-backup\fuga_settings.preferences_pb"
```
Use `cmd /c` so the redirection does not corrupt the binary (Windows PowerShell 5.1 re-encodes `>`). The `-wal` file holds recent writes not yet merged into `fuga.db`; a file that `cat` cannot find prints an error and may be empty (delete it). Check that the files are not 0 bytes. This backup is for reading on a PC (for example with a SQLite viewer); FUGA has no import, so it does not restore the data to the phone.
