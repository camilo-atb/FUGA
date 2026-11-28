# Demo data cleanup

A checklist of what to clean on the demo phone before recording the video. **Nothing here has been executed.** Each action needs the owner's approval first. Do not write the owner's Intention text, Space names, the device serial or any token in this file or in the repository.

Why clean: the phone holds test records from development (Invitations, Arrivals, test Spaces, test Intentions). The video must show real data, but not leftover test noise or private text.

## Decide first

| Question | If yes | If no |
|---|---|---|
| Are the existing Intention, Space and tag good enough for the video? | Keep them. Clean only the History and the demo limits. | Edit them in the app (see below). |
| Is a completely fresh start wanted (also shows the first launch)? | Clean install (last row of the table). | Use the targeted actions. |

## Actions

| What | How (in the app) | What it changes | Warning |
|---|---|---|---|
| Old Invitations and Arrivals in History | History screen, overflow menu, "Delete the History", confirm | Deletes the Invitation records and the Arrivals | **Irreversible.** Intentions, Spaces, observed apps and their settings, and tags are not deleted. The normal daily limit counter and any Pause are **not** reset by this action. |
| Demo limits (cap 6 a day, quiet hours, pause, "Not now" count) | Settings, Demo mode, "Reset demo limits", confirm | Clears only the Demo counters | History, Arrivals, Intentions, Spaces, apps and your own (normal) limits stay. This is a separate action from the History deletion. |
| Test Spaces | Spaces screen, row overflow menu, "Delete", confirm | Removes the Space. Arrivals already noted are kept as "Space removed" | **A deleted Space needs its tag registered again** (touch the tag in "Register a Space"). Delete the History afterwards if the "Space removed" rows should not show. |
| Test Intentions | Intentions screen, overflow menu, "Archive" or "Delete" | Archive hides it from Invitations. Delete erases it from this phone | Delete cannot be undone. Rows in the History that used it show "Intention removed". An active Intention is required for an Invitation. |
| Observed apps | Observed apps screen, switch off the apps not needed | Keeps the configuration of deselected apps | Only the neutral `:demo-feed` should be observed in the video, so no other app's name appears. |
| Everything | Uninstall FUGA, install the build again | Deletes all data: Intentions, Spaces, History, settings and limits | **Loses everything.** Tags are not erased: they hold a token and will be reported as not registered until you register them again. The first launch steps (usage access, notifications) repeat. |

## Recommended order (needs approval of each step)

1. Owner decides: keep or replace the Intention and the Space for the video.
2. Owner approves deleting the History. Run "Delete the History".
3. Run "Reset demo limits".
4. If test Spaces other than the one for the video exist, owner approves deleting them.
5. Check the observed apps list.
6. Do one dry run and look at History: it should be empty before the take, and contain the Invitation and the Arrival after it.

## Do not

- Do not edit the database with adb or delete app data from outside FUGA. Use the app's own actions.
- Do not commit database copies, screenshots with private text or `.validation-scratch/` files.
- Do not record the owner's Intention text if it is private. Use a neutral Intention for the take.
