# DISPOSABLE. PoC-2 driver. Usage:
#   .\poc2.ps1 -Mode Lat  -Thresh 15000 -Interval 1000 -N 10      latency series (screen on, app in foreground)
#   .\poc2.ps1 -Mode Off  -Interval 5000 -N 3 -OffSec 90          poll cadence with the screen off
#   .\poc2.ps1 -Mode Race -Thresh 15000 -Interval 5000 -N 5       screen off 1 s before the Threshold is met
#   .\poc2.ps1 -Mode Long -Thresh 900000 -Interval 5000           one real 15-minute Session
# Ground truth = Session start EVENT timestamp + Threshold (and, as a second reference, the scripted command time + Threshold).
param(
    [string]$Mode = 'Lat',
    [long]$Thresh = 15000,
    [long]$Interval = 1000,
    [int]$N = 10,
    [int]$OffSec = 90,
    [long]$Tol = 2000
)
. "$PSScriptRoot\h.ps1"

$name = "poc2-$Mode-t$Thresh-i$Interval"
SetMarks (Join-Path $raw "$name-marks.tsv")
$out = "$name.tsv"
ProbeRm $out
Conditions "PoC2-$name start" | Set-Content (Join-Path $raw "$name-cond.json")
"wake: $(Wake)" | Add-Content (Join-Path $raw "$name-cond.json")
$notify = if ($Mode -eq 'Lat' -or $Mode -eq 'Long') { 'true' } else { 'false' }
Probe poll @('--el','interval',"$Interval",'--el','thresh',"$Thresh",'--el','tol',"$Tol",'--ez','notify',$notify,'--es','out',$out)
Start-Sleep 3
Act SETUP 0 HOME (Home); Start-Sleep 2

function Jitter { Start-Sleep -Milliseconds (Get-Random -Minimum 0 -Maximum 1000) }

if ($Mode -eq 'Lat') {
    $stay = [int](($Thresh + $Interval) / 1000) + 4
    for ($r = 1; $r -le $N; $r++) {
        Act LAT $r OBS (Obs); Start-Sleep $stay; Jitter
        Act LAT $r HOME (Home); Start-Sleep 4; Jitter
    }
}
if ($Mode -eq 'Off') {
    # Observed app in the foreground, then screen off for OffSec seconds, repeated N times (session ends at screen off).
    for ($r = 1; $r -le $N; $r++) {
        Act OFF $r OBS (Obs); Start-Sleep 4
        Act OFF $r SCREEN_OFF 'input keyevent 223'; Start-Sleep $OffSec
        Act OFF $r SCREEN_ON 'input keyevent 224'; Start-Sleep 4
        Act OFF $r HOME (Home); Start-Sleep 3; Jitter
    }
}
if ($Mode -eq 'Race') {
    $before = [int](($Thresh - 1000) / 1000)
    for ($r = 1; $r -le $N; $r++) {
        Act RACE $r OBS (Obs); Start-Sleep -Milliseconds ($before * 1000 - 300)
        Act RACE $r SCREEN_OFF 'input keyevent 223'; Start-Sleep ([int](($Interval) / 1000) + 8)
        Act RACE $r SCREEN_ON 'input keyevent 224'; Start-Sleep 4
        Act RACE $r HOME (Home); Start-Sleep 3; Jitter
    }
}
if ($Mode -eq 'Long') {
    Act LONG 1 OBS (Obs); Start-Sleep ([int]($Thresh / 1000) + 40)
    Act LONG 1 HOME (Home); Start-Sleep 5
}

Start-Sleep 2
Probe stop @(); Start-Sleep 3
Pull $out | Out-Null
Conditions "PoC2-$name end" | Add-Content (Join-Path $raw "$name-cond.json")
"done $name"
