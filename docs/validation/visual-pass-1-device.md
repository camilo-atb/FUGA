# Visual pass 1: device checklist

**No physical check in this list was performed. The device was not touched in this pass** (no adb, no install, no settings change). Every row is NOT verified on the device until the owner runs it and writes the real result under it. Do not record a result that was not observed. Do not note package names, Intention text or Space names.

Reference device: Motorola Edge 60 Fusion, Android 16. Build: the commit that contains the visual pass (see `git log`).

## Visual pass 1 checks (all NOT verified on the device)
1. Home states and tonal surfaces in light theme: ready/active, stopped, restricted, usage access missing, setup pending, notifications off, no Intention, no apps. Each card has an icon and text; one filled button per state. Result: NOT verified on the device.
2. The same in dark theme. Result: NOT verified on the device.
3. Demo marker on top of Home (and still above every main screen) with the new surfaces. Result: NOT verified on the device.
4. Empty states in English: Intentions (create action), Spaces (register action only with NFC on), History (no action). Result: NOT verified on the device.
5. Empty states in Spanish, same points. Result: NOT verified on the device.
6. Contrast by eye in sunlight and at low brightness (tinted state and Intention cards, outlined buttons, icons). Result: NOT verified on the device.
7. 200 % font on Home and the empty states: no clipping, text wraps, the primary action is reachable. Result: NOT verified on the device.
8. TalkBack order on Home (heading, state, Intention, apps, notifications, hint) and on the empty states (heading, sentence, action); icons are not announced. Result: NOT verified on the device.
9. Side rail in landscape (height below 480 dp): the six destinations are reachable. Result: NOT verified on the device.
10. Theme System/Light/Dark and Language System/English/Español still switch live. Result: NOT verified on the device.

## Adjustment checks after visual pass 1 (PC only, all NOT verified on the device)
The device was not touched in the adjustment step either. Stop detection is now an outlined action while detection is active.
11. Home, detection active, light and dark: the state card has no filled button; Stop detection is outlined and easy to press. Result: NOT verified on the device.
12. Home, detection stopped: Start detection is still the one filled button. Result: NOT verified on the device.
13. Empty states in English and Spanish, with the new layout. Result: NOT verified on the device.
14. 200 % font on Home: the active state's Stop action wraps and stays reachable. Result: NOT verified on the device.
15. Side rail in landscape (height below 480 dp): the six destinations are reachable. Result: NOT verified on the device.
16. TalkBack on Home: the state heading, its body and the Stop action are announced in that order. Result: NOT verified on the device.
17. Arrival card, vibration, silent mode, Do Not Disturb, system vibration off, app closed and rotation during an Arrival: the owner runs them in the PENDING list below (A19 to A22 and the rest). Result: NOT verified on the device.

## PENDING: checks the owner could not run (from `increment-b3-arrival-device.md` and the haptic work)
- A19: haptic once when an Arrival is recorded. PENDING.
- A20: no haptic on an unregistered, weak or duplicate read. PENDING.
- A21: TalkBack announces the Arrival message once. PENDING.
- A22: silent mode, Do Not Disturb and touch vibration off. PENDING.
- Arrival card visible for about 2 s. PENDING.
- Read with the app closed. PENDING.
- Rotation during an Arrival. PENDING.