# DISPOSABLE. PoC-1 scenario driver. Usage: .\poc1.ps1 -Part A|B|C|D
# Every part starts its own probe poll (1 s, Demo threshold 15 s, tolerance 30 s), runs a bounded scripted timeline,
# stops the poll and pulls the labelled event log into scratch\raw (git-ignored).
# Ground truth = device-clock timestamp of each scripted adb action (marks file).
param([string]$Part = 'A')
. "$PSScriptRoot\h.ps1"

function Brk([string]$sc, $r) {   # session break: screen off then on, back to Home (screen off ends a Session)
    Act $sc $r BREAK_OFF 'input keyevent 223'; Start-Sleep 3
    Act $sc $r BREAK_ON 'input keyevent 224'; Start-Sleep 2
    Act $sc $r BREAK_HOME (Home); Start-Sleep 2
}

SetMarks (Join-Path $raw "poc1-$Part-marks.tsv")
$out = "poc1-$Part.tsv"
Conditions "PoC1-$Part start" | Set-Content (Join-Path $raw "poc1-$Part-cond.json")
"wake: $(Wake)" | Add-Content (Join-Path $raw "poc1-$Part-cond.json")

if ($Part -in 'A','B') {
    ProbeRm $out
    Probe poll @('--el','interval','1000','--el','thresh','15000','--el','tol','30000','--es','out',$out)
    Start-Sleep 3
    Act SETUP 0 HOME (Home); Start-Sleep 2
}

if ($Part -eq 'A') {
    # S1: 5 minutes continuous use of the observed app, one swipe every 20 s
    Act S1 1 OBS_LAUNCH (Obs); Start-Sleep 20
    for ($i = 0; $i -lt 14; $i++) { Act S1 1 SWIPE (Swipe); Start-Sleep 20 }
    Act S1 1 SCREEN_OFF 'input keyevent 223'; Start-Sleep 3
    Act S1 1 SCREEN_ON 'input keyevent 224'; Start-Sleep 2
    Act S1 1 HOME (Home); Start-Sleep 2
    # S1b: 60 s continuous, 5 reps, each ends by screen off
    for ($r = 1; $r -le 5; $r++) {
        Act S1b $r OBS_LAUNCH (Obs); Start-Sleep 20
        Act S1b $r SWIPE (Swipe); Start-Sleep 20
        Act S1b $r SWIPE (Swipe); Start-Sleep 20
        Act S1b $r SCREEN_OFF 'input keyevent 223'; Start-Sleep 3
        Act S1b $r SCREEN_ON 'input keyevent 224'; Start-Sleep 2
        Act S1b $r HOME (Home); Start-Sleep 2
    }
    # S2: observed app <-> the probe app, 5 reps (gaps ~3 s, inside tolerance)
    for ($r = 1; $r -le 5; $r++) {
        Act S2 $r OBS (Obs); Start-Sleep 4
        Act S2 $r PROBE_APP "am start -n $PROBE/.ProbeActivity"; Start-Sleep 3
    }
    Brk S2 0
    # S3: observed app <-> second app (system Settings), 5 reps
    for ($r = 1; $r -le 5; $r++) {
        Act S3 $r OBS (Obs); Start-Sleep 4
        Act S3 $r SECOND_APP 'am start -n com.android.settings/.Settings'; Start-Sleep 3
    }
    Brk S3 0
    # S4: home press and return, 5 reps (5 s away)
    for ($r = 1; $r -le 5; $r++) {
        Act S4 $r OBS (Obs); Start-Sleep 4
        Act S4 $r HOME (Home); Start-Sleep 5
    }
    Brk S4 0
    # S5: screen off with the observed app in the foreground, then on (no lock), 5 reps; each ends the Session
    for ($r = 1; $r -le 5; $r++) {
        Act S5 $r OBS (Obs); Start-Sleep 8
        Act S5 $r SCREEN_OFF 'input keyevent 223'; Start-Sleep 6
        Act S5 $r SCREEN_ON 'input keyevent 224'; Start-Sleep 3
        Act S5 $r HOME (Home); Start-Sleep 2
    }
    # S6: brief interruptions simulated with adb (a real incoming call cannot be simulated), 5 reps each, ~4 s
    $ints = @(
        @('S6a_shade', 'cmd statusbar expand-notifications', 'cmd statusbar collapse'),
        @('S6b_quicksettings', 'cmd statusbar expand-settings', 'cmd statusbar collapse'),
        @('S6c_recents', 'input keyevent 187', ''),
        @('S6d_dialer_ui', 'am start -a android.intent.action.DIAL', '')
    )
    foreach ($it in $ints) {
        for ($r = 1; $r -le 5; $r++) {
            Act $it[0] $r OBS (Obs); Start-Sleep 4
            Act $it[0] $r INTERRUPT $it[1]; Start-Sleep 4
            if ($it[2]) { Act $it[0] $r INTERRUPT_END $it[2]; Start-Sleep 2 }
        }
        Act $it[0] 9 OBS_BACK (Obs); Start-Sleep 4
        Brk $it[0] 0
    }
}

if ($Part -eq 'E') {
    # Re-run of S1b (2 extra reps), S2 and S3 after a ground-truth mark was lost in part A (reader collision on the marks file).
    ProbeRm $out
    Probe poll @('--el','interval','1000','--el','thresh','15000','--el','tol','30000','--es','out',$out)
    Start-Sleep 3
    Act SETUP 0 HOME (Home); Start-Sleep 2
    for ($r = 6; $r -le 7; $r++) {
        Act S1b $r OBS_LAUNCH (Obs); Start-Sleep 20
        Act S1b $r SWIPE (Swipe); Start-Sleep 20
        Act S1b $r SWIPE (Swipe); Start-Sleep 20
        Act S1b $r SCREEN_OFF 'input keyevent 223'; Start-Sleep 3
        Act S1b $r SCREEN_ON 'input keyevent 224'; Start-Sleep 2
        Act S1b $r HOME (Home); Start-Sleep 2
    }
    for ($r = 1; $r -le 5; $r++) {
        Act S2 $r OBS (Obs); Start-Sleep 4
        Act S2 $r PROBE_APP "am start -n $PROBE/.ProbeActivity"; Start-Sleep 3
    }
    Brk S2 0
    for ($r = 1; $r -le 5; $r++) {
        Act S3 $r OBS (Obs); Start-Sleep 4
        Act S3 $r SECOND_APP 'am start -n com.android.settings/.Settings'; Start-Sleep 3
    }
    Brk S3 0
    Start-Sleep 35
    Probe stop @(); Start-Sleep 3
    Pull $out | Out-Null
}

if ($Part -eq 'B') {
    # S7: leave (Home) and return after intended gaps; actual gaps come from the marks and the event timestamps
    foreach ($gap in 10, 25, 28, 30, 32, 35, 45) {
        for ($r = 1; $r -le 3; $r++) {
            Act "S7_gap$gap" $r OBS (Obs); Start-Sleep 5
            Act "S7_gap$gap" $r LEAVE_HOME (Home); Start-Sleep $gap
            Act "S7_gap$gap" $r RETURN (Obs); Start-Sleep 5
            Act "S7_gap$gap" $r SCREEN_OFF 'input keyevent 223'; Start-Sleep 3
            Act "S7_gap$gap" $r SCREEN_ON 'input keyevent 224'; Start-Sleep 2
            Act "S7_gap$gap" $r HOME (Home); Start-Sleep 2
        }
    }
}

if ($Part -eq 'C') {
    # S8 reader closed/reopened (clean stop) and S9 probe process killed (am force-stop), 5 reps each, then
    # S10 observed app killed while in the foreground (5 reps). Each rep: poll run a, outage actions, poll run b (resume), full dump.
    foreach ($mode in 'S8_stop', 'S9_kill') {
        for ($r = 1; $r -le 5; $r++) {
            $fa = "poc1-$mode-$r-a.tsv"; $fb = "poc1-$mode-$r-b.tsv"; $fd = "poc1-$mode-$r-dump.tsv"
            ProbeRm $fa; ProbeRm $fb; ProbeRm $fd
            Act $mode $r RUN_A_START "date +%s%3N > /dev/null"
            Probe poll @('--el','interval','1000','--el','thresh','15000','--el','tol','30000','--es','out',$fa); Start-Sleep 3
            Act $mode $r OBS (Obs); Start-Sleep 4
            Act $mode $r SECOND_APP 'am start -n com.android.settings/.Settings'; Start-Sleep 3
            if ($mode -eq 'S8_stop') { Act $mode $r READER_CLOSE ''; Probe stop @() } else { Act $mode $r READER_KILL "am force-stop $PROBE" }
            Start-Sleep 3
            # outage window: events happen while no reader runs
            Act $mode $r OUTAGE_OBS (Obs); Start-Sleep 4
            Act $mode $r OUTAGE_HOME (Home); Start-Sleep 4
            Act $mode $r OUTAGE_SECOND 'am start -n com.android.settings/.Settings'; Start-Sleep 4
            Act $mode $r READER_REOPEN ''
            Probe poll @('--el','interval','1000','--el','thresh','15000','--el','tol','30000','--es','out',$fb,'--ez','resume','true'); Start-Sleep 3
            Act $mode $r AFTER_OBS (Obs); Start-Sleep 4
            Act $mode $r AFTER_HOME (Home); Start-Sleep 3
            Probe stop @(); Start-Sleep 3
            Probe dump @('--el','from',"$((Now) - 90000)",'--es','out',$fd); Start-Sleep 3
            Pull $fa | Out-Null; Pull $fb | Out-Null; Pull $fd | Out-Null
            Act $mode $r BREAK_OFF 'input keyevent 223'; Start-Sleep 3
            Act $mode $r BREAK_ON 'input keyevent 224'; Start-Sleep 2
            Act $mode $r BREAK_HOME (Home); Start-Sleep 2
        }
    }
    # S10: observed app force-stopped (killed) while in use
    $fa = "poc1-S10.tsv"; ProbeRm $fa
    Probe poll @('--el','interval','1000','--el','thresh','15000','--el','tol','30000','--es','out',$fa); Start-Sleep 3
    for ($r = 1; $r -le 5; $r++) {
        Act S10_obs_killed $r OBS (Obs); Start-Sleep 20
        Act S10_obs_killed $r OBS_FORCE_STOP "am force-stop $OBS"; Start-Sleep 40
        Act S10_obs_killed $r SCREEN_OFF 'input keyevent 223'; Start-Sleep 3
        Act S10_obs_killed $r SCREEN_ON 'input keyevent 224'; Start-Sleep 2
        Act S10_obs_killed $r HOME (Home); Start-Sleep 2
    }
    Probe stop @(); Start-Sleep 3
    Pull $fa | Out-Null
}

if ($Part -eq 'D') {
    # retention depth + cost of a wide query (counts and oldest timestamps only)
    ProbeRm 'poc1-D-ret.tsv'; ProbeRm 'poc1-D-dump.tsv'
    Probe retention @('--es','out','poc1-D-ret.tsv'); Start-Sleep 25
    Probe dump @('--el','from','0','--es','out','poc1-D-dump.tsv'); Start-Sleep 20
    Pull 'poc1-D-ret.tsv' | Out-Null; Pull 'poc1-D-dump.tsv' | Out-Null
    Probe stop @()
}

if ($Part -in 'A','B') {
    Start-Sleep 2
    Probe stop @(); Start-Sleep 3
    Pull $out | Out-Null
}
Conditions "PoC1-$Part end" | Add-Content (Join-Path $raw "poc1-$Part-cond.json")
"done part $Part"
