# B3 part 2, History: device validation checklist

> Note (F12, 28 Nov 2026): the app now says Arrival / Llegada instead of visit / Visita. Mentions of "visit" below are the wording at the time of the checks.
Reference device: Motorola Edge 60 Fusion, Android 16. **Part of this file was run on the device on 21 Nov 2026 (agent side, see the rows marked Verified or Partial); every other row is not verified.** Every row is "NOT verified on the device" until the owner or the agent runs it and writes the real result under it. Do not record a result that was not observed.

What was built (PC, JVM and Robolectric tests only): the local History (one list of Invitation records and visits, newest first), the "Demo" label, "Intention deleted" and "Space removed", delete-all with a confirmation, 90-day retention on app open and on the first monitor cycle of each local day, plain local counts (no screen). No Room change (version stays 7). See `docs/current-status.md`, `design.md` "History as built" and `decisions.md` 9.6.

Rules while testing: do not print the device serial, tokens, hashes or Intention text. Reading the database from the PC is read-only (a copy). The device still holds 3 test Invitation records and a daily count of 3 (20 Nov 2026) that the owner wants to clean before the demo: delete-all removes the records but, by design, NOT the daily count or the Pause.

## Setup
1. Install the build with `adb install -r` (data kept). Expected: `PRAGMA user_version` stays 7; the earlier rows are unchanged. Result: **Verified on the device, with a different version** (Build ed403ca (code of 7b70032), 21 Nov 2026, phone time 12:42 to 12:55, agent side (no tag, no session).) This build also contains the Demo profile, so the version is 8 (the device was at 5 before): Intention 1, observed apps 2, Spaces 5, Invitation records 3, `limit_state` 1 row: all digests equal before and after.
2. Have at least one Space linked to an active Intention, NFC on, and (for the mixed list) one accepted Invitation followed by a tag read. Demo_Mode may be needed to get Invitations (the limits still apply).

## Checks
| # | Check | Expected | Result |
|---|---|---|---|
| H1 | Open History with no Invitation records and no Arrivals (after a clean install or after H8) | Neutral empty state ("No records yet"); no delete action | NOT verified on the device |
| H2 | Open History with the existing records, a visit linked to an accepted Invitation and a visit with no Invitation | One list, newest first, Invitations and visits mixed; times in the phone's zone; a linked visit says "After an Invitation"; no counts, charts or scores anywhere | **VERIFIED for one linked visit and its Invitation on the device** (22 Nov 2026 owner-assisted run). The screenshot showed the new Demo visit at 1:56 pm, "After an Invitation", and the corresponding Demo accepted Invitation at 1:49 pm with the app label and the approved Intention. NOT verified: an unlinked visit, full mixed-list ordering beyond this observed pair, or the remaining H2 presentation details. |
| H3 | Make records in Demo_Mode and others with Demo_Mode off | Only the Demo records and visits carry the "Demo" label | **Partial.** (Build ed403ca (code of 7b70032), 21 Nov 2026, phone time 12:42 to 12:55, agent side (no tag, no session).) All three records have `demo` = 1 in the database and all three show the "Demo" label. NOT verified: that a record with `demo` = 0 has no label (the device has none). |
| H4 | (A13 of the Arrival checklist) Delete the Space of an existing visit, then open History | The visit stays with its time and says "Space removed"; no other entry changed; registering a new Space with the same name does not change that visit | NOT verified on the device |
| H5 | Delete an Intention that a record chose, then open History | That record says "Intention deleted"; an archived Intention still shows its text | NOT verified on the device |
| H6 | An Invitation whose app is observed, and one whose app was never in the list | The first shows the app label; the second says "an observed app"; no package name appears anywhere | **Partial.** (Build ed403ca (code of 7b70032), 21 Nov 2026, phone time 12:42 to 12:55, agent side (no tag, no session).) The records of the observed demo feed show the app label and no package name. NOT verified: the "an observed app" case for an app that is not in the list. |
| H7 | Press "Delete the History", then Cancel (and also back / tap outside) | Nothing changes, no message | **Verified on the device** (Build ed403ca (code of 7b70032), 21 Nov 2026, phone time 12:42 to 12:55, agent side (no tag, no session).) "Eliminar el Historial" opened the dialog (title, text that says Intentions, Spaces, observed apps, tags are kept and that the daily limit and any Pause stay, buttons Cancelar and Eliminar). Cancelar closed it; a second time the system back closed it. The list still had the three records and a database copy has equal digests (`invitation_record`, `limit_state`, Intention, Spaces, observed apps). Delete was never pressed. Tap outside was not tried. |
| H8 | Press "Delete the History", then Delete | Empty state and the message "The History was deleted."; Intentions, Spaces, observed apps and tags unchanged; `limit_state` unchanged (daily count, Pause) | NOT verified on the device |
| H9 | Retention: set a copy of the test records back by more than 90 days (for example with the database copy on a debug device, or by changing the device date only if the owner accepts it) and reopen the app | Records older than 90 days are removed on app open; a record exactly at the limit stays. Record the method used | NOT verified on the device |
| H10 | Retention in the service: leave detection on across local midnight | The first committed cycle of the new day runs the check (observe through the effect on old records, not through logs) | NOT verified on the device |
| H11 | TalkBack on: swipe through the list | Each row is one stop that reads time, kind, response, app and Intention or Space in one sentence; the delete dialog reads its title, text and two buttons; the result message is announced politely | NOT verified on the device |
| H12 | Font scale 200 % | Rows and the dialog are fully readable, nothing is clipped, the list scrolls | NOT verified on the device |
| H13 | Dark theme | Rows, empty state and dialog are readable with enough contrast | NOT verified on the device |
| H14 | Side rail (landscape, less than 480 dp of height) | History is reachable from the rail and the list scrolls | NOT verified on the device |
| H15 | Change the time zone (or cross a daylight-saving change) with records present | The same records show their new local times; order and content do not change; nothing is deleted by the change | NOT verified on the device |
| H16 | Spanish language setting | All texts of the screen and the dialog are in Spanish and neutral | **Partial.** (Build ed403ca (code of 7b70032), 21 Nov 2026, phone time 12:42 to 12:55, agent side (no tag, no session).) The phone language is Spanish: the History screen and the delete dialog were in Spanish and neutral (no mission, success or penalty wording). NOT verified: the result message and the empty state in Spanish; switching the app language. |

## Notes for the owner
- Delete-all and retention never reset the daily limit or a Pause (`decisions.md` 9.6, point 1). The confirmation says so.
- Delete-all while a Session that already produced an Invitation is still open, followed by a process restart, could allow one more Invitation for that Session (`decisions.md` 9.6, point 3). It is listed for your decision.
- A record still waiting for its response is not listed and is not deleted.

## Update 22 Nov 2026: owner-assisted session, read-only baseline

Build observed: ed403ca (code 7b70032, Room 8), existing installation; device time 13:06–13:22. The read-only baseline verified Room integrity, 1 Intention, 2 observed apps, 5 Spaces, 3 Invitation records, 0 Arrivals, one normal limit row and zero Demo limit rows. No History action was performed because the onboarding remained pending and the requested session did not authorize completing or resetting it. H1–H16 therefore remain **NOT VERIFIED**, except the previously recorded rows above. Delete History was not pressed.


## Update 22 Nov 2026: owner-assisted B3 main flow

Build observed: ed403ca (code 7b70032, Room 8), Motorola Edge 60 Fusion, existing installation. After the owner accepted the approved Intention from the Demo Invitation and read Space 1, the History screenshot visibly showed the new Demo visit at 1:56 pm, the relation "After an Invitation", and the corresponding Demo accepted Invitation at 1:49 pm with the demo feed label and the approved Intention. Existing older records remained. H2 is **VERIFIED for this observed linked visit and Invitation**. An unlinked visit and the other H2 presentation conditions were not observed and remain unverified.

Read-only inspection found four Invitation records (two accepted, one not_now, one later, no ignored or pending) and exactly one Arrival. No History delete, Space delete, Intention delete or Demo reset action was performed. No device time or time zone was changed. Detection was stopped and Demo_Mode was turned off after validation. H4–H5 and H8–H15 remain **NOT VERIFIED**; H16 remains partial.


## Update 21 Nov 2026: short Arrival follow-up, History scope

The follow-up round did not open or modify History. It added five new Arrivals through the requested Space 1 reads, including one row for the two-read debounce pair and one row for the read followed by rotation. The final read-only copy reported 6 Arrivals total, with exactly 1 Invitation-linked Arrival; the four Invitation records and both limit-state rows were unchanged by the reads. No History, Space or Intention deletion was performed, and no reset action was used.

H2 remains **VERIFIED only for the previously observed linked visit and Invitation**. No new History presentation result was collected in this round. The neutral Arrival message was not observed; this does not change the existing History result. TalkBack, 200% font, dark theme, side rail and time-zone checks remain **NOT VERIFIED** or **PARTIAL** as marked above. Detection and Demo_Mode remained off at restoration.
