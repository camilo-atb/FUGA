# DISPOSABLE PoC harness helpers (dot-source). Raw captures go to scratch\raw (git-ignored).
# Package names appear only in these local scripts, never in logcat and never in the aggregated results.
$script:adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
$script:root = (Resolve-Path "$PSScriptRoot\..\..\..").Path
$script:raw = Join-Path $script:root 'scratch\raw'
New-Item -ItemType Directory -Force $script:raw | Out-Null
$script:PROBE = 'com.fuga.poc.usage'
$script:OBS = 'com.fuga.demofeed'
$script:marks = $null

function A { $o = & $script:adb @args 2>&1; ($o | Out-String).Trim() }
function Now { [int64](A shell 'date +%s%3N') }
function Probe([string]$action, [string[]]$extras) {
    $a = @('shell','am','start-foreground-service','-n',"$PROBE/.ProbeService",'-a',$action) + $extras
    A @a | Out-Null
}
function Pull([string]$name) {
    $dest = Join-Path $script:raw $name
    cmd /c "`"$script:adb`" exec-out run-as $PROBE cat files/$name > `"$dest`""
    $dest
}
function ProbeRm([string]$name) { A shell "run-as $PROBE rm -f files/$name" | Out-Null }
function SetMarks([string]$path) { $script:marks = $path; "" | Set-Content $path }

# Run one adb shell command and record the DEVICE clock (date +%s%3N, same clock as System.currentTimeMillis)
# immediately before it. Command time = ground-truth timestamp of the scripted action (+ command latency).
function Act([string]$scenario, $rep, [string]$what, [string]$cmd) {
    $o = A shell "date +%s%3N; $cmd"
    $ts = ($o -split "`n")[0].Trim()
    $line = "M`t$ts`t$scenario`t$rep`t$what"
    for ($k = 0; $k -lt 10; $k++) {   # retry: a reader holding the marks file must not lose a ground-truth mark
        try { Add-Content -Path $script:marks -Value $line -ErrorAction Stop; break } catch { Start-Sleep -Milliseconds 200 }
    }
}
function Obs   { "am start -n $OBS/.FeedActivity" }
function Home  { 'input keyevent 3' }
function Swipe { 'input swipe 500 1600 500 600 300' }

function Conditions([string]$label) {
    $b = (A shell 'dumpsys battery') -split "`n"
    $g = { param($k) (($b | Where-Object { $_ -match "^\s*${k}:" } | Select-Object -First 1) -replace '.*:\s*', '') }
    $wl = A shell 'dumpsys deviceidle whitelist'
    $kg = A shell "dumpsys window | grep -E 'isKeyguardShowing|mAwake='"
    [pscustomobject]@{
        label = $label; device_ms = (Now)
        battery_level = (& $g 'level'); status = (& $g 'status'); ac = (& $g 'AC powered'); usb = (& $g 'USB powered'); temp_dC = (& $g 'temperature')
        low_power = (A shell 'settings get global low_power')
        adaptive_battery = (A shell 'settings get global adaptive_battery_management_enabled')
        app_standby = (A shell 'settings get global app_standby_enabled')
        probe_bucket = (A shell "am get-standby-bucket $PROBE"); obs_bucket = (A shell "am get-standby-bucket $OBS")
        probe_run_bg = (A shell "cmd appops get $PROBE RUN_ANY_IN_BACKGROUND")
        obs_run_bg = (A shell "cmd appops get $OBS RUN_ANY_IN_BACKGROUND")
        probe_batt_opt_exempt = [bool]($wl -match $PROBE); obs_batt_opt_exempt = [bool]($wl -match $OBS)
        deep_idle = (A shell 'dumpsys deviceidle get deep'); light_idle = (A shell 'dumpsys deviceidle get light')
        screen_off_timeout = (A shell 'settings get system screen_off_timeout')
        stay_on_while_plugged = (A shell 'settings get global stay_on_while_plugged_in')
        lock_disabled = (A shell 'locksettings get-disabled')
        keyguard = ($kg -replace '\s+', ' ')
    } | ConvertTo-Json -Compress
}

# Wake the screen and report keyguard state (lock screen removed by the owner; this only verifies it).
function Wake {
    A shell 'input keyevent 224' | Out-Null
    Start-Sleep 1
    (A shell "dumpsys window | grep -E 'isKeyguardShowing'") -replace '\s+', ' '
}
