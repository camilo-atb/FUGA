# B3 part 2, History: device validation checklist
Reference device: Motorola Edge 60 Fusion, Android 16. **Nothing in this file has been run on the device.** Every row is "NOT verified on the device" until the owner or the agent runs it and writes the real result under it. Do not record a result that was not observed.

What was built (PC, JVM and Robolectric tests only): the local History (one list of Invitation records and visits, newest first), the "Demo" label, "Intention deleted" and "Space removed", delete-all with a confirmation, 90-day retention on app open and on the first monitor cycle of each local day, plain local counts (no screen). No Room change (version stays 7). See `docs/current-status.md`, `design.md` "History as built" and `decisions.md` 9.6.

Rules while testing: do not print the device serial, tokens, hashes or Intention text. Reading the database from the PC is read-only (a copy). The device still holds 3 test Invitation records and a daily count of 3 (20 Nov 2026) that the owner wants to clean before the demo: delete-all removes the records but, by design, NOT the daily count or the Pause.

## Setup
1. Install the build with `adb install -r` (data kept). Expected: `PRAGMA user_version` stays 7; the earlier rows are unchanged. Result: NOT verified on the device.
2. Have at least one Space linked to an active Intention, NFC on, and (for the mixed list) one accepted Invitation followed by a tag read. Demo_Mode may be needed to get Invitations (the limits still apply).

## Checks
| # | Check | Expected | Result |
|---|---|---|---|
| H1 | Open History with no Invitation records and no Arrivals (after a clean install or after H8) | Neutral empty state ("No records yet"); no delete action | NOT verified on the device |
| H2 | Open History with the existing records, a visit linked to an accepted Invitation and a visit with no Invitation | One list, newest first, Invitations and visits mixed; times in the phone's zone; a linked visit says "After an Invitation"; no counts, charts or scores anywhere | NOT verified on the device |
| H3 | Make records in Demo_Mode and others with Demo_Mode off | Only the Demo records and visits carry the "Demo" label | NOT verified on the device |
| H4 | (A13 of the Arrival checklist) Delete the Space of an existing visit, then open History | The visit stays with its time and says "Space removed"; no other entry changed; registering a new Space with the same name does not change that visit | NOT verified on the device |
| H5 | Delete an Intention that a record chose, then open History | That record says "Intention deleted"; an archived Intention still shows its text | NOT verified on the device |
| H6 | An Invitation whose app is observed, and one whose app was never in the list | The first shows the app label; the second says "an observed app"; no package name appears anywhere | NOT verified on the device |
| H7 | Press "Delete the History", then Cancel (and also back / tap outside) | Nothing changes, no message | NOT verified on the device |
| H8 | Press "Delete the History", then Delete | Empty state and the message "The History was deleted."; Intentions, Spaces, observed apps and tags unchanged; `limit_state` unchanged (daily count, Pause) | NOT verified on the device |
| H9 | Retention: set a copy of the test records back by more than 90 days (for example with the database copy on a debug device, or by changing the device date only if the owner accepts it) and reopen the app | Records older than 90 days are removed on app open; a record exactly at the limit stays. Record the method used | NOT verified on the device |
| H10 | Retention in the service: leave detection on across local midnight | The first committed cycle of the new day runs the check (observe through the effect on old records, not through logs) | NOT verified on the device |
| H11 | TalkBack on: swipe through the list | Each row is one stop that reads time, kind, response, app and Intention or Space in one sentence; the delete dialog reads its title, text and two buttons; the result message is announced politely | NOT verified on the device |
| H12 | Font scale 200 % | Rows and the dialog are fully readable, nothing is clipped, the list scrolls | NOT verified on the device |
| H13 | Dark theme | Rows, empty state and dialog are readable with enough contrast | NOT verified on the device |
| H14 | Side rail (landscape, less than 480 dp of height) | History is reachable from the rail and the list scrolls | NOT verified on the device |
| H15 | Change the time zone (or cross a daylight-saving change) with records present | The same records show their new local times; order and content do not change; nothing is deleted by the change | NOT verified on the device |
| H16 | Spanish language setting | All texts of the screen and the dialog are in Spanish and neutral | NOT verified on the device |

## Notes for the owner
- Delete-all and retention never reset the daily limit or a Pause (`decisions.md` 9.6, point 1). The confirmation says so.
- Delete-all while a Session that already produced an Invitation is still open, followed by a process restart, could allow one more Invitation for that Session (`decisions.md` 9.6, point 3). It is listed for your decision.
- A record still waiting for its response is not listed and is not deleted.
